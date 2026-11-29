package com.messhallautopilot;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MessAreaTest
{
	@Test
	public void containsTheKitchenAndHall()
	{
		// Beside the cupboards, sink, meat table, oven and buffet table
		assertTrue(MessArea.contains(1645, 3624, 0));
		assertTrue(MessArea.contains(1644, 3627, 0));
		assertTrue(MessArea.contains(1645, 3629, 0));
		assertTrue(MessArea.contains(1647, 3627, 0));
		assertTrue(MessArea.contains(1640, 3628, 0));
		// Dining areas
		assertTrue(MessArea.contains(1636, 3634, 0));
		assertTrue(MessArea.contains(1636, 3620, 0));
	}

	@Test
	public void excludesOutside()
	{
		assertFalse(MessArea.contains(1630, 3627, 0));
		assertFalse(MessArea.contains(1652, 3627, 0));
		assertFalse(MessArea.contains(1642, 3615, 0));
		assertFalse(MessArea.contains(1642, 3640, 0));
		assertFalse(MessArea.contains(1642, 3627, 1));
	}
}
