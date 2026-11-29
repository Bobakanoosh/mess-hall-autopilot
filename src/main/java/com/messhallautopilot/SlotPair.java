package com.messhallautopilot;

/**
 * The last slot of each of two items that are repeatedly used on each other. Keeping them side by
 * side at the end of the inventory means the mouse barely has to move between clicks.
 */
class SlotPair
{
	private static final int COLUMNS = 4;
	private static final int MIN_PAIRS = 3;

	/** The later of the two slots, which stays where it is. */
	final int anchor;
	/** The other item's last slot. */
	final int partner;

	private SlotPair(int anchor, int partner)
	{
		this.anchor = anchor;
		this.partner = partner;
	}

	/** Returns null when they are apart and there are too few for moving them to pay off. */
	static SlotPair find(int[] slots, int itemA, int itemB)
	{
		int lastA = -1;
		int lastB = -1;
		int countA = 0;
		int countB = 0;
		for (int i = 0; i < slots.length; i++)
		{
			if (slots[i] == itemA)
			{
				lastA = i;
				countA++;
			}
			else if (slots[i] == itemB)
			{
				lastB = i;
				countB++;
			}
		}
		if (countA == 0 || countB == 0)
		{
			return null;
		}
		SlotPair pair = new SlotPair(Math.max(lastA, lastB), Math.min(lastA, lastB));
		// Once side by side they stay the pair to click, down to the last two
		return pair.isAdjacent() || Math.min(countA, countB) >= MIN_PAIRS ? pair : null;
	}

	/** Where the partner should go: left of the anchor, or above it in the first column. */
	int target()
	{
		return anchor % COLUMNS == 0 ? anchor - COLUMNS : anchor - 1;
	}

	boolean isAdjacent()
	{
		return partner == target() || partner == anchor - COLUMNS;
	}
}
