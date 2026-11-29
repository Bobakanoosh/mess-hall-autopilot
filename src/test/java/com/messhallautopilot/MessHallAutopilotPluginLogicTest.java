package com.messhallautopilot;

import static com.messhallautopilot.PluginHarness.KITCHEN;
import static com.messhallautopilot.PluginHarness.OUTSIDE;
import java.util.EnumSet;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.GroundObject;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.WallObject;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.DecorativeObjectDespawned;
import net.runelite.api.events.DecorativeObjectSpawned;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GroundObjectDespawned;
import net.runelite.api.events.GroundObjectSpawned;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.api.gameval.ObjectID;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MessHallAutopilotPluginLogicTest
{
	private static final int SINK = ObjectID.RIMMINGTON_SINK;
	private static final WorldPoint SINK_TILE = new WorldPoint(1644, 3628, 0);

	private final PluginHarness h = new PluginHarness();

	private void enterKitchen()
	{
		h.at(KITCHEN);
		h.bars(333, 333, 334);
		h.inv();
		h.tick();
	}

	/** Reported bug: nothing started when entering with an empty inventory. */
	@Test
	public void startsOnEntryWithNothingLoaded()
	{
		h.at(KITCHEN);
		h.hud(false);
		h.bars(null, null, null);
		h.inventoryNotLoaded();
		h.tick();
		assertTrue(h.plugin.isInMess());
		assertEquals(Dish.STEW, h.plugin.getDish());
		assertEquals(MessState.GET_BOWLS, h.plugin.getState());
		assertEquals(MessState.GET_MEAT, h.plugin.getUpcoming());
		assertEquals(14, h.plugin.getTakeAmount());
		assertNull(h.plugin.getAppreciation());
	}

	@Test
	public void startsWhenTheHudIsOpenOutsideTheOutline()
	{
		h.at(OUTSIDE);
		h.hud(true);
		h.inv();
		h.tick();
		assertTrue(h.plugin.isInMess());
	}

	@Test
	public void idleOutsideAndWithoutAPlayer()
	{
		h.tick();
		assertFalse(h.plugin.isInMess());
		h.at(OUTSIDE);
		h.tick();
		assertFalse(h.plugin.isInMess());
		assertNull(h.plugin.getDish());
	}

	@Test
	public void readsAppreciationAndCapsIt()
	{
		h.at(KITCHEN);
		h.inv();
		h.bars(1200, 250, 0);
		h.tick();
		assertEquals(1000, (int) h.plugin.getAppreciation().get(Dish.MEAT_PIE));
		assertEquals(250, (int) h.plugin.getAppreciation().get(Dish.STEW));
		assertEquals(0, (int) h.plugin.getAppreciation().get(Dish.PINEAPPLE_PIZZA));
	}

	private void serveStew(int xpEach)
	{
		h.inv(HOSIDIUS_SERVERY_STEW, 14);
		h.tick();
		h.inv();
		h.xp += 14 * xpEach;
		h.tick();
	}

	@Test
	public void learnsFromServesAndSavesIt()
	{
		enterKitchen();
		int before = h.plugin.estimateXp(Dish.STEW, 333);
		serveStew(300);
		assertTrue(h.plugin.estimateXp(Dish.STEW, 333) > before + 50);

		ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
		verify(h.configManager).setConfiguration(eq("mess-hall-autopilot"), eq("xp-STEW"), saved.capture());
		XpModel restored = new XpModel(Dish.STEW);
		restored.load(saved.getValue());
		assertEquals(1, restored.samples());
		assertEquals(h.plugin.estimateXp(Dish.STEW, 333), restored.estimate(0.333), 0.5);
	}

	@Test
	public void restoresSavedReadingsOnStart()
	{
		XpModel model = new XpModel(Dish.STEW);
		model.observe(0.333, 300);
		when(h.configManager.getConfiguration("mess-hall-autopilot", "xp-STEW")).thenReturn(model.save());
		h.plugin.startUp();
		assertEquals(model.estimate(0.333), h.plugin.estimateXp(Dish.STEW, 333), 0.5);
	}

	private void assertNothingLearned()
	{
		verify(h.configManager, never()).setConfiguration(anyString(), anyString(), anyString());
	}

	@Test
	public void doesNotLearnOnSeasonalWorlds()
	{
		when(h.client.getWorldType()).thenReturn(EnumSet.of(WorldType.SEASONAL));
		enterKitchen();
		serveStew(800);
		assertNothingLearned();
	}

	@Test
	public void doesNotLearnWithoutAReading()
	{
		enterKitchen();
		h.bars(null, null, null);
		serveStew(168);
		assertNothingLearned();
	}

	@Test
	public void doesNotLearnAcrossAHop()
	{
		enterKitchen();
		h.inv(HOSIDIUS_SERVERY_STEW, 14);
		h.tick();
		h.gameState(GameState.HOPPING);
		h.inv();
		h.xp += 2000;
		h.tick();
		assertNothingLearned();
	}

	@Test
	public void doesNotLearnFromDroppedDishes()
	{
		enterKitchen();
		serveStew(0);
		assertNothingLearned();
	}

	/** The serve leaves stew about to fall from 350 to 315, below pie. */
	@Test
	public void picksUsingSettledAppreciation()
	{
		enterKitchen();
		h.settings.mode = DishMode.HIGHEST_APPRECIATION;
		h.bars(330, 350, 320);
		serveStew(168);
		assertEquals(Dish.MEAT_PIE, h.plugin.getDish());
		// The panel still shows what the game shows
		assertEquals(350, (int) h.plugin.getAppreciation().get(Dish.STEW));
	}

	@Test
	public void bestXpAccountsForTheKnife()
	{
		h.level(65);
		enterKitchen();
		// Per dish pizza is worth a little more here, but only 13 fit
		h.bars(0, 900, 418);
		h.inv(HOSIDIUS_SERVERY_STEW, 1);
		h.tick();
		h.inv();
		h.tick();
		assertTrue(h.plugin.estimateXp(Dish.PINEAPPLE_PIZZA, 418) > h.plugin.estimateXp(Dish.STEW, 900));
		assertEquals(Dish.STEW, h.plugin.getDish());
	}

	@Test
	public void dishSettingForcesADish()
	{
		h.settings.mode = DishMode.MEAT_PIE;
		enterKitchen();
		assertEquals(Dish.MEAT_PIE, h.plugin.getDish());
	}

	@Test
	public void leavingForAWhileIsANewVisit()
	{
		enterKitchen();
		h.bars(900, 50, 50);
		serveStew(168);
		assertEquals(Dish.MEAT_PIE, h.plugin.getDish());
		h.at(OUTSIDE);
		h.ticks(5);
		assertFalse(h.plugin.isInMess());
		h.at(KITCHEN);
		h.tick();
		assertEquals("picked by level again", Dish.STEW, h.plugin.getDish());
	}

	@Test
	public void leavingBrieflyOrHoppingIsNotANewVisit()
	{
		enterKitchen();
		h.bars(900, 50, 50);
		serveStew(168);
		h.at(OUTSIDE);
		h.ticks(4);
		h.at(KITCHEN);
		h.tick();
		assertEquals(Dish.MEAT_PIE, h.plugin.getDish());
		h.gameState(GameState.HOPPING);
		assertFalse(h.plugin.isInMess());
		h.tick();
		assertEquals(Dish.MEAT_PIE, h.plugin.getDish());
	}

	@Test
	public void loggingOutForgetsEverything()
	{
		enterKitchen();
		h.gameState(GameState.LOGIN_SCREEN);
		assertNull(h.plugin.getDish());
		assertNull(h.plugin.getAppreciation());
		assertEquals(MessState.IDLE, h.plugin.getState());
		assertEquals(MessState.IDLE, h.plugin.getUpcoming());
		assertEquals(0, h.plugin.getTakeAmount());
		assertFalse(h.plugin.isInMess());
	}

	@Test
	public void reportsLeftoversAndRepeats()
	{
		enterKitchen();
		h.inv(HOSIDIUS_SERVERY_STEW, 12, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		h.settings.mode = DishMode.STEW;
		h.tick();
		h.inv(HOSIDIUS_SERVERY_PIE_SHELL, 2);
		h.xp += 2000;
		h.tick();
		assertEquals(2, h.plugin.getUnusableLeftovers());
		assertFalse(h.plugin.isRepeatBegun());
	}

	@Test
	public void leftoverShellsDoNotCountAsStartedOnThisBatch()
	{
		enterKitchen();
		h.settings.mode = DishMode.MEAT_PIE;
		h.inv(HOSIDIUS_SERVERY_MEAT_PIE, 12, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		h.tick();
		h.inv(HOSIDIUS_SERVERY_PIE_SHELL, 2);
		h.xp += 1900;
		h.tick();
		h.inv(HOSIDIUS_SERVERY_PIE_SHELL, 2, HOSIDIUS_SERVERY_PASTRY_DOUGH, 13, HOSIDIUS_SERVERY_PIEDISH, 13);
		h.tick();
		assertEquals(MessState.MAKE_SHELL, h.plugin.getState());
		assertFalse(h.plugin.isRepeatBegun());
		h.inv(HOSIDIUS_SERVERY_PIE_SHELL, 3, HOSIDIUS_SERVERY_PASTRY_DOUGH, 12, HOSIDIUS_SERVERY_PIEDISH, 12);
		h.tick();
		assertTrue(h.plugin.isRepeatBegun());
	}

	@Test
	public void countsSlotsRatherThanStacks()
	{
		h.inv(BOWL_WATER, 3, KNIFE, 1);
		net.runelite.api.ItemContainer inv = h.client.getItemContainer(93);
		net.runelite.api.Item[] items = inv.getItems();
		items[10] = new net.runelite.api.Item(COINS, 50_000);
		assertEquals(java.util.Map.of(BOWL_WATER, 3, KNIFE, 1, COINS, 1), MessHallAutopilotPlugin.countSlots(inv));
	}

	@Test
	public void addsAndRemovesOverlays()
	{
		verify(h.overlayManager).add(h.overlay);
		verify(h.overlayManager).add(h.panel);
		enterKitchen();
		h.spawn(PluginHarness.object(SINK, SINK_TILE));
		h.plugin.shutDown();
		verify(h.overlayManager).remove(h.overlay);
		verify(h.overlayManager).remove(h.panel);
		assertTrue(h.plugin.getObjects(SINK).isEmpty());
		assertNull(h.plugin.getDish());
	}

	@Test
	public void tracksEveryKindOfObject()
	{
		GameObject game = PluginHarness.object(SINK, SINK_TILE);
		h.spawn(game);
		WallObject wall = mock(WallObject.class);
		DecorativeObject decorative = mock(DecorativeObject.class);
		GroundObject ground = mock(GroundObject.class);
		for (net.runelite.api.TileObject obj : new net.runelite.api.TileObject[]{wall, decorative, ground})
		{
			when(obj.getId()).thenReturn(SINK);
			when(obj.getWorldLocation()).thenReturn(SINK_TILE);
		}
		WallObjectSpawned ws = new WallObjectSpawned();
		ws.setWallObject(wall);
		h.plugin.onWallObjectSpawned(ws);
		DecorativeObjectSpawned ds = new DecorativeObjectSpawned();
		ds.setDecorativeObject(decorative);
		h.plugin.onDecorativeObjectSpawned(ds);
		GroundObjectSpawned gs = new GroundObjectSpawned();
		gs.setGroundObject(ground);
		h.plugin.onGroundObjectSpawned(gs);
		assertEquals(java.util.Set.of(game, wall, decorative, ground), h.plugin.getObjects(SINK));

		GameObjectDespawned gd = new GameObjectDespawned();
		gd.setGameObject(game);
		h.plugin.onGameObjectDespawned(gd);
		WallObjectDespawned wd = new WallObjectDespawned();
		wd.setWallObject(wall);
		h.plugin.onWallObjectDespawned(wd);
		DecorativeObjectDespawned dd = new DecorativeObjectDespawned();
		dd.setDecorativeObject(decorative);
		h.plugin.onDecorativeObjectDespawned(dd);
		GroundObjectDespawned grd = new GroundObjectDespawned();
		grd.setGroundObject(ground);
		h.plugin.onGroundObjectDespawned(grd);
		assertTrue(h.plugin.getObjects(SINK).isEmpty());
	}

	@Test
	public void ignoresUnrelatedObjects()
	{
		GameObject tree = PluginHarness.object(1276, SINK_TILE);
		h.spawn(tree);
		assertTrue(h.plugin.getObjects(1276).isEmpty());
		GameObjectDespawned gd = new GameObjectDespawned();
		gd.setGameObject(tree);
		h.plugin.onGameObjectDespawned(gd);
	}

	@Test
	public void forgetsObjectsWhenTheSceneReloads()
	{
		h.spawn(PluginHarness.object(SINK, SINK_TILE));
		h.gameState(GameState.LOGGED_IN);
		assertEquals(1, h.plugin.getObjects(SINK).size());
		h.gameState(GameState.LOADING);
		assertTrue(h.plugin.getObjects(SINK).isEmpty());
	}

	@Test
	public void findsObjectsAlreadyInTheScene()
	{
		ArgumentCaptor<Runnable> scan = ArgumentCaptor.forClass(Runnable.class);
		verify(h.clientThread).invoke(scan.capture());
		scan.getValue().run();
		assertTrue("not logged in", h.plugin.getObjects(SINK).isEmpty());

		GameObject sink = PluginHarness.object(SINK, SINK_TILE);
		Tile tile = mock(Tile.class);
		when(tile.getGameObjects()).thenReturn(new GameObject[]{null, sink});
		Scene scene = mock(Scene.class);
		when(scene.getTiles()).thenReturn(new Tile[][][]{{{null, tile}}});
		when(h.client.getScene()).thenReturn(scene);
		when(h.client.getGameState()).thenReturn(GameState.LOGGED_IN);
		scan.getValue().run();
		assertEquals(java.util.Set.of(sink), h.plugin.getObjects(SINK));
	}

	@Test
	public void providesConfig()
	{
		h.plugin.provideConfig(h.configManager);
		verify(h.configManager).getConfig(MessHallAutopilotConfig.class);
	}

	/** After 60 ticks the soldiers are done eating, so the live meters count again. */
	@Test
	public void settledDropWearsOff()
	{
		enterKitchen();
		h.settings.mode = DishMode.HIGHEST_APPRECIATION;
		h.bars(330, 350, 320);
		serveStew(168);
		assertEquals(Dish.MEAT_PIE, h.plugin.getDish());
		h.ticks(60);
		assertEquals(Dish.STEW, h.plugin.getDish());
	}

	@Test
	public void settledDropDoesNotFollowToAnotherWorld()
	{
		enterKitchen();
		h.settings.mode = DishMode.HIGHEST_APPRECIATION;
		h.bars(330, 350, 320);
		serveStew(168);
		h.gameState(GameState.HOPPING);
		h.tick();
		assertEquals(Dish.STEW, h.plugin.getDish());
	}

	/** Items that differ across a hop were not served, even if experience differs too. */
	@Test
	public void changesAcrossAHopAreNotAServe()
	{
		enterKitchen();
		h.settings.mode = DishMode.HIGHEST_APPRECIATION;
		h.bars(330, 350, 320);
		h.inv(HOSIDIUS_SERVERY_STEW, 14);
		h.tick();
		h.gameState(GameState.HOPPING);
		h.inv();
		h.xp += 2000;
		h.tick();
		assertEquals(Dish.STEW, h.plugin.getDish());
	}
}
