package com.messhallautopilot;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

class MessHallAutopilotPanel extends OverlayPanel
{
	private final MessHallAutopilotPlugin plugin;
	private final MessHallAutopilotConfig config;

	@Inject
	MessHallAutopilotPanel(MessHallAutopilotPlugin plugin, MessHallAutopilotConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showPanel() || !plugin.isInMess())
		{
			return null;
		}

		Dish current = plugin.getDish();
		panelComponent.getChildren().add(TitleComponent.builder()
			.text(current == null ? "Mess Hall" : "Make: " + current)
			.color(config.panelColor())
			.build());
		if (current != null)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left(plugin.getState().text + (plugin.getTakeAmount() > 0 ? " (" + plugin.getTakeAmount() + ")" : ""))
				.build());
		}

		if (config.showNextStep() && plugin.getUpcoming() != MessState.IDLE)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Next: " + plugin.getUpcoming().text)
				.leftColor(config.nextStepColor())
				.build());
		}

		Map<Dish, Integer> appreciation = plugin.getAppreciation();
		if (appreciation != null)
		{
			for (Map.Entry<Dish, Integer> e : appreciation.entrySet())
			{
				Color color = e.getKey() == current ? config.panelColor() : Color.WHITE;
				panelComponent.getChildren().add(LineComponent.builder()
					.left(e.getKey().toString())
					.leftColor(color)
					.right(e.getValue() / 10 + "." + e.getValue() % 10 + "%  ~"
						+ plugin.estimateXp(e.getKey(), e.getValue()) + " xp")
					.rightColor(color)
					.build());
			}
		}

		if (plugin.getUnusableLeftovers() > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Drop leftovers")
				.leftColor(Color.ORANGE)
				.right(Integer.toString(plugin.getUnusableLeftovers()))
				.build());
		}
		return super.render(graphics);
	}
}
