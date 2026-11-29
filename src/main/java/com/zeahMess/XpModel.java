package com.zeahMess;

import java.util.Arrays;

/**
 * Estimates the experience for serving one dish as a straight line over appreciation. The game's
 * formula is not published, so the line is fitted to the player's own serves. Until there are any,
 * it is proportional to appreciation and passes through the wiki's average at a third, which is
 * where recorded stew serves gave the wiki's number. Proportionality is an assumption: recorded
 * serves only cover 31.7-33.4%, where experience rose slightly faster than that.
 */
class XpModel
{
	private static final double PRIOR_WEIGHT = 0.1;
	private static final double WIKI_APPRECIATION = 1 / 3.0;
	private static final int SUMS = 5;

	private final double wikiXp;
	/** n, sum x, sum y, sum x*x, sum x*y; x is appreciation from 0 to 1. */
	private double[] sums = new double[SUMS];

	XpModel(Dish dish)
	{
		wikiXp = dish == Dish.PINEAPPLE_PIZZA ? 369 : dish == Dish.STEW ? 168 : 160;
	}

	void observe(double appreciation, double xp)
	{
		add(sums, appreciation, xp, 1);
	}

	double estimate(double appreciation)
	{
		double[] s = sums.clone();
		add(s, 0, 0, PRIOR_WEIGHT);
		add(s, WIKI_APPRECIATION, wikiXp, PRIOR_WEIGHT);
		add(s, 2 * WIKI_APPRECIATION, 2 * wikiXp, PRIOR_WEIGHT);
		// The prior alone spans several appreciation levels, so the denominator is never zero
		double slope = (s[0] * s[4] - s[1] * s[2]) / (s[0] * s[3] - s[1] * s[1]);
		double intercept = (s[2] - slope * s[1]) / s[0];
		return Math.max(0, intercept + slope * appreciation);
	}

	int samples()
	{
		return (int) sums[0];
	}

	private static void add(double[] s, double x, double y, double weight)
	{
		s[0] += weight;
		s[1] += weight * x;
		s[2] += weight * y;
		s[3] += weight * x * x;
		s[4] += weight * x * y;
	}

	String save()
	{
		return sums[0] + "," + sums[1] + "," + sums[2] + "," + sums[3] + "," + sums[4];
	}

	void load(String saved)
	{
		sums = new double[SUMS];
		if (saved == null)
		{
			return;
		}
		try
		{
			double[] parsed = Arrays.stream(saved.split(",")).mapToDouble(Double::parseDouble).toArray();
			if (parsed.length == SUMS && Arrays.stream(parsed).allMatch(v -> v >= 0 && v < 1e12))
			{
				sums = parsed;
			}
		}
		catch (NumberFormatException e)
		{
			// Start learning afresh
		}
	}
}
