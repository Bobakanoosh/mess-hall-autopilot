package com.messhallautopilot;

import java.util.HashMap;
import java.util.Map;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class MessPlannerTest
{
	private final MessPlanner planner = new MessPlanner();
	private Map<Dish, Integer> bars = bars(300, 200, 100);
	private int level = 99;
	private Dish forced;

	private static Map<Dish, Integer> bars(int pie, int stew, int pizza)
	{
		return Map.of(Dish.MEAT_PIE, pie, Dish.STEW, stew, Dish.PINEAPPLE_PIZZA, pizza);
	}

	/** Pairs of item id and quantity. */
	private void inv(int... pairs)
	{
		Map<Integer, Integer> items = new HashMap<>();
		for (int i = 0; i < pairs.length; i += 2)
		{
			items.put(pairs[i], pairs[i + 1]);
		}
		planner.update(items, bars, level, forced);
	}

	private void step(MessState expected, int... pairs)
	{
		inv(pairs);
		assertEquals(expected, planner.next());
	}

	@Test
	public void meatPieWalkthrough()
	{
		step(MessState.GET_BOWLS);
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 14);
		step(MessState.GET_FLOUR, BOWL_WATER, 14);
		step(MessState.MIX_DOUGH, BOWL_WATER, 14, HOSIDIUS_SERVERY_POT_FLOUR, 14);
		step(MessState.MIX_DOUGH, BOWL_WATER, 7, HOSIDIUS_SERVERY_POT_FLOUR, 7, BOWL_EMPTY, 7,
			HOSIDIUS_SERVERY_PASTRY_DOUGH, 7);
		step(MessState.RETURN_BOWLS, BOWL_EMPTY, 14, HOSIDIUS_SERVERY_PASTRY_DOUGH, 14);
		step(MessState.GET_DISHES, HOSIDIUS_SERVERY_PASTRY_DOUGH, 14);
		step(MessState.MAKE_SHELL, HOSIDIUS_SERVERY_PASTRY_DOUGH, 14, HOSIDIUS_SERVERY_PIEDISH, 14);
		step(MessState.GET_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 14);
		step(MessState.COOK_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14);
		step(MessState.FILL_PIE, HOSIDIUS_SERVERY_PIE_SHELL, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		step(MessState.COOK, HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE, 14);
		step(MessState.SERVE, HOSIDIUS_SERVERY_MEAT_PIE, 14);
		step(MessState.GET_BOWLS);
	}

	@Test
	public void stewWalkthrough()
	{
		bars = bars(100, 300, 200);
		step(MessState.GET_BOWLS);
		step(MessState.GET_MEAT, BOWL_EMPTY, 14);
		step(MessState.COOK_MEAT, BOWL_EMPTY, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14);
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 1, BOWL_WATER, 13, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		step(MessState.ADD_MEAT, BOWL_WATER, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		step(MessState.GET_POTATO, HOSIDIUS_SERVERY_MEATWATER, 14);
		step(MessState.ADD_POTATO, HOSIDIUS_SERVERY_MEATWATER, 14, HOSIDIUS_SERVERY_POTATO, 14);
		step(MessState.COOK, HOSIDIUS_SERVERY_UNCOOKED_STEW, 14);
		step(MessState.SERVE, HOSIDIUS_SERVERY_STEW, 14);
	}

	@Test
	public void potatoFirstStewIsSupported()
	{
		bars = bars(100, 300, 200);
		step(MessState.GET_MEAT, HOSIDIUS_SERVERY_POTATOWATER, 14);
		step(MessState.ADD_MEAT_TO_POTATO, HOSIDIUS_SERVERY_POTATOWATER, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
	}

	@Test
	public void pizzaWalkthrough()
	{
		bars = bars(100, 200, 300);
		step(MessState.GET_KNIFE);
		step(MessState.GET_BOWLS, KNIFE, 1);
		step(MessState.FILL_BOWLS, KNIFE, 1, BOWL_EMPTY, 13);
		step(MessState.GET_FLOUR, KNIFE, 1, BOWL_WATER, 13);
		step(MessState.MIX_BASE, KNIFE, 1, BOWL_WATER, 13, HOSIDIUS_SERVERY_POT_FLOUR, 13);
		step(MessState.RETURN_BOWLS, KNIFE, 1, BOWL_EMPTY, 13, HOSIDIUS_SERVERY_PIZZA_BASE, 13);
		step(MessState.GET_TOMATO, KNIFE, 1, HOSIDIUS_SERVERY_PIZZA_BASE, 13);
		step(MessState.ADD_TOMATO, KNIFE, 1, HOSIDIUS_SERVERY_PIZZA_BASE, 13, HOSIDIUS_SERVERY_TOMATO, 13);
		step(MessState.GET_CHEESE, KNIFE, 1, HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, 13);
		step(MessState.ADD_CHEESE, KNIFE, 1, HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, 13, HOSIDIUS_SERVERY_CHEESE, 13);
		step(MessState.GET_PINEAPPLE, KNIFE, 1, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13);
		step(MessState.CUT_PINEAPPLE, KNIFE, 1, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE, 13);
		step(MessState.COOK, KNIFE, 1, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS, 13);
		step(MessState.COMBINE_PIZZA, KNIFE, 1, HOSIDIUS_SERVERY_PLAIN_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS, 13);
		step(MessState.SERVE, KNIFE, 1, HOSIDIUS_SERVERY_PINEAPPLE_PIZZA, 13);
	}

	@Test
	public void switchesAfterServing()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 14);
		bars = bars(250, 310, 280);
		inv();
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void doesNotSwitchMidBatch()
	{
		inv();
		inv(BOWL_WATER, 14, HOSIDIUS_SERVERY_POT_FLOUR, 14);
		bars = bars(0, 1000, 500);
		inv(BOWL_WATER, 14, HOSIDIUS_SERVERY_POT_FLOUR, 14);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
		inv(HOSIDIUS_SERVERY_PASTRY_DOUGH, 14);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
	}

	@Test
	public void takingBowlsLocksTheDish()
	{
		inv();
		bars = bars(0, 1000, 500);
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 14);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
	}

	/** Reported bug: the sink lost its highlight partway through because stew overtook pie. */
	@Test
	public void sinkStaysHighlightedUntilAllBowlsAreFilled()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 14);
		step(MessState.GET_BOWLS);
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 14);
		bars = bars(318, 326, 100);
		for (int filled = 1; filled < 14; filled++)
		{
			step(MessState.FILL_BOWLS, BOWL_EMPTY, 14 - filled, BOWL_WATER, filled);
			assertEquals(Dish.MEAT_PIE, planner.getDish());
			bars = bars(0, 1000, 100);
		}
		step(MessState.GET_FLOUR, BOWL_WATER, 14);
	}

	@Test
	public void spareBowlsFromTheLastBatchDoNotLock()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 13, BOWL_EMPTY, 2);
		inv(BOWL_EMPTY, 2);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
		bars = bars(300, 310, 100);
		inv(BOWL_EMPTY, 2);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
		bars = bars(300, 320, 100);
		inv(BOWL_EMPTY, 2);
		assertEquals(Dish.STEW, planner.getDish());
		// Taking more commits to it
		bars = bars(1000, 0, 0);
		inv(BOWL_EMPTY, 14);
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void fillingSpareBowlsLocks()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 13, BOWL_EMPTY, 14);
		inv(BOWL_EMPTY, 14);
		inv(BOWL_EMPTY, 13, BOWL_WATER, 1);
		bars = bars(0, 1000, 0);
		inv(BOWL_EMPTY, 13, BOWL_WATER, 1);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
	}

	@Test
	public void changingTheDishSettingAppliesWhileHoldingBowls()
	{
		inv();
		inv(BOWL_EMPTY, 14);
		forced = Dish.STEW;
		inv(BOWL_EMPTY, 14);
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void levelLimitsAutomaticChoice()
	{
		bars = bars(100, 200, 900);
		level = 64;
		inv();
		assertEquals(Dish.STEW, planner.getDish());
		level = 24;
		inv();
		assertEquals(Dish.MEAT_PIE, planner.getDish());
		level = 19;
		step(MessState.IDLE);
	}

	@Test
	public void tieGoesToMoreExperience()
	{
		bars = bars(500, 500, 500);
		inv();
		assertEquals(Dish.PINEAPPLE_PIZZA, planner.getDish());
	}

	@Test
	public void leftoversDoNotBlockSwitching()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 12, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		bars = bars(100, 300, 200);
		step(MessState.GET_BOWLS, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		assertEquals(Dish.STEW, planner.getDish());
		assertEquals(2, planner.unusableLeftovers());
		assertEquals(13, planner.batchSize());
		step(MessState.COOK_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 2, BOWL_WATER, 13, HOSIDIUS_SERVERY_RAW_MEAT, 13);
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void leftoverShellsAreToppedUpForSameDish()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 12, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		step(MessState.GET_BOWLS, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		step(MessState.GET_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 15);
	}

	@Test
	public void servingOneDishKeepsAnotherThatIsReadyToCook()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 2, HOSIDIUS_SERVERY_UNCOOKED_STEW, 5);
		step(MessState.COOK, HOSIDIUS_SERVERY_UNCOOKED_STEW, 5);
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void followsThePlayerWhenTheyMakeSomethingElse()
	{
		inv();
		inv(HOSIDIUS_SERVERY_PIZZA_BASE, 13, KNIFE, 1);
		assertEquals(Dish.PINEAPPLE_PIZZA, planner.getDish());
	}

	@Test
	public void forcedDishOverridesBars()
	{
		forced = Dish.STEW;
		inv();
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void missingAppreciationKeepsCurrentDish()
	{
		bars = null;
		step(MessState.IDLE);
		bars = bars(300, 200, 100);
		inv();
		bars = null;
		inv();
		assertEquals(Dish.MEAT_PIE, planner.getDish());
	}

	@Test
	public void burntFoodIsDroppedOnceCookingIsDone()
	{
		step(MessState.COOK, HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE, 3, BURNT_PIE, 1);
		step(MessState.DROP_BURNT, HOSIDIUS_SERVERY_MEAT_PIE, 3, BURNT_PIE, 1);
	}

	private void take(int expected, MessState step, int... pairs)
	{
		step(step, pairs);
		assertEquals(expected, planner.takeAmount(planner.next()));
	}

	@Test
	public void takeAmountsForPie()
	{
		take(14, MessState.GET_BOWLS);
		take(50, MessState.GET_FLOUR, BOWL_WATER, 14);
		take(50, MessState.GET_DISHES, HOSIDIUS_SERVERY_PASTRY_DOUGH, 14);
		take(14, MessState.GET_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 14);
		// No more than there are shells for, or than fits
		take(11, MessState.GET_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 11);
		take(13, MessState.GET_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 15);
		take(1, MessState.GET_MEAT, HOSIDIUS_SERVERY_PIE_SHELL, 28);
	}

	@Test
	public void takeAmountsForStewMeat()
	{
		bars = bars(100, 300, 200);
		take(14, MessState.GET_MEAT, BOWL_EMPTY, 14);
		take(13, MessState.GET_MEAT, BOWL_EMPTY, 13);
		take(14, MessState.GET_MEAT, BOWL_EMPTY, 4, BOWL_WATER, 10);
		take(9, MessState.GET_MEAT, HOSIDIUS_SERVERY_POTATOWATER, 9);
	}

	@Test
	public void spareCookedMeatIsTakenIntoAccount()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 13, HOSIDIUS_SERVERY_COOKED_MEAT, 1);
		inv(HOSIDIUS_SERVERY_COOKED_MEAT, 1);
		take(12, MessState.GET_MEAT, HOSIDIUS_SERVERY_COOKED_MEAT, 1, HOSIDIUS_SERVERY_PIE_SHELL, 13);
	}

	@Test
	public void takeAmountForStewPotatoes()
	{
		bars = bars(100, 300, 200);
		take(50, MessState.GET_POTATO, HOSIDIUS_SERVERY_MEATWATER, 14);
		// Some meat burnt: 50 would leave surplus potatoes
		take(11, MessState.GET_POTATO, HOSIDIUS_SERVERY_MEATWATER, 11);
	}

	@Test
	public void takeAmountsForPizza()
	{
		bars = bars(100, 200, 300);
		take(2, MessState.GET_KNIFE);
		// Not empty, but 50 would leave no room for flour
		take(13, MessState.GET_BOWLS, KNIFE, 2);
		take(50, MessState.GET_FLOUR, KNIFE, 2, BOWL_WATER, 13);
		take(50, MessState.GET_TOMATO, KNIFE, 2, HOSIDIUS_SERVERY_PIZZA_BASE, 13);
		take(50, MessState.GET_CHEESE, KNIFE, 2, HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, 13);
		take(50, MessState.GET_PINEAPPLE, KNIFE, 2, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13);
	}

	@Test
	public void takeAmountToppingUpBowls()
	{
		take(12, MessState.GET_BOWLS, BOWL_WATER, 2);
	}

	private void entersWith(int cooking, Dish expected)
	{
		planner.reset();
		planner.enter();
		level = cooking;
		inv();
		assertEquals(expected, planner.getDish());
	}

	@Test
	public void enteringStartsTheDishForTheLevel()
	{
		for (Map<Dish, Integer> scores : new Map[]{bars(1000, 0, 0), null})
		{
			bars = scores;
			entersWith(99, Dish.PINEAPPLE_PIZZA);
			entersWith(65, Dish.PINEAPPLE_PIZZA);
			entersWith(64, Dish.STEW);
			entersWith(25, Dish.STEW);
			entersWith(24, Dish.MEAT_PIE);
			entersWith(20, Dish.MEAT_PIE);
			entersWith(19, null);
		}
	}

	@Test
	public void scoresDecideAfterTheFirstBatch()
	{
		planner.enter();
		step(MessState.GET_KNIFE);
		inv(BOWL_WATER, 13, KNIFE, 2);
		assertEquals(Dish.PINEAPPLE_PIZZA, planner.getDish());
		inv(HOSIDIUS_SERVERY_PINEAPPLE_PIZZA, 13, KNIFE, 2);
		inv(KNIFE, 2);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
	}

	@Test
	public void enteringKeepsABatchThatIsUnderway()
	{
		planner.enter();
		inv(HOSIDIUS_SERVERY_PIE_SHELL, 14);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
		planner.enter();
		inv(HOSIDIUS_SERVERY_PIE_SHELL, 14);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
	}

	@Test
	public void foodLostWhileAwayIsNotAServe()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 14);
		planner.enter();
		inv();
		assertEquals(Dish.PINEAPPLE_PIZZA, planner.getDish());
	}

	@Test
	public void forcedDishOverridesTheFirstBatch()
	{
		forced = Dish.STEW;
		planner.enter();
		inv();
		assertEquals(Dish.STEW, planner.getDish());
	}

	@Test
	public void burntStewMeatLeavesBowlsEmpty()
	{
		bars = bars(100, 300, 200);
		step(MessState.DROP_BURNT, BOWL_EMPTY, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 12, BURNT_MEAT, 2);
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 3, BOWL_WATER, 11, HOSIDIUS_SERVERY_COOKED_MEAT, 12);
		step(MessState.ADD_MEAT, BOWL_EMPTY, 2, BOWL_WATER, 12, HOSIDIUS_SERVERY_COOKED_MEAT, 12);
		step(MessState.GET_POTATO, BOWL_EMPTY, 2, HOSIDIUS_SERVERY_MEATWATER, 12);
		step(MessState.SERVE, BOWL_EMPTY, 2, HOSIDIUS_SERVERY_STEW, 12);
		step(MessState.GET_BOWLS, BOWL_EMPTY, 2);
	}

	@Test
	public void stewMeatWithoutBowls()
	{
		bars = bars(100, 300, 200);
		take(11, MessState.GET_BOWLS, HOSIDIUS_SERVERY_COOKED_MEAT, 11);
		// A spare piece of meat is not worth a trip
		step(MessState.GET_POTATO, HOSIDIUS_SERVERY_MEATWATER, 13, HOSIDIUS_SERVERY_COOKED_MEAT, 1);
	}

	@Test
	public void stewAcceptsBowlsThatAreAlreadyFilled()
	{
		bars = bars(100, 300, 200);
		step(MessState.GET_MEAT, BOWL_WATER, 14);
		step(MessState.ADD_MEAT, BOWL_WATER, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
	}

	/** At every step, the prediction must be the next world step that really follows. */
	private void upcomingMatches(int[]... inventories)
	{
		MessState[] steps = new MessState[inventories.length];
		MessState[] predicted = new MessState[inventories.length];
		for (int i = 0; i < inventories.length; i++)
		{
			inv(inventories[i]);
			steps[i] = planner.next();
			predicted[i] = planner.upcoming(steps[i]);
		}
		for (int i = 0; i < steps.length - 1; i++)
		{
			int j = i + 1;
			while (steps[j].objectId == -1)
			{
				j++;
			}
			assertEquals("after step " + i + ", " + steps[i], steps[j], predicted[i]);
		}
	}

	private static int[] of(int... pairs)
	{
		return pairs;
	}

	@Test
	public void upcomingForPie()
	{
		upcomingMatches(
			of(),
			of(BOWL_EMPTY, 14),
			of(BOWL_WATER, 14),
			of(BOWL_WATER, 14, HOSIDIUS_SERVERY_POT_FLOUR, 14),
			of(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_PASTRY_DOUGH, 14),
			of(HOSIDIUS_SERVERY_PASTRY_DOUGH, 14),
			of(HOSIDIUS_SERVERY_PASTRY_DOUGH, 14, HOSIDIUS_SERVERY_PIEDISH, 14),
			of(HOSIDIUS_SERVERY_PIE_SHELL, 14),
			of(HOSIDIUS_SERVERY_PIE_SHELL, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14),
			of(HOSIDIUS_SERVERY_PIE_SHELL, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14),
			of(HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE, 14),
			of(HOSIDIUS_SERVERY_MEAT_PIE, 14),
			of());
	}

	@Test
	public void upcomingForStew()
	{
		bars = bars(100, 300, 200);
		upcomingMatches(
			of(),
			of(BOWL_EMPTY, 14),
			of(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14),
			of(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 12, BURNT_MEAT, 2),
			of(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 12),
			of(BOWL_EMPTY, 2, BOWL_WATER, 12, HOSIDIUS_SERVERY_COOKED_MEAT, 12),
			of(BOWL_EMPTY, 2, HOSIDIUS_SERVERY_MEATWATER, 12),
			of(BOWL_EMPTY, 2, HOSIDIUS_SERVERY_MEATWATER, 12, HOSIDIUS_SERVERY_POTATO, 12),
			of(BOWL_EMPTY, 2, HOSIDIUS_SERVERY_UNCOOKED_STEW, 12),
			of(BOWL_EMPTY, 2, HOSIDIUS_SERVERY_STEW, 12),
			of(BOWL_EMPTY, 2));
	}

	@Test
	public void upcomingForPizza()
	{
		bars = bars(100, 200, 300);
		upcomingMatches(
			of(),
			of(KNIFE, 2),
			of(KNIFE, 2, BOWL_EMPTY, 13),
			of(KNIFE, 2, BOWL_WATER, 13),
			of(KNIFE, 2, BOWL_WATER, 13, HOSIDIUS_SERVERY_POT_FLOUR, 13),
			of(KNIFE, 2, BOWL_EMPTY, 13, HOSIDIUS_SERVERY_PIZZA_BASE, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_PIZZA_BASE, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_PIZZA_BASE, 13, HOSIDIUS_SERVERY_TOMATO, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, 13, HOSIDIUS_SERVERY_CHEESE, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_PLAIN_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS, 13),
			of(KNIFE, 2, HOSIDIUS_SERVERY_PINEAPPLE_PIZZA, 13),
			of(KNIFE, 2));
	}

	@Test
	public void nothingUpcomingWhenIdle()
	{
		level = 19;
		inv();
		assertEquals(MessState.IDLE, planner.upcoming(planner.next()));
	}

	@Test
	public void oneKnifeIsEnoughPartwayThrough()
	{
		bars = bars(100, 200, 300);
		take(1, MessState.GET_KNIFE, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE, 13);
		assertEquals(MessState.COOK, planner.upcoming(MessState.GET_KNIFE));
	}

	@Test
	public void oneBowlShortIsCloseEnough()
	{
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 13);
		planner.reset();
		step(MessState.GET_BOWLS, BOWL_EMPTY, 12);
	}

	@Test
	public void upcomingWhenFlourWasTakenFirst()
	{
		inv();
		step(MessState.FILL_BOWLS, BOWL_EMPTY, 14, HOSIDIUS_SERVERY_POT_FLOUR, 14);
		assertEquals(MessState.RETURN_BOWLS, planner.upcoming(MessState.FILL_BOWLS));
	}

	@Test
	public void upcomingWhileCookingStewMeat()
	{
		bars = bars(100, 300, 200);
		inv();
		step(MessState.COOK_MEAT, BOWL_WATER, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14);
		assertEquals(MessState.GET_POTATO, planner.upcoming(MessState.COOK_MEAT));
		step(MessState.COOK_MEAT, HOSIDIUS_SERVERY_RAW_MEAT, 14);
		assertEquals(MessState.GET_BOWLS, planner.upcoming(MessState.COOK_MEAT));
		step(MessState.COOK_MEAT, HOSIDIUS_SERVERY_POTATOWATER, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14);
		assertEquals(MessState.COOK, planner.upcoming(MessState.COOK_MEAT));
	}

	@Test
	public void spareWaterFromTheLastBatchDoesNotLock()
	{
		inv(HOSIDIUS_SERVERY_MEAT_PIE, 13, BOWL_WATER, 2);
		inv(BOWL_WATER, 2);
		assertEquals(Dish.MEAT_PIE, planner.getDish());
		bars = bars(0, 1000, 0);
		inv(BOWL_WATER, 2);
		assertEquals(Dish.STEW, planner.getDish());
	}
}
