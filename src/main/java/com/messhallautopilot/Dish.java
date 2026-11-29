package com.messhallautopilot;

import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * A servery dish. Declared from least to most experience, so that ties in appreciation go to the
 * later constant.
 */
enum Dish
{
	MEAT_PIE("Meat pie", ItemID.HOSIDIUS_SERVERY_MEAT_PIE, 20, 160,
		Set.of(
			ItemID.HOSIDIUS_SERVERY_PASTRY_DOUGH,
			ItemID.HOSIDIUS_SERVERY_PIE_SHELL,
			ItemID.HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE,
			ItemID.HOSIDIUS_SERVERY_MEAT_PIE),
		Set.of(ItemID.HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE),
		Set.of(
			ItemID.HOSIDIUS_SERVERY_POT_FLOUR,
			ItemID.HOSIDIUS_SERVERY_PIEDISH,
			ItemID.HOSIDIUS_SERVERY_RAW_MEAT,
			ItemID.HOSIDIUS_SERVERY_COOKED_MEAT)),
	STEW("Stew", ItemID.HOSIDIUS_SERVERY_STEW, 25, 168,
		Set.of(
			ItemID.HOSIDIUS_SERVERY_MEATWATER,
			ItemID.HOSIDIUS_SERVERY_POTATOWATER,
			ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW,
			ItemID.HOSIDIUS_SERVERY_STEW),
		Set.of(ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW),
		Set.of(
			ItemID.HOSIDIUS_SERVERY_RAW_MEAT,
			ItemID.HOSIDIUS_SERVERY_COOKED_MEAT,
			ItemID.HOSIDIUS_SERVERY_POTATO)),
	PINEAPPLE_PIZZA("Pineapple pizza", ItemID.HOSIDIUS_SERVERY_PINEAPPLE_PIZZA, 65, 369,
		Set.of(
			ItemID.HOSIDIUS_SERVERY_PIZZA_BASE,
			ItemID.HOSIDIUS_SERVERY_INCOMPLETE_PIZZA,
			ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA,
			ItemID.HOSIDIUS_SERVERY_PLAIN_PIZZA,
			ItemID.HOSIDIUS_SERVERY_PINEAPPLE_PIZZA),
		Set.of(ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA, ItemID.HOSIDIUS_SERVERY_PLAIN_PIZZA),
		Set.of(
			ItemID.HOSIDIUS_SERVERY_POT_FLOUR,
			ItemID.HOSIDIUS_SERVERY_TOMATO,
			ItemID.HOSIDIUS_SERVERY_CHEESE,
			ItemID.HOSIDIUS_SERVERY_PINEAPPLE,
			ItemID.HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS));

	private final String displayName;
	/** The finished item, which is also the item whose count is the dish's appreciation. */
	final int servedItem;
	final int level;
	/** Average experience for serving one, according to the OSRS Wiki. */
	final int wikiXp;
	/** Items that only exist while making this dish. */
	final Set<Integer> pieces;
	/** Pieces that are ready to be cooked or finished. */
	final Set<Integer> latePieces;
	final Set<Integer> ingredients;

	Dish(String displayName, int servedItem, int level, int wikiXp, Set<Integer> pieces, Set<Integer> latePieces,
		Set<Integer> ingredients)
	{
		this.displayName = displayName;
		this.servedItem = servedItem;
		this.level = level;
		this.wikiXp = wikiXp;
		this.pieces = pieces;
		this.latePieces = latePieces;
		this.ingredients = ingredients;
	}

	boolean uses(int itemId)
	{
		return pieces.contains(itemId) || ingredients.contains(itemId)
			|| itemId == ItemID.BOWL_EMPTY || itemId == ItemID.BOWL_WATER
			|| (this == PINEAPPLE_PIZZA && itemId == ItemID.KNIFE);
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
