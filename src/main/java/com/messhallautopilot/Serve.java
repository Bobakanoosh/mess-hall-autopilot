package com.messhallautopilot;

import java.util.HashMap;
import java.util.Map;

/** Dishes of one kind handed in at a buffet table. */
class Serve
{
	final Dish dish;
	final int count;

	private Serve(Dish dish, int count)
	{
		this.dish = dish;
		this.count = count;
	}

	/**
	 * Compares the inventory between two ticks. Only counts as a serve if finished dishes leaving was
	 * the sole change and experience was gained, so dropping or eating them is not mistaken for one.
	 */
	static Serve detect(Map<Integer, Integer> before, Map<Integer, Integer> after, int xpGained)
	{
		if (before == null || xpGained <= 0)
		{
			return null;
		}
		for (Dish d : Dish.values())
		{
			int served = before.getOrDefault(d.servedItem, 0) - after.getOrDefault(d.servedItem, 0);
			if (served > 0 && without(before, d).equals(without(after, d)))
			{
				return new Serve(d, served);
			}
		}
		return null;
	}

	private static Map<Integer, Integer> without(Map<Integer, Integer> items, Dish dish)
	{
		Map<Integer, Integer> others = new HashMap<>(items);
		others.remove(dish.servedItem);
		return others;
	}
}
