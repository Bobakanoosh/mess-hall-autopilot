package com.messhallautopilot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class XpModelTest
{
	private final XpModel model = new XpModel(Dish.STEW);

	@Test
	public void startsFromWikiAverage()
	{
		assertEquals(168, model.estimate(1 / 3.0), 0.001);
	}

	@Test
	public void learnsTheRealLine()
	{
		for (int i = 0; i < 100; i++)
		{
			double x = i / 100.0;
			model.observe(x, 100 + 80 * x);
		}
		assertEquals(116, model.estimate(0.2), 2);
		assertEquals(172, model.estimate(0.9), 2);
	}

	@Test
	public void oneObservationKeepsASensibleSlope()
	{
		model.observe(0.5, 200);
		assertEquals(200, model.estimate(0.5), 10);
		assertTrue(model.estimate(1) > model.estimate(0.5));
	}

	@Test
	public void survivesSaveAndLoad()
	{
		model.observe(0.3, 150);
		XpModel loaded = new XpModel(Dish.STEW);
		loaded.load(model.save());
		assertEquals(model.estimate(0.7), loaded.estimate(0.7), 1e-9);
		assertEquals(1, loaded.samples());
	}

	@Test
	public void ignoresCorruptSaves()
	{
		for (String bad : new String[]{"x", "1,2", "NaN,0,0,0,0", "", null})
		{
			model.load(bad);
			assertEquals(168, model.estimate(1 / 3.0), 0.001);
		}
	}

	/** Appreciation in tenths of a percent, and the XP for 14 stews. */
	private static final int[][] RECORDED = {{332, 2340}, {324, 2269}, {334, 2358}, {317, 2208}};

	@Test
	public void startingEstimateIsCloseToRecordedServes()
	{
		for (int[] r : RECORDED)
		{
			assertEquals(r[1] / 14.0, model.estimate(r[0] / 1000.0), 3);
		}
	}

	@Test
	public void learningImprovesOnRecordedServes()
	{
		XpModel learned = new XpModel(Dish.STEW);
		double before = 0;
		double after = 0;
		for (int[] r : RECORDED)
		{
			learned.observe(r[0] / 1000.0, r[1] / 14.0);
		}
		for (int[] r : RECORDED)
		{
			before += Math.pow(r[1] / 14.0 - model.estimate(r[0] / 1000.0), 2);
			after += Math.pow(r[1] / 14.0 - learned.estimate(r[0] / 1000.0), 2);
		}
		assertTrue(after < before);
	}
}
