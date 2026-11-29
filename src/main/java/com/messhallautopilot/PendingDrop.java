package com.messhallautopilot;

import java.util.EnumMap;
import java.util.Map;

/**
 * Serving does not lower the appreciation at once: the soldiers eat their way through the food. In
 * recorded serves, 14 dishes took 3.5% off over about 30 seconds (0.5% every 5 seconds), and the
 * other two dishes gained half of that each. This tracks how much of that is still to come.
 */
class PendingDrop
{
	/** In tenths of a percent, like appreciation. */
	private static final double PER_DISH = 2.5;
	private static final double PER_TICK = 0.6;

	private final Map<Dish, Double> pending = new EnumMap<>(Dish.class);

	void served(Dish dish, int count)
	{
		pending.merge(dish, count * PER_DISH, Double::sum);
	}

	void tick()
	{
		pending.replaceAll((d, drop) -> drop - PER_TICK);
		pending.values().removeIf(drop -> drop <= 0);
	}

	void clear()
	{
		pending.clear();
	}

	/** The appreciation once the food that has already been served is eaten. */
	Map<Dish, Integer> settle(Map<Dish, Integer> appreciation)
	{
		Map<Dish, Integer> result = new EnumMap<>(Dish.class);
		appreciation.forEach((dish, current) ->
		{
			double settled = current;
			for (Map.Entry<Dish, Double> e : pending.entrySet())
			{
				settled += e.getKey() == dish ? -e.getValue() : e.getValue() / 2;
			}
			result.put(dish, (int) Math.round(Math.max(0, Math.min(1000, settled))));
		});
		return result;
	}
}
