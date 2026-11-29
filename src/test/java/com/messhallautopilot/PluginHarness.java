package com.messhallautopilot;

import com.google.inject.Guice;
import com.google.inject.Injector;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.overlay.OverlayManager;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Runs the real plugin against a pretend client. */
class PluginHarness
{
	static final WorldPoint KITCHEN = new WorldPoint(1642, 3626, 0);
	static final WorldPoint OUTSIDE = new WorldPoint(1600, 3626, 0);

	final Client client = mock(Client.class);
	final ConfigManager configManager = mock(ConfigManager.class);
	final OverlayManager overlayManager = mock(OverlayManager.class);
	final ClientThread clientThread = mock(ClientThread.class);
	final Settings settings = new Settings();
	final MessHallAutopilotPlugin plugin = new MessHallAutopilotPlugin();
	final MessHallAutopilotOverlay overlay;
	final MessHallAutopilotPanel panel;

	int xp = 100_000;

	/** Real defaults, except for what a test changes. */
	static class Settings implements MessHallAutopilotConfig
	{
		DishMode mode = DishMode.BEST_XP;
		boolean panel = true;
		boolean next = true;

		@Override
		public DishMode dishMode()
		{
			return mode;
		}

		@Override
		public boolean showPanel()
		{
			return panel;
		}

		@Override
		public boolean showNextStep()
		{
			return next;
		}
	}

	PluginHarness()
	{
		lenient().when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(client.getCanvasWidth()).thenReturn(800);
		level(50);
		Injector injector = Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(ConfigManager.class).toInstance(configManager);
			binder.bind(OverlayManager.class).toInstance(overlayManager);
			binder.bind(ClientThread.class).toInstance(clientThread);
			binder.bind(MessHallAutopilotConfig.class).toInstance(settings);
			binder.bind(MessHallAutopilotOverlay.class).in(com.google.inject.Singleton.class);
			binder.bind(MessHallAutopilotPanel.class).in(com.google.inject.Singleton.class);
			binder.bind(MessHallAutopilotPlugin.class).toInstance(plugin);
		});
		overlay = injector.getInstance(MessHallAutopilotOverlay.class);
		panel = injector.getInstance(MessHallAutopilotPanel.class);
		plugin.startUp();
	}

	void level(int level)
	{
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(level);
	}

	void at(WorldPoint location)
	{
		Player player = mock(Player.class);
		when(player.getWorldLocation()).thenReturn(location);
		when(client.getLocalPlayer()).thenReturn(player);
	}

	void hud(boolean open)
	{
		Widget widget = open ? mock(Widget.class) : null;
		when(client.getWidget(InterfaceID.HosidiusServeryHud.CONTENT)).thenReturn(widget);
	}

	/** Null when the game has not sent it. */
	void bars(Integer pie, Integer stew, Integer pizza)
	{
		ItemContainer container = null;
		if (pie != null)
		{
			container = mock(ItemContainer.class);
			when(container.count(ItemID.HOSIDIUS_SERVERY_MEAT_PIE)).thenReturn(pie);
			when(container.count(ItemID.HOSIDIUS_SERVERY_STEW)).thenReturn(stew);
			when(container.count(ItemID.HOSIDIUS_SERVERY_PINEAPPLE_PIZZA)).thenReturn(pizza);
		}
		when(client.getItemContainer(InventoryID.SKILL_GUIDE_COOKING_WINE)).thenReturn(container);
	}

	/** Pairs of item id and quantity. */
	void inv(int... pairs)
	{
		List<Item> items = new ArrayList<>();
		for (int i = 0; i < pairs.length; i += 2)
		{
			for (int n = 0; n < pairs[i + 1]; n++)
			{
				items.add(new Item(pairs[i], 1));
			}
		}
		while (items.size() < 28)
		{
			items.add(new Item(-1, 0));
		}
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenReturn(items.toArray(new Item[0]));
		when(client.getItemContainer(InventoryID.INV)).thenReturn(container);
	}

	void inventoryNotLoaded()
	{
		when(client.getItemContainer(InventoryID.INV)).thenReturn(null);
	}

	void tick()
	{
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(xp);
		plugin.onGameTick(new GameTick());
	}

	void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			tick();
		}
	}

	void gameState(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		plugin.onGameStateChanged(event);
	}

	static GameObject object(int id, WorldPoint location)
	{
		GameObject obj = mock(GameObject.class);
		when(obj.getId()).thenReturn(id);
		when(obj.getWorldLocation()).thenReturn(location);
		when(obj.getPlane()).thenReturn(location.getPlane());
		return obj;
	}

	void spawn(GameObject obj)
	{
		GameObjectSpawned event = new GameObjectSpawned();
		event.setGameObject(obj);
		plugin.onGameObjectSpawned(event);
	}
}
