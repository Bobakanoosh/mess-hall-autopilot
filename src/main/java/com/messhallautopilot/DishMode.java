package com.messhallautopilot;

public enum DishMode
{
	BEST_XP("Best XP", null),
	HIGHEST_APPRECIATION("Highest appreciation", null),
	MEAT_PIE("Meat pie", Dish.MEAT_PIE),
	STEW("Stew", Dish.STEW),
	PINEAPPLE_PIZZA("Pineapple pizza", Dish.PINEAPPLE_PIZZA);

	private final String displayName;
	final Dish dish;

	DishMode(String displayName, Dish dish)
	{
		this.displayName = displayName;
		this.dish = dish;
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
