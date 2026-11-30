package com.messhallautopilot;

import java.awt.Color;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ObjectID;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** Checks that steps, dishes and settings are defined consistently. */
public class DefinitionsTest
{
	@Test
	public void everyStepHasSomethingToHighlight()
	{
		for (MessState s : MessState.values())
		{
			if (s != MessState.IDLE)
			{
				assertFalse(s.name(), s.text.isEmpty());
				assertTrue(s.name(), s.objectId != -1 || s.inventoryItems.length > 0);
			}
		}
	}

	@Test
	public void cupboardItemsComeFromACupboard()
	{
		for (MessState s : MessState.values())
		{
			if (s.cupboardItem != -1)
			{
				assertTrue(s.name(), s.objectId == ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD
					|| s.objectId == ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS);
			}
		}
	}

	@Test
	public void repeatedStepsCombineTwoItemsAndExplainIt()
	{
		Set<Integer> products = new HashSet<>();
		for (MessState s : MessState.values())
		{
			if (s.repeatProduct() != -1)
			{
				assertEquals(s.name(), 2, s.inventoryItems.length);
				assertEquals(s.name(), -1, s.objectId);
				assertNotNull(s.name(), s.hint());
				assertTrue(s.name(), s.hint().startsWith("Repeatedly use"));
				products.add(s.repeatProduct());
			}
		}
		assertEquals(Set.of(HOSIDIUS_SERVERY_PASTRY_DOUGH, HOSIDIUS_SERVERY_PIZZA_BASE, HOSIDIUS_SERVERY_PIE_SHELL,
			HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE, HOSIDIUS_SERVERY_MEATWATER, HOSIDIUS_SERVERY_UNCOOKED_STEW,
			HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, HOSIDIUS_SERVERY_PINEAPPLE_PIZZA), products);
	}

	@Test
	public void mixingHintsNameTheRightKey()
	{
		assertTrue(MessState.MIX_DOUGH.hint().endsWith("hold 1"));
		assertTrue(MessState.MIX_BASE.hint().endsWith("hold 2"));
		assertNull(MessState.FILL_BOWLS.hint());
	}

	@Test
	public void dishesAreOrderedByExperienceAndLevel()
	{
		Dish[] dishes = Dish.values();
		for (int i = 1; i < dishes.length; i++)
		{
			assertTrue(dishes[i].wikiXp > dishes[i - 1].wikiXp);
			assertTrue(dishes[i].level > dishes[i - 1].level);
		}
	}

	@Test
	public void dishPiecesAreExclusiveAndConsistent()
	{
		Set<Integer> seen = new HashSet<>();
		for (Dish d : Dish.values())
		{
			assertTrue(d.pieces.contains(d.servedItem));
			assertTrue(d.pieces.containsAll(d.latePieces));
			assertFalse(d.latePieces.contains(d.servedItem));
			for (int piece : d.pieces)
			{
				assertTrue(d + " " + piece, seen.add(piece));
				assertTrue(d.uses(piece));
				assertFalse(d.ingredients.contains(piece));
			}
			d.ingredients.forEach(i -> assertTrue(d.uses(i)));
			assertTrue(d.uses(BOWL_EMPTY));
			assertTrue(d.uses(BOWL_WATER));
			assertEquals(d == Dish.PINEAPPLE_PIZZA, d.uses(KNIFE));
			assertFalse(d.uses(COINS));
		}
	}

	@Test
	public void dishSettingCoversEveryDish()
	{
		assertNull(DishMode.BEST_XP.dish);
		assertNull(DishMode.HIGHEST_APPRECIATION.dish);
		for (Dish d : Dish.values())
		{
			assertEquals(d, DishMode.valueOf(d.name()).dish);
			assertEquals(d.toString(), DishMode.valueOf(d.name()).toString());
		}
	}

	@Test
	public void settingDefaults()
	{
		MessHallAutopilotConfig config = new MessHallAutopilotConfig()
		{
		};
		assertEquals(DishMode.BEST_XP, config.dishMode());
		assertTrue(config.showPanel());
		assertTrue(config.showNextStep());
		assertEquals(Color.CYAN, config.currentStepColor());
		assertEquals(new Color(255, 255, 150), config.nextStepColor());
		assertEquals(Color.GREEN, config.dragItemColor());
		assertEquals(Color.MAGENTA, config.dragTargetColor());
		assertEquals(Color.MAGENTA, config.knifeColor());
		assertEquals(Color.GREEN, config.chunksColor());
		assertEquals(Color.WHITE, config.hintColor());
		assertEquals(Color.GREEN, config.panelColor());
	}

	private static Serve serve(Map<Integer, Integer> before, Map<Integer, Integer> after, int xp)
	{
		return Serve.detect(before, after, xp);
	}

	@Test
	public void recognisesServes()
	{
		Serve all = serve(Map.of(HOSIDIUS_SERVERY_STEW, 14, KNIFE, 1), Map.of(KNIFE, 1), 2300);
		assertEquals(Dish.STEW, all.dish);
		assertEquals(14, all.count);
		Serve one = serve(Map.of(HOSIDIUS_SERVERY_MEAT_PIE, 14), Map.of(HOSIDIUS_SERVERY_MEAT_PIE, 13), 160);
		assertEquals(Dish.MEAT_PIE, one.dish);
		assertEquals(1, one.count);
	}

	@Test
	public void doesNotMistakeOtherThingsForServes()
	{
		Map<Integer, Integer> stews = Map.of(HOSIDIUS_SERVERY_STEW, 14);
		assertNull("first tick", serve(null, stews, 100));
		assertNull("dropped", serve(stews, Map.of(), 0));
		assertNull("cooked one", serve(Map.of(HOSIDIUS_SERVERY_UNCOOKED_STEW, 1), Map.of(HOSIDIUS_SERVERY_STEW, 1), 4));
		assertNull("other items changed", serve(stews, Map.of(KNIFE, 1), 2300));
		assertNull("nothing changed", serve(stews, stews, 4));
	}
}
