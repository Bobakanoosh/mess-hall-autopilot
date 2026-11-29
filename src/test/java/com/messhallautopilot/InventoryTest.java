package com.messhallautopilot;

import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class InventoryTest
{
	/** There is no container for an inventory that has been empty since logging in. */
	@Test
	public void missingInventoryIsEmpty()
	{
		assertTrue(MessHallAutopilotPlugin.countSlots(null).isEmpty());
	}
}
