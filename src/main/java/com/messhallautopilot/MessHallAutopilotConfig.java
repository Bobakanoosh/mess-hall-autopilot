package com.messhallautopilot;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("mess-hall-autopilot")
public interface MessHallAutopilotConfig extends Config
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

	@ConfigItem(
		keyName = "showNextStep",
		name = "Show next step",
		description = "Show the next place to go in the next step color, both in the world and in the info panel",
		position = 2
	)
	default boolean showNextStep()
	{
		return true;
	}

	@ConfigSection(
		name = "Colors",
		description = "Colors of highlights and text",
		position = 3
	)
	String COLORS = "colors";

	@ConfigItem(
		keyName = "currentStepColor",
		name = "Current step",
		description = "Objects and items to use now",
		position = 0,
		section = COLORS
	)
	default Color currentStepColor()
	{
		return Color.CYAN;
	}

	@ConfigItem(
		keyName = "nextStepColor",
		name = "Next step",
		description = "The next place to go",
		position = 1,
		section = COLORS
	)
	default Color nextStepColor()
	{
		return new Color(255, 255, 150);
	}

	@ConfigItem(
		keyName = "dragItemColor",
		name = "Item to drag",
		description = "The item to drag before repeated clicks",
		position = 2,
		section = COLORS
	)
	default Color dragItemColor()
	{
		return Color.GREEN;
	}

	@ConfigItem(
		keyName = "dragTargetColor",
		name = "Slot to drag to",
		description = "The slot to drag that item to",
		position = 3,
		section = COLORS
	)
	default Color dragTargetColor()
	{
		return Color.MAGENTA;
	}

	@ConfigItem(
		keyName = "knifeColor",
		name = "Knife",
		description = "The knife, when cutting pineapples",
		position = 4,
		section = COLORS
	)
	default Color knifeColor()
	{
		return Color.MAGENTA;
	}

	@ConfigItem(
		keyName = "chunksColor",
		name = "Pineapple chunks",
		description = "Pineapple chunks, when adding them to pizzas",
		position = 5,
		section = COLORS
	)
	default Color chunksColor()
	{
		return Color.GREEN;
	}

	@ConfigItem(
		keyName = "hintColor",
		name = "Hint text",
		description = "Text drawn over objects and items",
		position = 6,
		section = COLORS
	)
	default Color hintColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(
		keyName = "panelColor",
		name = "Panel dish",
		description = "The dish to make in the info panel",
		position = 7,
		section = COLORS
	)
	default Color panelColor()
	{
		return Color.GREEN;
	}
}
