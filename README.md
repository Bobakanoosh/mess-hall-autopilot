# Mess Hall Autopilot

![Mess Hall Autopilot logo](docs/logo.png)

A RuneLite plugin that guides you through the Hosidius Mess Hall. It picks the dish worth the most experience at the current appreciation and highlights the next object or item to interact with.

Based on [Zeah Mess](https://github.com/FaIch/zeah_mess_plugin) by Falch, which guides pineapple pizzas. This is a separate plugin.

By default, the current step is cyan and the next place to go is light yellow, skipping steps that only involve the inventory. Turn it off with the **Show next step** setting. All colors can be changed in the settings.

## Choosing a dish

- Estimated experience per inventory decides between meat pie (20 Cooking), stew (25) and pineapple pizza (65). Dishes above your level are skipped, and ties go to the dish with more experience.
- When you walk in, the first batch is the highest dish your Cooking level allows: pizza from 65, stew from 25, pie from 20.
- The choice is re-evaluated after serving, allowing for the drop in appreciation as the soldiers eat. Once you take bowls or ingredients, it stays put until that batch is served.
- If you start making something else, the plugin follows you.
- The game's XP formula is not published. Estimates start from the wiki's averages and are corrected from your own serves, which are remembered. Time per batch is not considered.
- The **Dish** setting can follow the highest appreciation instead, or lock the plugin to one dish.

## Steps

| Dish | Order |
|---|---|
| Meat pie | Bowls, water, flour, pastry dough, return bowls, pie dishes, raw meat, cook, fill, cook, serve |
| Stew | Bowls, raw meat, cook, water, add meat, add potato, cook, serve |
| Pineapple pizza | Knife, bowls, water, flour, pizza base, return bowls, tomato, cheese, pineapple, cut, cook, add pineapple, serve |

## Setup

Bring an empty inventory. The plugin only shows guidance; it never performs actions for you. Everything needed is in the mess hall; carrying other items just makes batches smaller.
