package com.messhallautopilot;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

/**
 * Decides which dish to make and what the next step is. Has no client dependencies: it is fed item
 * counts and scores once per tick.
 */
class MessPlanner
{
	private static final int INVENTORY_SIZE = 28;
	/** Suggested when filling the inventory takes no more than is needed anyway. */
	static final int TAKE_ALL = 50;
	/** Lead (2% appreciation or 2 XP) another dish needs to replace one that is not started. */
	private static final int SWITCH_MARGIN = 20;

	private Map<Integer, Integer> items = Map.of();
	/** Surplus from the previous batch (e.g. shells whose meat burnt). Never ties us to a dish. */
	private final Map<Integer, Integer> leftovers = new HashMap<>();
	/** Bowls that were already there when the last batch was served. */
	private int leftoverEmpty;
	private int leftoverWater;
	private Dish dish;
	/** Until the first batch is served, the dish is picked by level instead of by score. */
	private boolean firstBatch;

	Dish getDish()
	{
		return dish;
	}

	/** Call when the player walks into the mess. A batch that is already underway is kept. */
	void enter()
	{
		firstBatch = true;
		// Items that left the inventory while away were not served
		items = Map.of();
	}

	void reset()
	{
		dish = null;
		firstBatch = false;
		items = Map.of();
		leftovers.clear();
		leftoverEmpty = 0;
		leftoverWater = 0;
	}

	/**
	 * @param newItems inventory item id to number of slots
	 * @param scores   higher is better; null when appreciation is not known yet
	 * @param level    Cooking level; dishes above it are not chosen automatically
	 * @param forced   dish picked by the user, or null to choose by score
	 */
	void update(Map<Integer, Integer> newItems, Map<Dish, Integer> scores, int level, Dish forced)
	{
		Map<Integer, Integer> previous = items;
		items = newItems;

		leftovers.replaceAll((id, count) -> Math.min(count, count(id)));
		leftoverEmpty = Math.min(leftoverEmpty, count(ItemID.BOWL_EMPTY));
		leftoverWater = Math.min(leftoverWater, count(ItemID.BOWL_WATER));

		boolean served = false;
		for (Dish d : Dish.values())
		{
			served |= previous.getOrDefault(d.servedItem, 0) > 0 && !has(d.servedItem)
				&& d.latePieces.stream().noneMatch(this::has);
		}
		if (served)
		{
			firstBatch = false;
			leftovers.clear();
			leftovers.putAll(items);
			leftoverEmpty = count(ItemID.BOWL_EMPTY);
			leftoverWater = count(ItemID.BOWL_WATER);
			leftovers.remove(ItemID.BOWL_EMPTY);
			leftovers.remove(ItemID.BOWL_WATER);
			// Another dish that is already cooked or ready to cook is not a leftover
			for (Dish d : Dish.values())
			{
				leftovers.remove(d.servedItem);
				leftovers.keySet().removeAll(d.latePieces);
			}
		}

		// Whatever is physically being made wins, so a batch is never abandoned halfway
		if (dish == null || !hasPieces(dish))
		{
			for (Dish d : Dish.values())
			{
				if (hasPieces(d))
				{
					dish = d;
					return;
				}
			}
		}

		if (dish != null && isStarted(dish))
		{
			return;
		}

		if (forced != null)
		{
			dish = forced;
		}
		else if (dish != null && dish.level <= level && hasNewBowls())
		{
			// Taking or filling bowls commits to the dish, as the next step differs between dishes
			return;
		}
		else if (firstBatch)
		{
			dish = bestForLevel(level);
		}
		else if (scores != null)
		{
			dish = choose(scores, level);
		}
	}

	private static Dish bestForLevel(int level)
	{
		Dish best = null;
		for (Dish d : Dish.values())
		{
			if (d.level <= level)
			{
				best = d;
			}
		}
		return best;
	}

	private Dish choose(Map<Dish, Integer> scores, int level)
	{
		Dish best = null;
		for (Dish d : Dish.values())
		{
			if (d.level <= level && (best == null || scores.get(d) >= scores.get(best)))
			{
				best = d;
			}
		}
		// With spare bowls from the last batch, small drifts in the bars must not flip the suggestion
		boolean hasBowls = has(ItemID.BOWL_EMPTY) || has(ItemID.BOWL_WATER);
		if (best != null && dish != null && dish.level <= level && hasBowls
			&& scores.get(best) - scores.get(dish) < SWITCH_MARGIN)
		{
			return dish;
		}
		return best;
	}

	private boolean hasNewBowls()
	{
		return count(ItemID.BOWL_EMPTY) > leftoverEmpty || count(ItemID.BOWL_WATER) > leftoverWater;
	}

	private boolean hasPieces(Dish d)
	{
		return d.pieces.stream().anyMatch(this::hasNew);
	}

	private boolean isStarted(Dish d)
	{
		return hasPieces(d) || d.ingredients.stream().anyMatch(this::hasNew);
	}

	private int count(int id)
	{
		return items.getOrDefault(id, 0);
	}

	private boolean has(int id)
	{
		return count(id) > 0;
	}

	private boolean hasNew(int id)
	{
		return count(id) > leftovers.getOrDefault(id, 0);
	}

	/** Servery items left in the inventory that the current dish has no use for. */
	int unusableLeftovers()
	{
		if (dish == null)
		{
			return 0;
		}
		return leftovers.entrySet().stream()
			.filter(e -> !dish.uses(e.getKey()))
			.filter(e -> Arrays.stream(Dish.values())
				.anyMatch(d -> d.pieces.contains(e.getKey()) || d.ingredients.contains(e.getKey())))
			.mapToInt(Map.Entry::getValue)
			.sum();
	}

	/** How many of the dish fit: each needs two slots (bowl and flour, shell and meat, ...). */
	int batchSize()
	{
		int blocked = items.entrySet().stream()
			.mapToInt(e -> dish == null || !dish.uses(e.getKey()) || e.getKey() == ItemID.KNIFE
				? e.getValue()
				: leftovers.getOrDefault(e.getKey(), 0))
			.sum();
		return Math.max(1, (INVENTORY_SIZE - blocked) / 2);
	}

	/** How many to take from a station for a step, or 0 if the step does not take anything. */
	int takeAmount(MessState step)
	{
		int needed;
		int free = INVENTORY_SIZE - items.values().stream().mapToInt(Integer::intValue).sum();
		switch (step)
		{
			case GET_KNIFE:
				// A second knife fills the odd slot, so that 50 can be taken at every later step
				return hasPieces(dish) ? 1 : 2;
			case GET_BOWLS:
				int cooked = dish == Dish.STEW && hasNew(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT)
					? count(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT) : 0;
				needed = (cooked > 0 ? cooked : batchSize())
					- count(ItemID.BOWL_EMPTY) - count(ItemID.BOWL_WATER);
				break;
			case GET_FLOUR:
				needed = count(ItemID.BOWL_WATER) - count(ItemID.HOSIDIUS_SERVERY_POT_FLOUR);
				break;
			case GET_MEAT:
				// Always the exact number: 50 is only for the amount typed into a cupboard
				needed = (dish == Dish.MEAT_PIE
					? count(ItemID.HOSIDIUS_SERVERY_PIE_SHELL)
					: count(ItemID.BOWL_EMPTY) + count(ItemID.BOWL_WATER) + count(ItemID.HOSIDIUS_SERVERY_POTATOWATER))
					- count(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT);
				return Math.max(1, Math.min(free, needed));
			case GET_DISHES:
				needed = count(ItemID.HOSIDIUS_SERVERY_PASTRY_DOUGH);
				break;
			case GET_POTATO:
				needed = count(ItemID.HOSIDIUS_SERVERY_MEATWATER);
				break;
			case GET_TOMATO:
				needed = count(ItemID.HOSIDIUS_SERVERY_PIZZA_BASE);
				break;
			case GET_CHEESE:
				needed = count(ItemID.HOSIDIUS_SERVERY_INCOMPLETE_PIZZA);
				break;
			case GET_PINEAPPLE:
				needed = count(ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA)
					+ count(ItemID.HOSIDIUS_SERVERY_PLAIN_PIZZA)
					- count(ItemID.HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS);
				break;
			default:
				return 0;
		}
		return free <= needed ? TAKE_ALL : Math.max(1, needed);
	}

	boolean hasItems()
	{
		return !items.isEmpty();
	}

	/** Whether the player has started on a step that repeatedly combines two items. */
	boolean isRepeatBegun(MessState step)
	{
		return hasNew(step.repeatProduct());
	}

	MessState next()
	{
		if (dish == null)
		{
			return MessState.IDLE;
		}

		boolean cooking = has(ItemID.HOSIDIUS_SERVERY_RAW_MEAT)
			|| has(ItemID.HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE)
			|| has(ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW)
			|| has(ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA);
		if (!cooking && (has(ItemID.BURNT_MEAT) || has(ItemID.BURNT_PIE)
			|| has(ItemID.BURNT_STEW) || has(ItemID.BURNT_PIZZA)))
		{
			return MessState.DROP_BURNT;
		}
		return nextForDish();
	}

	/**
	 * The next step after the given one that happens in the world. Steps that only involve the
	 * inventory are skipped over. IDLE if there is none.
	 */
	MessState upcoming(MessState step)
	{
		switch (step)
		{
			case DROP_BURNT:
				MessState after = nextForDish();
				return after.objectId == -1 ? upcoming(after) : after;
			case GET_KNIFE:
				return hasPieces(dish) ? MessState.COOK : MessState.GET_BOWLS;
			case GET_BOWLS:
				return dish == Dish.STEW && !hasNew(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT)
					? MessState.GET_MEAT : MessState.FILL_BOWLS;
			case FILL_BOWLS:
				if (dish == Dish.STEW)
				{
					return MessState.GET_POTATO;
				}
				return has(ItemID.HOSIDIUS_SERVERY_POT_FLOUR) ? MessState.RETURN_BOWLS : MessState.GET_FLOUR;
			case GET_FLOUR:
			case MIX_DOUGH:
			case MIX_BASE:
				return MessState.RETURN_BOWLS;
			case RETURN_BOWLS:
				if (dish == Dish.PINEAPPLE_PIZZA)
				{
					return MessState.GET_TOMATO;
				}
				return hasNew(ItemID.HOSIDIUS_SERVERY_PASTRY_DOUGH) ? MessState.GET_DISHES : MessState.GET_MEAT;
			case GET_DISHES:
			case MAKE_SHELL:
				return MessState.GET_MEAT;
			case GET_MEAT:
				return MessState.COOK_MEAT;
			case COOK_MEAT:
				if (dish != Dish.STEW || has(ItemID.HOSIDIUS_SERVERY_POTATOWATER))
				{
					return MessState.COOK;
				}
				if (has(ItemID.BOWL_EMPTY))
				{
					return MessState.FILL_BOWLS;
				}
				return has(ItemID.BOWL_WATER) ? MessState.GET_POTATO : MessState.GET_BOWLS;
			case ADD_MEAT:
				return MessState.GET_POTATO;
			case GET_TOMATO:
			case ADD_TOMATO:
				return MessState.GET_CHEESE;
			case GET_CHEESE:
			case ADD_CHEESE:
				return MessState.GET_PINEAPPLE;
			case GET_PINEAPPLE:
			case CUT_PINEAPPLE:
			case GET_POTATO:
			case ADD_POTATO:
			case ADD_MEAT_TO_POTATO:
			case FILL_PIE:
				return MessState.COOK;
			case COOK:
			case COMBINE_PIZZA:
				return MessState.SERVE;
			case SERVE:
				// Every dish starts at the utensil cupboard, whichever one is picked next
				return MessState.GET_BOWLS;
			default:
				return MessState.IDLE;
		}
	}

	private MessState nextForDish()
	{
		switch (dish)
		{
			case MEAT_PIE:
				return nextPie();
			case STEW:
				return nextStew();
			default:
				return nextPizza();
		}
	}

	private MessState nextPie()
	{
		if (has(ItemID.BOWL_WATER) && has(ItemID.HOSIDIUS_SERVERY_POT_FLOUR))
		{
			return MessState.MIX_DOUGH;
		}
		if (has(ItemID.HOSIDIUS_SERVERY_RAW_MEAT))
		{
			return MessState.COOK_MEAT;
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_PASTRY_DOUGH))
		{
			if (has(ItemID.HOSIDIUS_SERVERY_PIEDISH))
			{
				return MessState.MAKE_SHELL;
			}
			return has(ItemID.BOWL_EMPTY) ? MessState.RETURN_BOWLS : MessState.GET_DISHES;
		}
		// A spare piece of meat from the last batch waits until there is fresh meat too
		if (has(ItemID.HOSIDIUS_SERVERY_PIE_SHELL) && hasNew(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT))
		{
			return MessState.FILL_PIE;
		}
		if (has(ItemID.HOSIDIUS_SERVERY_UNCOOKED_MEAT_PIE))
		{
			return MessState.COOK;
		}
		if (has(ItemID.HOSIDIUS_SERVERY_MEAT_PIE))
		{
			return MessState.SERVE;
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_PIE_SHELL))
		{
			return has(ItemID.BOWL_EMPTY) ? MessState.RETURN_BOWLS : MessState.GET_MEAT;
		}
		return prepareBowls(MessState.GET_FLOUR);
	}

	private MessState nextStew()
	{
		if (has(ItemID.HOSIDIUS_SERVERY_RAW_MEAT))
		{
			return MessState.COOK_MEAT;
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT))
		{
			if (has(ItemID.HOSIDIUS_SERVERY_POTATOWATER))
			{
				return MessState.ADD_MEAT_TO_POTATO;
			}
			// Only as many as there is meat for, as spare water would get in the way of the next batch
			if (has(ItemID.BOWL_EMPTY)
				&& count(ItemID.BOWL_WATER) < count(ItemID.HOSIDIUS_SERVERY_COOKED_MEAT)
				&& !hasNew(ItemID.HOSIDIUS_SERVERY_MEATWATER))
			{
				return MessState.FILL_BOWLS;
			}
			if (has(ItemID.BOWL_WATER))
			{
				return MessState.ADD_MEAT;
			}
			if (!hasNew(ItemID.HOSIDIUS_SERVERY_MEATWATER)
				&& !has(ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW)
				&& !has(ItemID.HOSIDIUS_SERVERY_STEW))
			{
				return MessState.GET_BOWLS;
			}
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_MEATWATER))
		{
			return has(ItemID.HOSIDIUS_SERVERY_POTATO) ? MessState.ADD_POTATO : MessState.GET_POTATO;
		}
		if (has(ItemID.HOSIDIUS_SERVERY_UNCOOKED_STEW))
		{
			return MessState.COOK;
		}
		if (has(ItemID.HOSIDIUS_SERVERY_STEW))
		{
			return MessState.SERVE;
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_POTATOWATER))
		{
			return MessState.GET_MEAT;
		}
		// The bowls stay empty until the meat is cooked: using the oven with both raw meat and bowls of
		// water asks which of the two to heat
		return needsBowls() ? MessState.GET_BOWLS : MessState.GET_MEAT;
	}

	private MessState nextPizza()
	{
		if (has(ItemID.BOWL_WATER) && has(ItemID.HOSIDIUS_SERVERY_POT_FLOUR))
		{
			return MessState.MIX_BASE;
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_PIZZA_BASE))
		{
			if (has(ItemID.HOSIDIUS_SERVERY_TOMATO))
			{
				return MessState.ADD_TOMATO;
			}
			return has(ItemID.BOWL_EMPTY) ? MessState.RETURN_BOWLS : MessState.GET_TOMATO;
		}
		if (hasNew(ItemID.HOSIDIUS_SERVERY_INCOMPLETE_PIZZA))
		{
			return has(ItemID.HOSIDIUS_SERVERY_CHEESE) ? MessState.ADD_CHEESE : MessState.GET_CHEESE;
		}

		int uncooked = count(ItemID.HOSIDIUS_SERVERY_UNCOOKED_PIZZA);
		int plain = count(ItemID.HOSIDIUS_SERVERY_PLAIN_PIZZA);
		if (uncooked + plain > 0)
		{
			if (has(ItemID.HOSIDIUS_SERVERY_PINEAPPLE))
			{
				return has(ItemID.KNIFE) ? MessState.CUT_PINEAPPLE : MessState.GET_KNIFE;
			}
			if (count(ItemID.HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS) < uncooked + plain)
			{
				return MessState.GET_PINEAPPLE;
			}
			return uncooked > 0 ? MessState.COOK : MessState.COMBINE_PIZZA;
		}
		if (has(ItemID.HOSIDIUS_SERVERY_PINEAPPLE_PIZZA))
		{
			return MessState.SERVE;
		}
		return has(ItemID.KNIFE) ? prepareBowls(MessState.GET_FLOUR) : MessState.GET_KNIFE;
	}

	private boolean needsBowls()
	{
		// One short is close enough; not worth a trip to the cupboard
		int bowls = count(ItemID.BOWL_EMPTY) + count(ItemID.BOWL_WATER);
		return bowls == 0 || bowls < batchSize() - 1;
	}

	private MessState prepareBowls(MessState afterwards)
	{
		if (needsBowls())
		{
			return MessState.GET_BOWLS;
		}
		return has(ItemID.BOWL_EMPTY) ? MessState.FILL_BOWLS : afterwards;
	}
}
