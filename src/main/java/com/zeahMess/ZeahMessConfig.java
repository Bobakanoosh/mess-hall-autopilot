package com.zeahMess;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("zeah-mess-hall")
public interface ZeahMessConfig extends Config
{
	@ConfigItem(
		keyName = "dishMode",
		name = "Dish",
		description = "Make the dish with the best XP or the highest appreciation, or always make one dish",
		position = 0
	)
	default DishMode dishMode()
	{
		return DishMode.BEST_XP;
	}

	@ConfigItem(
		keyName = "showPanel",
		name = "Show info panel",
		description = "Show which dish to make and the next step",
		position = 1
	)
	default boolean showPanel()
	{
		return true;
	}
}
