package com.messhallautopilot;

import java.util.Map;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class PendingDropTest
{
	private final PendingDrop drop = new PendingDrop();

	private static Map<Dish, Integer> bars(int pie, int stew, int pizza)
	{
		return Map.of(Dish.MEAT_PIE, pie, Dish.STEW, stew, Dish.PINEAPPLE_PIZZA, pizza);
	}

	private void assertSettles(int pie, int stew, int pizza, Map<Dish, Integer> now)
	{
		Map<Dish, Integer> settled = drop.settle(now);
		assertEquals(pie, settled.get(Dish.MEAT_PIE), 2);
		assertEquals(stew, settled.get(Dish.STEW), 2);
		assertEquals(pizza, settled.get(Dish.PINEAPPLE_PIZZA), 2);
	}

	/** Before and after readings of a recorded batch of pies, and its halfway point. */
	@Test
	public void predictsARecordedServe()
	{
		drop.served(Dish.MEAT_PIE, 14);
		assertSettles(308, 329, 364, bars(343, 311, 346));
		for (int i = 0; i < 25; i++)
		{
			drop.tick();
		}
		assertSettles(303, 333, 364, bars(323, 323, 354));
	}

	@Test
	public void wearsOff()
	{
		drop.served(Dish.STEW, 14);
		for (int i = 0; i < 60; i++)
		{
			drop.tick();
		}
		assertSettles(343, 311, 346, bars(343, 311, 346));
	}

	@Test
	public void clearsOnWorldHop()
	{
		drop.served(Dish.STEW, 14);
		drop.clear();
		assertSettles(343, 311, 346, bars(343, 311, 346));
	}

	@Test
	public void staysInRange()
	{
		drop.served(Dish.STEW, 28);
		assertSettles(1000, 0, 35, bars(990, 10, 0));
	}
}
