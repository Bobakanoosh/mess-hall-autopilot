package com.messhallautopilot;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;

/**
 * A player who does exactly what they are told, one action per tick, in a simplified mess hall where
 * food burns at random and the meters wander.
 */
public class SimulationTest
{
	private static final int[] BURNT = {BURNT_MEAT, BURNT_PIE, BURNT_STEW, BURNT_PIZZA};

	private final MessPlanner planner = new MessPlanner();
	private Random random;
	private Map<Integer, Integer> inv;
	private double burnChance;
	private int[] served;

	private int count(int id)
	{
		return inv.getOrDefault(id, 0);
	}

	private int free()
	{
		return 28 - inv.values().stream().mapToInt(Integer::intValue).sum();
	}

	private void add(int id, int n)
	{
		inv.merge(id, n, Integer::sum);
		if (count(id) == 0)
		{
			inv.remove(id);
		}
		assertTrue("negative " + id, count(id) >= 0);
		assertTrue("too many items", free() >= 0);
	}

	private void take(int id, int n)
	{
		assertTrue("told to take " + id + " with a full inventory: " + inv, free() > 0);
		assertTrue("told to take " + n, n > 0);
		add(id, Math.min(n, free()));
	}

	private void combine(int a, int b, int product)
	{
		add(a, -1);
		add(b, -1);
		add(product, 1);
	}

	private void cook(int raw, int cooked, int burnt)
	{
		add(raw, -1);
		add(random.nextDouble() < burnChance ? burnt : cooked, 1);
	}

	private void perform(MessState step)
	{
		int amount = planner.takeAmount(step);
		switch (step)
		{
			case DROP_BURNT:
				for (int id : BURNT)
				{
					inv.remove(id);
				}
				break;
			case GET_MEAT:
				take(HOSIDIUS_SERVERY_RAW_MEAT, amount);
				break;
			case FILL_BOWLS:
				combineOne(BOWL_EMPTY, BOWL_WATER);
				break;
			case RETURN_BOWLS:
				assertTrue(count(BOWL_EMPTY) > 0);
				inv.remove(BOWL_EMPTY);
				break;
			case COOK_MEAT:
				cook(HOSIDIUS_SERVERY_RAW_MEAT, HOSIDIUS_SERVERY_COOKED_MEAT, BURNT_MEAT);
				break;
			case MIX_DOUGH:
				mix(HOSIDIUS_SERVERY_PASTRY_DOUGH);
				break;
			case MIX_BASE:
				mix(HOSIDIUS_SERVERY_PIZZA_BASE);
				break;
			case MAKE_SHELL:
				combine(HOSIDIUS_SERVERY_PASTRY_DOUGH, HOSIDIUS_SERVERY_PIEDISH, HOSIDIUS_SERVERY_PIE_SHELL);
				break;
			case FILL_PIE:
				combine(HOSIDIUS_SERVERY_PIE_SHELL, HOSIDIUS_SERVERY_COOKED_MEAT, HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE);
				break;
			case ADD_MEAT:
				combine(BOWL_WATER, HOSIDIUS_SERVERY_COOKED_MEAT, HOSIDIUS_SERVERY_MEATWATER);
				break;
			case ADD_MEAT_TO_POTATO:
				combine(HOSIDIUS_SERVERY_POTATOWATER, HOSIDIUS_SERVERY_COOKED_MEAT, HOSIDIUS_SERVERY_UNCOOKED_STEW);
				break;
			case ADD_POTATO:
				combine(HOSIDIUS_SERVERY_MEATWATER, HOSIDIUS_SERVERY_POTATO, HOSIDIUS_SERVERY_UNCOOKED_STEW);
				break;
			case ADD_TOMATO:
				combine(HOSIDIUS_SERVERY_PIZZA_BASE, HOSIDIUS_SERVERY_TOMATO, HOSIDIUS_SERVERY_INCOMPLETE_PIZZA);
				break;
			case ADD_CHEESE:
				combine(HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, HOSIDIUS_SERVERY_CHEESE, HOSIDIUS_SERVERY_UNCOOKED_PIZZA);
				break;
			case CUT_PINEAPPLE:
				assertTrue(count(KNIFE) > 0);
				combineOne(HOSIDIUS_SERVERY_PINEAPPLE, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS);
				break;
			case COMBINE_PIZZA:
				combine(HOSIDIUS_SERVERY_PLAIN_PIZZA, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS, HOSIDIUS_SERVERY_PINEAPPLE_PIZZA);
				break;
			case COOK:
				if (count(HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE) > 0)
				{
					cook(HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE, HOSIDIUS_SERVERY_MEAT_PIE, BURNT_PIE);
				}
				else if (count(HOSIDIUS_SERVERY_UNCOOKED_STEW) > 0)
				{
					cook(HOSIDIUS_SERVERY_UNCOOKED_STEW, HOSIDIUS_SERVERY_STEW, BURNT_STEW);
				}
				else
				{
					cook(HOSIDIUS_SERVERY_UNCOOKED_PIZZA, HOSIDIUS_SERVERY_PLAIN_PIZZA, BURNT_PIZZA);
				}
				break;
			case SERVE:
				int total = 0;
				for (Dish d : Dish.values())
				{
					served[d.ordinal()] += count(d.servedItem);
					total += count(d.servedItem);
					inv.remove(d.servedItem);
				}
				assertTrue("nothing to serve", total > 0);
				break;
			default:
				assertTrue("no way to do " + step, step.cupboardItem != -1);
				take(step.cupboardItem, amount);
		}
	}

	private void combineOne(int from, int to)
	{
		add(from, -1);
		add(to, 1);
	}

	private void mix(int product)
	{
		add(BOWL_WATER, -1);
		add(HOSIDIUS_SERVERY_POT_FLOUR, -1);
		add(product, 1);
		// The bowl comes back
		add(BOWL_EMPTY, 1);
	}

	private Map<Dish, Integer> randomScores()
	{
		Map<Dish, Integer> scores = new HashMap<>();
		for (Dish d : Dish.values())
		{
			scores.put(d, random.nextInt(1000));
		}
		return scores;
	}

	private void play(long seed, double burns, int junk, Dish forced, int level)
	{
		random = new Random(seed);
		burnChance = burns;
		inv = new HashMap<>();
		served = new int[3];
		if (junk > 0)
		{
			inv.put(COINS, junk);
		}
		planner.reset();
		planner.enter();

		int batches = 0;
		int sinceServe = 0;
		Dish during = null;
		StringBuilder log = new StringBuilder();
		while (batches < 12)
		{
			planner.update(new HashMap<>(inv), randomScores(), level, forced);
			MessState step = planner.next();
			log.append(planner.getDish()).append(' ').append(step).append(' ').append(inv).append('\n');
			if (++sinceServe > 400)
			{
				String text = log.toString();
				fail("stuck, seed " + seed + ":\n" + text.substring(Math.max(0, text.length() - 1500)));
			}

			boolean committed = inv.keySet().stream().anyMatch(id -> id == HOSIDIUS_SERVERY_RAW_MEAT
				|| id == HOSIDIUS_SERVERY_POT_FLOUR);
			if (during != null && committed)
			{
				assertEquals("switched mid-batch, seed " + seed + "\n" + log, during, planner.getDish());
			}
			during = committed ? planner.getDish() : null;

			MessState upcoming = planner.upcoming(step);
			assertTrue("predicted an inventory step " + upcoming, upcoming.objectId != -1);

			try
			{
				perform(step);
			}
			catch (AssertionError e)
			{
				String text = log.toString();
				throw new AssertionError(e.getMessage() + ", seed " + seed + ":\n"
					+ text.substring(Math.max(0, text.length() - 1500)), e);
			}
			if (step == MessState.SERVE)
			{
				batches++;
				sinceServe = 0;
			}
		}
	}

	@Test
	public void neverStuckWithoutBurning()
	{
		for (int seed = 0; seed < 50; seed++)
		{
			play(seed, 0, 0, null, 99);
		}
	}

	@Test
	public void neverStuckWhenFoodBurns()
	{
		for (int seed = 0; seed < 150; seed++)
		{
			play(seed, 0.05 + 0.4 * (seed % 5) / 4, 0, null, 99);
		}
	}

	@Test
	public void neverStuckCarryingOtherItems()
	{
		for (int seed = 0; seed < 100; seed++)
		{
			play(seed, 0.2, seed % 20, null, 99);
		}
	}

	@Test
	public void neverStuckOnASingleDish()
	{
		for (Dish d : Dish.values())
		{
			for (int seed = 0; seed < 50; seed++)
			{
				play(seed, 0.25, 0, d, 99);
				assertTrue(served[d.ordinal()] > 0);
			}
		}
	}

	@Test
	public void lowLevelsOnlyMakeWhatTheyCan()
	{
		for (int seed = 0; seed < 50; seed++)
		{
			play(seed, 0.2, 0, null, 30);
			assertEquals(0, served[Dish.PINEAPPLE_PIZZA.ordinal()]);
		}
	}

	@Test
	public void fullBatchesWhenNothingBurns()
	{
		play(1, 0, 0, Dish.MEAT_PIE, 99);
		assertEquals(12 * 14, served[Dish.MEAT_PIE.ordinal()]);
		play(1, 0, 0, Dish.STEW, 99);
		assertEquals(12 * 14, served[Dish.STEW.ordinal()]);
		play(1, 0, 0, Dish.PINEAPPLE_PIZZA, 99);
		assertEquals(12 * 13, served[Dish.PINEAPPLE_PIZZA.ordinal()]);
	}
}
