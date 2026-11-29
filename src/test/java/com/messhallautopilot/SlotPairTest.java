package com.messhallautopilot;

import java.util.Arrays;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class SlotPairTest
{
	private static final int BOWL = 1;
	private static final int POTATO = 2;

	private static int[] inventory(int bowls, int total)
	{
		int[] slots = new int[28];
		Arrays.fill(slots, 0, bowls, BOWL);
		Arrays.fill(slots, bowls, total, POTATO);
		return slots;
	}

	@Test
	public void suggestsSwapNextToLastSlot()
	{
		SlotPair pair = SlotPair.find(inventory(14, 28), BOWL, POTATO);
		assertFalse(pair.isAdjacent());
		assertEquals(27, pair.anchor);
		assertEquals(13, pair.partner);
		assertEquals(26, pair.target());
	}

	@Test
	public void swappingMakesThemAdjacent()
	{
		int[] slots = inventory(14, 28);
		slots[13] = POTATO;
		slots[26] = BOWL;
		assertTrue(SlotPair.find(slots, BOWL, POTATO).isAdjacent());
		assertTrue(SlotPair.find(slots, POTATO, BOWL).isAdjacent());
	}

	@Test
	public void verticalNeighboursAreAdjacent()
	{
		int[] slots = inventory(13, 28);
		slots[23] = BOWL;
		assertTrue(SlotPair.find(slots, BOWL, POTATO).isAdjacent());
	}

	@Test
	public void firstColumnTargetsTheSlotAbove()
	{
		assertEquals(20, SlotPair.find(inventory(12, 25), BOWL, POTATO).target());
	}

	@Test
	public void slotsWrappingRowsAreNotAdjacent()
	{
		// Slots 23 and 24 are at opposite ends of neighbouring rows
		int[] slots = inventory(12, 25);
		slots[23] = BOWL;
		assertFalse(SlotPair.find(slots, BOWL, POTATO).isAdjacent());
	}

	@Test
	public void staysPairedUntilTheLastItems()
	{
		// Two bowls and two potatoes left, as at the end of a batch
		int[] slots = new int[28];
		slots[12] = BOWL;
		slots[25] = POTATO;
		slots[26] = BOWL;
		slots[27] = POTATO;
		assertPaired(slots);

		slots[12] = 0;
		slots[25] = 0;
		assertPaired(slots);
	}

	private static void assertPaired(int[] slots)
	{
		SlotPair pair = SlotPair.find(slots, BOWL, POTATO);
		assertNotNull(pair);
		assertTrue(pair.isAdjacent());
		assertEquals(27, pair.anchor);
		assertEquals(26, pair.partner);
	}

	@Test
	public void notWorthItForFewItems()
	{
		assertNull(SlotPair.find(inventory(2, 28), BOWL, POTATO));
		assertNull(SlotPair.find(new int[28], BOWL, POTATO));
	}
}
