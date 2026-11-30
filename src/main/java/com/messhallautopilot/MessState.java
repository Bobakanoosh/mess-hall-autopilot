package com.messhallautopilot;

import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;

/** The next action, with the object and items that should be highlighted for it. */
enum MessState
{
	IDLE("", -1, -1),
	DROP_BURNT("Drop the burnt food", -1, -1,
		ItemID.BURNT_MEAT, ItemID.BURNT_PIE, ItemID.BURNT_STEW, ItemID.BURNT_PIZZA),

	GET_KNIFE("Take a knife", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, ItemID.KNIFE),
	GET_BOWLS("Take bowls", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, ItemID.BOWL_EMPTY),
	FILL_BOWLS("Fill the bowls", ObjectID.RIMMINGTON_SINK, -1, ItemID.BOWL_EMPTY),
	RETURN_BOWLS("Use a bowl on the utensil cupboard", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, -1, ItemID.BOWL_EMPTY),
	GET_FLOUR("Take flour", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD, ItemID.HOSIDIUS_SERVERY_POT_FLOUR),

	GET_MEAT("Take raw meat", ObjectID.HOSIDIUS_SERVERY_MEAT, -1),
	COOK_MEAT("Cook the meat", ObjectID.IZNOT_CLAY_RANGE, -1, ItemID.HOSIDIUS_SERVERY_RAW_MEAT),

	MIX_DOUGH("Mix: choose pastry dough", -1, -1, ItemID.BOWL_WATER, ItemID.HOSIDIUS_SERVERY_POT_FLOUR),
	GET_DISHES("Take pie dishes", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, ItemID.HOSIDIUS_SERVERY_PIEDISH),
	MAKE_SHELL("Make pie shells", -1, -1,
		ItemID.HOSIDIUS_SERVERY_PASTRY_DOUGH, ItemID.HOSIDIUS_SERVERY_PIEDISH),
	FILL_PIE("Fill the pies", -1, -1,
		ItemID.HOSIDIUS_SERVERY_PIE_SHELL, ItemID.HOSIDIUS_SERVERY_COOKED_MEAT),

	ADD_MEAT("Add meat to the bowls", -1, -1, ItemID.BOWL_WATER, ItemID.HOSIDIUS_SERVERY_COOKED_MEAT),
	ADD_MEAT_TO_POTATO("Add meat to the stew", -1, -1,
		ItemID.HOSIDIUS_SERVERY_POTATOWATER, ItemID.HOSIDIUS_SERVERY_COOKED_MEAT),
	GET_POTATO("Take potatoes", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD, ItemID.HOSIDIUS_SERVERY_POTATO),
	ADD_POTATO("Add potato to the stew", -1, -1,
		ItemID.HOSIDIUS_SERVERY_MEATWATER, ItemID.HOSIDIUS_SERVERY_POTATO),

	MIX_BASE("Mix: choose pizza base", -1, -1, ItemID.BOWL_WATER, ItemID.HOSIDIUS_SERVERY_POT_FLOUR),
	GET_TOMATO("Take tomatoes", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD, ItemID.HOSIDIUS_SERVERY_TOMATO),
	ADD_TOMATO("Add tomato", -1, -1, ItemID.HOSIDIUS_SERVERY_PIZZA_BASE, ItemID.HOSIDIUS_SERVERY_TOMATO),
	GET_CHEESE("Take cheese", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD, ItemID.HOSIDIUS_SERVERY_CHEESE),
	ADD_CHEESE("Add cheese", -1, -1, ItemID.HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, ItemID.HOSIDIUS_SERVERY_CHEESE),
	GET_PINEAPPLE("Take pineapples", ObjectID.HOSIDIUS_SERVERY_CUPBOARD_FOOD, ItemID.HOSIDIUS_SERVERY_PINEAPPLE),
	CUT_PINEAPPLE("Cut the pineapples", -1, -1, ItemID.KNIFE, ItemID.HOSIDIUS_SERVERY_PINEAPPLE),
	COMBINE_PIZZA("Add pineapple", -1, -1,
		ItemID.HOSIDIUS_SERVERY_PLAIN_PIZZA, ItemID.HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS),

	COOK("Cook at the clay oven", ObjectID.IZNOT_CLAY_RANGE, -1,
		ItemID.HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE,
		ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW,
		ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA),
	SERVE("Serve at a buffet table", ObjectID.HOSIDIUS_SERVERY_DEPOSIT, -1,
		ItemID.HOSIDIUS_SERVERY_MEAT_PIE,
		ItemID.HOSIDIUS_SERVERY_STEW,
		ItemID.HOSIDIUS_SERVERY_PINEAPPLE_PIZZA);

	final String text;
	/** Object to highlight, or -1. */
	final int objectId;
	/** Item to highlight inside the servery cupboard interface, or -1. */
	final int cupboardItem;
	/** Items to highlight in the inventory. */
	final int[] inventoryItems;

	/** Text to draw over the highlight for actions that need explaining, or null. */
	String hint()
	{
		switch (this)
		{
			case RETURN_BOWLS:
				return "Use an empty bowl on this to return them all";
			case MIX_DOUGH:
				return "Repeatedly use flour on water and hold 1";
			case MIX_BASE:
				return "Repeatedly use flour on water and hold 2";
			case MAKE_SHELL:
				return "Repeatedly use dough on dish";
			case FILL_PIE:
				return "Repeatedly use meat on pie shell";
			case ADD_MEAT:
			case ADD_MEAT_TO_POTATO:
				return "Repeatedly use meat on bowl";
			case ADD_POTATO:
				return "Repeatedly use potato on bowl";
			case ADD_TOMATO:
				return "Repeatedly use tomato on base";
			case ADD_CHEESE:
				return "Repeatedly use cheese on pizza";
			case COMBINE_PIZZA:
				return "Repeatedly use pineapple chunks on pizza";
			default:
				return null;
		}
	}

	/** An amount of what this step takes from a station, e.g. "14 bowls". Null for other steps. */
	String takeLabel(int amount)
	{
		String item;
		switch (this)
		{
			case GET_KNIFE:
				item = amount == 1 ? "knife" : "knives";
				break;
			case GET_BOWLS:
				item = amount == 1 ? "bowl" : "bowls";
				break;
			case GET_FLOUR:
				item = "flour";
				break;
			case GET_MEAT:
				item = "meat";
				break;
			case GET_DISHES:
				item = amount == 1 ? "pie dish" : "pie dishes";
				break;
			case GET_POTATO:
				item = amount == 1 ? "potato" : "potatoes";
				break;
			case GET_TOMATO:
				item = amount == 1 ? "tomato" : "tomatoes";
				break;
			case GET_CHEESE:
				item = "cheese";
				break;
			case GET_PINEAPPLE:
				item = amount == 1 ? "pineapple" : "pineapples";
				break;
			default:
				return null;
		}
		return amount + " " + item;
	}

	/** What repeatedly combining two inventory items makes, or -1 for other steps. */
	int repeatProduct()
	{
		switch (this)
		{
			case MIX_DOUGH:
				return ItemID.HOSIDIUS_SERVERY_PASTRY_DOUGH;
			case MIX_BASE:
				return ItemID.HOSIDIUS_SERVERY_PIZZA_BASE;
			case MAKE_SHELL:
				return ItemID.HOSIDIUS_SERVERY_PIE_SHELL;
			case FILL_PIE:
				return ItemID.HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE;
			case ADD_MEAT:
				return ItemID.HOSIDIUS_SERVERY_MEATWATER;
			case ADD_MEAT_TO_POTATO:
			case ADD_POTATO:
				return ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW;
			case ADD_TOMATO:
				return ItemID.HOSIDIUS_SERVERY_INCOMPLETE_PIZZA;
			case ADD_CHEESE:
				return ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA;
			case COMBINE_PIZZA:
				return ItemID.HOSIDIUS_SERVERY_PINEAPPLE_PIZZA;
			default:
				return -1;
		}
	}

	MessState(String text, int objectId, int cupboardItem, int... inventoryItems)
	{
		this.text = text;
		this.objectId = objectId;
		this.cupboardItem = cupboardItem;
		this.inventoryItems = inventoryItems;
	}
}
