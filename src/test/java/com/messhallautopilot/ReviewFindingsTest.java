package com.messhallautopilot;

import static com.messhallautopilot.PluginHarness.KITCHEN;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** Regression tests for bugs found by reviewing the code. */
public class ReviewFindingsTest
{
	private final MessPlanner planner = new MessPlanner();
	private Map<Dish, Integer> bars = Map.of(Dish.MEAT_PIE, 100, Dish.STEW, 300, Dish.PINEAPPLE_PIZZA, 50);

	private MessState step(int... pairs)
	{
		Map<Integer, Integer> items = new HashMap<>();
		for (int i = 0; i < pairs.length; i += 2)
		{
			items.put(pairs[i], pairs[i + 1]);
		}
		planner.update(items, bars, 99, null);
		return planner.next();
	}

	@Test
	public void spareCookedMeatDoesNotStartATinyStewBatch()
	{
		step(HOSIDIUS_SERVERY_STEW, 13, HOSIDIUS_SERVERY_COOKED_MEAT, 1);
		assertEquals(MessState.GET_BOWLS, step(HOSIDIUS_SERVERY_COOKED_MEAT, 1));
		assertEquals(13, planner.takeAmount(MessState.GET_BOWLS));
		assertEquals(MessState.GET_MEAT, step(HOSIDIUS_SERVERY_COOKED_MEAT, 1, BOWL_EMPTY, 13));
		// With fresh meat cooked, it carries on as usual
		assertEquals(MessState.FILL_BOWLS, step(HOSIDIUS_SERVERY_COOKED_MEAT, 14, BOWL_EMPTY, 13));
	}

	@Test
	public void spareCookedMeatDoesNotStartATinyPieBatch()
	{
		bars = Map.of(Dish.MEAT_PIE, 300, Dish.STEW, 100, Dish.PINEAPPLE_PIZZA, 50);
		step(HOSIDIUS_SERVERY_MEAT_PIE, 13, HOSIDIUS_SERVERY_COOKED_MEAT, 1);
		step(HOSIDIUS_SERVERY_COOKED_MEAT, 1);
		assertEquals(MessState.GET_MEAT, step(HOSIDIUS_SERVERY_COOKED_MEAT, 1, HOSIDIUS_SERVERY_PIE_SHELL, 13));
		assertEquals(MessState.FILL_PIE, step(HOSIDIUS_SERVERY_COOKED_MEAT, 14, HOSIDIUS_SERVERY_PIE_SHELL, 13));
	}

	@Test
	public void unloadedInventoryAfterAHopIsNotAServe()
	{
		PluginHarness h = new PluginHarness();
		h.at(KITCHEN);
		h.bars(333, 333, 334);
		h.inv(HOSIDIUS_SERVERY_STEW, 12, HOSIDIUS_SERVERY_MEATWATER, 1);
		h.tick();
		assertEquals(MessState.GET_POTATO, h.plugin.getState());

		h.gameState(GameState.HOPPING);
		h.inventoryNotLoaded();
		h.tick();
		assertEquals(MessState.GET_POTATO, h.plugin.getState());
		assertEquals(Dish.STEW, h.plugin.getDish());
	}

	@Test
	public void ignoresTheSameObjectsInOtherBuildings()
	{
		PluginHarness h = new PluginHarness();
		GameObject sink = PluginHarness.object(ObjectID.RIMMINGTON_SINK, new WorldPoint(1644, 3628, 0));
		GameObject otherHouse = PluginHarness.object(ObjectID.RIMMINGTON_SINK, new WorldPoint(1670, 3610, 0));
		h.spawn(sink);
		h.spawn(otherHouse);
		assertTrue(h.plugin.getObjects(ObjectID.RIMMINGTON_SINK).contains(sink));
		assertEquals(1, h.plugin.getObjects(ObjectID.RIMMINGTON_SINK).size());
	}
}
