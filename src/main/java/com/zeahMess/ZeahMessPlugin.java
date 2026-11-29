package com.zeahMess;

import com.google.inject.Provides;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameState;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.DecorativeObjectDespawned;
import net.runelite.api.events.DecorativeObjectSpawned;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GroundObjectDespawned;
import net.runelite.api.events.GroundObjectSpawned;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
	name = "Mess Hall Autopilot",
	description = "Highlights objects and menu options for making the best Zeah Mess Hall dish",
	tags = {"zeah", "mess", "hall", "cooking", "pineapple", "pizza", "stew", "meat", "pie", "hosidius"}
)
public class ZeahMessPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(ZeahMessPlugin.class);

	private static final Set<Integer> OBJECT_IDS = Set.of(
		ObjectID.RIMMINGTON_SINK,
		ObjectID.IZNOT_CLAY_RANGE,
		ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD,
		ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS,
		ObjectID.HOSIDIUS_SERVERY_MEAT,
		ObjectID.HOSIDIUS_SERVERY_DEPOSIT);

	@Inject
	private Client client;

	@Inject
	private ZeahMessConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ZeahMessOverlay overlay;

	@Inject
	private ZeahMessPanel panel;

	@Inject
	private ConfigManager configManager;

	/** Being away briefly, such as during a world hop, is not a new visit. */
	private static final int NEW_VISIT_TICKS = 5;

	private static final String CONFIG_GROUP = "zeah-mess-hall";

	private final Map<Dish, XpModel> xpModels = new EnumMap<>(Dish.class);
	private Map<Integer, Integer> lastItems;
	private int lastXp;
	private final MessPlanner planner = new MessPlanner();
	private final PendingDrop pendingDrop = new PendingDrop();
	private final Map<Integer, Set<TileObject>> objects = new HashMap<>();
	private MessState state = MessState.IDLE;
	/** Null until the game has sent the appreciation levels. */
	private Map<Dish, Integer> appreciation;
	private int unusableLeftovers;
	private MessState upcoming = MessState.IDLE;
	private int takeAmount;
	private boolean inMess;
	/** Ticks since the player was last in the mess. */
	private int ticksAway = NEW_VISIT_TICKS;

	MessState getState()
	{
		return state;
	}

	Dish getDish()
	{
		return planner.getDish();
	}

	Map<Dish, Integer> getAppreciation()
	{
		return appreciation;
	}

	MessState getUpcoming()
	{
		return upcoming;
	}

	int getTakeAmount()
	{
		return takeAmount;
	}

	int getUnusableLeftovers()
	{
		return unusableLeftovers;
	}

	boolean isInMess()
	{
		return inMess;
	}

	Set<TileObject> getObjects(int id)
	{
		return objects.getOrDefault(id, Collections.emptySet());
	}

	@Override
	protected void startUp()
	{
		for (Dish d : Dish.values())
		{
			XpModel model = new XpModel(d);
			model.load(configManager.getConfiguration(CONFIG_GROUP, xpKey(d)));
			xpModels.put(d, model);
		}
		overlayManager.add(overlay);
		overlayManager.add(panel);
		clientThread.invoke(this::scanScene);
		log.debug("Mess Hall Autopilot started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(panel);
		objects.clear();
		reset();
		log.debug("Mess Hall Autopilot stopped");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			objects.clear();
		}
		// World hopping keeps the inventory, so progress is only forgotten on logout
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			reset();
		}
		else if (event.getGameState() == GameState.HOPPING)
		{
			inMess = false;
			appreciation = null;
			pendingDrop.clear();
			lastItems = null;
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		trackObject(event.getGameObject());
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		untrackObject(event.getGameObject());
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned event)
	{
		trackObject(event.getWallObject());
	}

	@Subscribe
	public void onWallObjectDespawned(WallObjectDespawned event)
	{
		untrackObject(event.getWallObject());
	}

	@Subscribe
	public void onDecorativeObjectSpawned(DecorativeObjectSpawned event)
	{
		trackObject(event.getDecorativeObject());
	}

	@Subscribe
	public void onDecorativeObjectDespawned(DecorativeObjectDespawned event)
	{
		untrackObject(event.getDecorativeObject());
	}

	@Subscribe
	public void onGroundObjectSpawned(GroundObjectSpawned event)
	{
		trackObject(event.getGroundObject());
	}

	@Subscribe
	public void onGroundObjectDespawned(GroundObjectDespawned event)
	{
		untrackObject(event.getGroundObject());
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		// Evaluated per tick rather than per container change, as serving updates the inventory and
		// the appreciation separately
		pendingDrop.tick();
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		boolean hudOpen = client.getWidget(InterfaceID.HosidiusServeryHud.CONTENT) != null;
		// The HUD is not always open yet when walking in
		inMess = hudOpen || isInBuilding();
		if (!inMess)
		{
			lastItems = null;
			appreciation = null;
			ticksAway = Math.min(ticksAway + 1, NEW_VISIT_TICKS);
			return;
		}
		if (ticksAway >= NEW_VISIT_TICKS)
		{
			planner.enter();
			log.debug("Entered the mess, HUD open: {}, inventory loaded: {}", hudOpen, inventory != null);
		}
		ticksAway = 0;

		Map<Dish, Integer> before = appreciation;
		Map<Integer, Integer> items = countSlots(inventory);
		int xp = client.getSkillExperience(Skill.COOKING);
		appreciation = readAppreciation();
		if (appreciation != null && !appreciation.equals(before))
		{
			log.debug("Appreciation {}", appreciation);
		}
		learnFromServe(before, items, xp - lastXp);
		if (lastItems != null && xp > lastXp)
		{
			for (Dish d : Dish.values())
			{
				int served = lastItems.getOrDefault(d.servedItem, 0) - items.getOrDefault(d.servedItem, 0);
				if (served > 0)
				{
					pendingDrop.served(d, served);
				}
			}
		}
		Dish previousDish = planner.getDish();
		lastItems = items;
		lastXp = xp;

		planner.update(items, scores(),
			client.getBoostedSkillLevel(Skill.COOKING), config.dishMode().dish);
		if (planner.getDish() != previousDish)
		{
			log.debug("Dish {} -> {}", previousDish, planner.getDish());
		}
		state = planner.next();
		upcoming = planner.upcoming(state);
		takeAmount = planner.takeAmount(state);
		unusableLeftovers = planner.unusableLeftovers();
	}

	@Provides
	ZeahMessConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ZeahMessConfig.class);
	}

	/** The HUD's bars are drawn from the quantity (0-1000) of each dish in this inventory. */
	private Map<Dish, Integer> readAppreciation()
	{
		ItemContainer container = client.getItemContainer(InventoryID.SKILL_GUIDE_COOKING_WINE);
		if (container == null)
		{
			return null;
		}
		Map<Dish, Integer> result = new EnumMap<>(Dish.class);
		for (Dish d : Dish.values())
		{
			result.put(d, Math.min(1000, container.count(d.servedItem)));
		}
		return result;
	}

	private boolean isInBuilding()
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return false;
		}
		WorldPoint location = player.getWorldLocation();
		return MessArea.contains(location.getX(), location.getY(), location.getPlane());
	}

	private static String xpKey(Dish dish)
	{
		return "xp-" + dish.name();
	}

	/** Records the XP per dish when serving is the only thing that changed the inventory. */
	private void learnFromServe(Map<Dish, Integer> before, Map<Integer, Integer> items, int xpGained)
	{
		// Seasonal worlds multiply experience
		if (before == null || appreciation == null || lastItems == null || xpGained <= 0
			|| client.getWorldType().contains(WorldType.SEASONAL))
		{
			return;
		}
		for (Dish d : Dish.values())
		{
			int served = lastItems.getOrDefault(d.servedItem, 0) - items.getOrDefault(d.servedItem, 0);
			Map<Integer, Integer> othersBefore = new HashMap<>(lastItems);
			Map<Integer, Integer> othersNow = new HashMap<>(items);
			othersBefore.remove(d.servedItem);
			othersNow.remove(d.servedItem);
			if (served > 0 && othersBefore.equals(othersNow))
			{
				// Serving lowers the appreciation, so use the middle of the tick
				double average = (before.get(d) + appreciation.get(d)) / 2000.0;
				XpModel model = xpModels.get(d);
				model.observe(average, (double) xpGained / served);
				configManager.setConfiguration(CONFIG_GROUP, xpKey(d), model.save());
				log.debug("Served {} {}, appreciation {} to {}, {} xp, sample {}",
					served, d, before.get(d), appreciation.get(d), xpGained, model.samples());
			}
		}
	}

	int estimateXp(Dish dish, int dishAppreciation)
	{
		return (int) Math.round(xpModels.get(dish).estimate(dishAppreciation / 1000.0));
	}

	private Map<Dish, Integer> scores()
	{
		if (appreciation == null)
		{
			return null;
		}
		Map<Dish, Integer> settled = pendingDrop.settle(appreciation);
		if (config.dishMode() != DishMode.BEST_XP)
		{
			return settled;
		}
		Map<Dish, Integer> result = new EnumMap<>(Dish.class);
		settled.forEach((d, a) ->
		{
			// In tenths of XP. The knife costs pizzas one of the 14 that fit in an inventory.
			double batch = d == Dish.PINEAPPLE_PIZZA ? 13 / 14.0 : 1;
			result.put(d, (int) Math.round(xpModels.get(d).estimate(a / 1000.0) * batch * 10));
		});
		return result;
	}

	/** The inventory is null until it is first sent, which never happens while it is empty. */
	static Map<Integer, Integer> countSlots(ItemContainer inventory)
	{
		Map<Integer, Integer> result = new HashMap<>();
		if (inventory == null)
		{
			return result;
		}
		for (Item item : inventory.getItems())
		{
			if (item.getId() != -1)
			{
				result.merge(item.getId(), 1, Integer::sum);
			}
		}
		return result;
	}

	private void trackObject(TileObject obj)
	{
		if (obj == null)
		{
			return;
		}
		if (OBJECT_IDS.contains(obj.getId()))
		{
			objects.computeIfAbsent(obj.getId(), id -> new HashSet<>()).add(obj);
		}
	}

	private void untrackObject(TileObject obj)
	{
		Set<TileObject> tracked = objects.get(obj.getId());
		if (tracked != null)
		{
			tracked.remove(obj);
		}
	}

	private void scanScene()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		Tile[][][] tiles = client.getScene().getTiles();
		for (Tile[][] plane : tiles)
		{
			for (Tile[] col : plane)
			{
				for (Tile tile : col)
				{
					if (tile == null)
					{
						continue;
					}
					for (GameObject obj : tile.getGameObjects())
					{
						trackObject(obj);
					}
					trackObject(tile.getWallObject());
					trackObject(tile.getDecorativeObject());
					trackObject(tile.getGroundObject());
				}
			}
		}
	}

	private void reset()
	{
		planner.reset();
		pendingDrop.clear();
		lastItems = null;
		state = MessState.IDLE;
		appreciation = null;
		unusableLeftovers = 0;
		upcoming = MessState.IDLE;
		takeAmount = 0;
		ticksAway = NEW_VISIT_TICKS;
		inMess = false;
	}
}
