package com.messhallautopilot;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.Point;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

class MessHallAutopilotOverlay extends Overlay
{
	private final MessHallAutopilotPlugin plugin;
	private final Client client;
	private final MessHallAutopilotConfig config;

	@Inject
	MessHallAutopilotOverlay(MessHallAutopilotPlugin plugin, Client client, MessHallAutopilotConfig config)
	{
		this.plugin = plugin;
		this.client = client;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!plugin.isInMess())
		{
			return null;
		}

		MessState state = plugin.getState();
		// Skipped when the next step is at the same object, which is already highlighted
		MessState upcoming = plugin.getUpcoming();
		if (config.showNextStep() && upcoming.objectId != state.objectId)
		{
			for (TileObject obj : plugin.getObjects(upcoming.objectId))
			{
				highlightObject(graphics, obj, null, config.nextStepColor());
			}
		}
		for (TileObject obj : plugin.getObjects(state.objectId))
		{
			highlightObject(graphics, obj, objectText(state), config.currentStepColor());
		}
		highlightServeryIngredient(graphics, state.cupboardItem);
		if (!highlightPair(graphics, state))
		{
			// With an object to use, the hint is drawn over that instead
			highlightInventoryItems(graphics, state.objectId == -1 ? state.hint() : null, state.inventoryItems);
		}
		return null;
	}

	/** What to write above the object for a step. */
	private String objectText(MessState state)
	{
		String label = state.takeLabel(plugin.getTakeAmount());
		if (label == null)
		{
			return state.hint();
		}
		// An open cupboard shows the amount itself, and this would be drawn over it
		Widget cupboard = client.getWidget(InterfaceID.HosidiusServery.ITEMS);
		return cupboard == null || cupboard.isHidden() ? label : null;
	}

	private void highlightObject(Graphics2D graphics, TileObject obj, String hint, Color color)
	{
		Shape hull;
		if (obj instanceof WallObject)
		{
			hull = ((WallObject) obj).getConvexHull();
		}
		else if (obj instanceof GameObject)
		{
			hull = ((GameObject) obj).getConvexHull();
		}
		else if (obj instanceof DecorativeObject)
		{
			hull = ((DecorativeObject) obj).getConvexHull();
		}
		else if (obj instanceof GroundObject)
		{
			hull = ((GroundObject) obj).getConvexHull();
		}
		else
		{
			hull = null;
		}
		if (hull != null)
		{
			OverlayUtil.renderPolygon(graphics, hull, color);
			drawHint(graphics, hull.getBounds(), hint);
		}
	}

	private void highlightServeryIngredient(Graphics2D graphics, int targetItemId)
	{
		Widget cupboard = client.getWidget(InterfaceID.HosidiusServery.ITEMS);
		if (targetItemId == -1 || cupboard == null || cupboard.isHidden())
		{
			return;
		}
		Widget[] slots = cupboard.getDynamicChildren();
		if (slots == null)
		{
			return;
		}
		for (Widget slot : slots)
		{
			if (slot.getItemId() == targetItemId && !slot.isHidden())
			{
				drawWidgetHighlight(graphics, slot.getBounds(), config.currentStepColor());
				drawHint(graphics, slot.getBounds(), "Take " + plugin.getTakeAmount());
			}
		}
	}

	/**
	 * For steps that repeatedly use one item on another, asks for the two to be put side by side and
	 * then highlights only those two. Returns false if every item should be highlighted as usual.
	 */
	private boolean highlightPair(Graphics2D graphics, MessState state)
	{
		Widget inv = client.getWidget(InterfaceID.Inventory.ITEMS);
		if (state.repeatProduct() == -1 || inv == null || inv.isHidden())
		{
			return false;
		}
		Widget[] widgets = inv.getDynamicChildren();
		if (widgets == null)
		{
			return false;
		}

		int[] slots = new int[widgets.length];
		for (int i = 0; i < widgets.length; i++)
		{
			slots[i] = widgets[i].getItemId();
		}

		SlotPair pair = SlotPair.find(slots, state.inventoryItems[0], state.inventoryItems[1]);
		// Not worth rearranging once the player has started combining
		if (pair == null || (plugin.isRepeatBegun() && !pair.isAdjacent()))
		{
			return false;
		}

		Rectangle partner = widgets[pair.partner].getBounds();
		if (pair.isAdjacent())
		{
			Rectangle anchor = widgets[pair.anchor].getBounds();
			drawWidgetHighlight(graphics, anchor, config.currentStepColor());
			drawWidgetHighlight(graphics, partner, config.currentStepColor());
			drawHint(graphics, anchor.union(partner), state.hint());
		}
		else
		{
			Rectangle target = widgets[pair.target()].getBounds();
			drawWidgetHighlight(graphics, partner, config.dragItemColor());
			drawWidgetHighlight(graphics, target, config.dragTargetColor());
			graphics.setColor(config.hintColor());
			graphics.drawLine((int) partner.getCenterX(), (int) partner.getCenterY(),
				(int) target.getCenterX(), (int) target.getCenterY());
			drawHint(graphics, partner, "Drag this to the marked slot");
		}
		return true;
	}

	private void highlightInventoryItems(Graphics2D graphics, String hint, int... targetItemIds)
	{
		Widget inv = client.getWidget(InterfaceID.Inventory.ITEMS);
		if (inv == null || inv.isHidden())
		{
			return;
		}
		Widget[] slots = inv.getDynamicChildren();
		if (slots == null)
		{
			return;
		}
		Rectangle highlighted = null;
		for (Widget slot : slots)
		{
			for (int targetId : targetItemIds)
			{
				if (slot.getItemId() == targetId)
				{
					Color color = itemColor(targetId);
					drawWidgetHighlight(graphics, slot.getBounds(), color);
					highlighted = highlighted == null ? slot.getBounds() : highlighted.union(slot.getBounds());
					break;
				}
			}
		}
		if (highlighted != null)
		{
			drawHint(graphics, highlighted, hint);
		}
	}

	/** Draws text centered above an area, kept inside the game canvas. */
	private void drawHint(Graphics2D graphics, Rectangle area, String hint)
	{
		if (hint == null)
		{
			return;
		}
		FontMetrics metrics = graphics.getFontMetrics();
		int width = metrics.stringWidth(hint);
		int x = Math.max(0, Math.min((int) area.getCenterX() - width / 2, client.getCanvasWidth() - width));
		int y = Math.max(metrics.getAscent(), area.y - 4);
		OverlayUtil.renderTextLocation(graphics, new Point(x, y), hint, config.hintColor());
	}

	private Color itemColor(int itemId)
	{
		switch (itemId)
		{
			case ItemID.KNIFE:
				return config.knifeColor();
			case ItemID.HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS:
				return config.chunksColor();
			default:
				return config.currentStepColor();
		}
	}

	private void drawWidgetHighlight(Graphics2D graphics, Rectangle bounds, Color color)
	{
		if (bounds == null || bounds.isEmpty())
		{
			return;
		}
		graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 50));
		graphics.fill(bounds);
		graphics.setColor(color);
		graphics.draw(bounds);
	}
}
