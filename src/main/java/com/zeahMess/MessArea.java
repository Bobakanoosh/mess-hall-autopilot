package com.zeahMess;

/** The floor of the mess hall, as outlined on the OSRS Wiki. */
class MessArea
{
	private MessArea()
	{
	}

	static boolean contains(int x, int y, int plane)
	{
		return plane == 0
			&& (inside(x, y, 1635, 3631, 1646, 3635)
			|| inside(x, y, 1638, 3618, 1646, 3631)
			|| inside(x, y, 1635, 3618, 1637, 3622)
			|| inside(x, y, 1647, 3623, 1648, 3630));
	}

	private static boolean inside(int x, int y, int west, int south, int east, int north)
	{
		return x >= west && x <= east && y >= south && y <= north;
	}
}
