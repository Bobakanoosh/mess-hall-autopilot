package com.messhallautopilot;

import static com.messhallautopilot.PluginHarness.KITCHEN;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.widgets.Widget;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

/** Renders the real overlays to an image and looks at what was drawn. */
public class DrawingTest
{
	private static final Color CYAN = Color.CYAN;
	private static final Color YELLOW = new Color(255, 255, 150);

	private final PluginHarness h = new PluginHarness();
	private BufferedImage image;
	private List<String> texts;
	private List<Color> colors;

	@Before
	public void enter()
	{
		h.at(KITCHEN);
		h.bars(333, 333, 334);
		h.inv();
		h.tick();
	}

	/** Draws for real, while letting the test look at the calls that were made. */
	private static Graphics2D recording(BufferedImage target)
	{
		return mock(Graphics2D.class, delegatesTo(target.createGraphics()));
	}

	private void render()
	{
		image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = recording(image);
		h.overlay.render(graphics);
		texts = mockingDetails(graphics).getInvocations().stream()
			.filter(i -> i.getMethod().getName().equals("drawString"))
			.map(i -> i.getArgument(0).toString())
			.collect(Collectors.toList());
		colors = mockingDetails(graphics).getInvocations().stream()
			.filter(i -> i.getMethod().getName().equals("setColor"))
			.map(i -> (Color) i.getArgument(0))
			.collect(Collectors.toList());
	}

	private boolean drawn(Rectangle r, Color color)
	{
		for (int x = r.x; x <= r.x + r.width; x++)
		{
			for (int y = r.y; y <= r.y + r.height; y++)
			{
				if (image.getRGB(x, y) == color.getRGB())
				{
					return true;
				}
			}
		}
		return false;
	}

	private boolean blank()
	{
		return Arrays.stream(image.getRGB(0, 0, 800, 600, null, 0, 800)).allMatch(p -> p == 0);
	}

	/** Where inventory slot i is drawn. */
	private static Rectangle slot(int i)
	{
		return new Rectangle(500 + (i % 4) * 42, 250 + (i / 4) * 36, 36, 32);
	}

	private static Widget widget(int item, Rectangle bounds)
	{
		Widget w = mock(Widget.class);
		when(w.getItemId()).thenReturn(item);
		when(w.getBounds()).thenReturn(bounds);
		return w;
	}

	/** Puts the items in the inventory, in order, and updates the plugin. */
	private void show(int... pairs)
	{
		List<Integer> ids = new ArrayList<>();
		for (int i = 0; i < pairs.length; i += 2)
		{
			for (int n = 0; n < pairs[i + 1]; n++)
			{
				ids.add(pairs[i]);
			}
		}
		Widget[] slots = new Widget[28];
		for (int i = 0; i < 28; i++)
		{
			slots[i] = widget(i < ids.size() ? ids.get(i) : -1, slot(i));
		}
		Widget inventory = mock(Widget.class);
		when(inventory.getDynamicChildren()).thenReturn(slots);
		when(h.client.getWidget(InterfaceID.Inventory.ITEMS)).thenReturn(inventory);
		h.inv(pairs);
		h.tick();
	}

	private Widget cupboard(Widget... children)
	{
		Widget w = mock(Widget.class);
		when(w.getDynamicChildren()).thenReturn(children);
		when(h.client.getWidget(InterfaceID.HosidiusServery.ITEMS)).thenReturn(w);
		return w;
	}

	private GameObject addObject(int id, Rectangle hull)
	{
		GameObject obj = PluginHarness.object(id, new WorldPoint(1644, 3626, 0));
		when(obj.getConvexHull()).thenReturn(hull);
		h.spawn(obj);
		return obj;
	}

	private static final Rectangle UTENSILS = new Rectangle(100, 100, 60, 60);
	private static final Rectangle MEAT = new Rectangle(300, 100, 60, 60);

	@Test
	public void drawsNothingOutside()
	{
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, UTENSILS);
		h.at(PluginHarness.OUTSIDE);
		h.tick();
		render();
		assertTrue(blank());
	}

	@Test
	public void currentObjectIsCyanAndNextIsYellow()
	{
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, UTENSILS);
		addObject(ObjectID.HOSIDIUS_SERVERY_MEAT, MEAT);
		render();
		assertTrue(drawn(UTENSILS, CYAN));
		assertFalse(drawn(UTENSILS, YELLOW));
		assertTrue(drawn(MEAT, YELLOW));
		assertFalse(drawn(MEAT, CYAN));
	}

	@Test
	public void nextStepCanBeHidden()
	{
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, UTENSILS);
		addObject(ObjectID.HOSIDIUS_SERVERY_MEAT, MEAT);
		h.settings.next = false;
		render();
		assertTrue(drawn(UTENSILS, CYAN));
		assertFalse(drawn(MEAT, YELLOW));
	}

	@Test
	public void sameObjectIsNotDrawnTwice()
	{
		h.settings.mode = DishMode.MEAT_PIE;
		addObject(ObjectID.IZNOT_CLAY_RANGE, UTENSILS);
		// Raw meat, then the pies themselves, both go in the oven
		show(HOSIDIUS_SERVERY_PIE_SHELL, 14, HOSIDIUS_SERVERY_RAW_MEAT, 14);
		assertEquals(MessState.COOK_MEAT, h.plugin.getState());
		assertEquals(MessState.COOK, h.plugin.getUpcoming());
		render();
		assertTrue(drawn(UTENSILS, CYAN));
		assertFalse(drawn(UTENSILS, YELLOW));
		// Not even underneath the cyan
		assertFalse(colors.contains(YELLOW));
	}

	@Test
	public void drawsEveryKindOfObject()
	{
		WallObject wall = mock(WallObject.class);
		DecorativeObject decorative = mock(DecorativeObject.class);
		GroundObject ground = mock(GroundObject.class);
		TileObject unknown = mock(TileObject.class);
		when(wall.getConvexHull()).thenReturn(new Rectangle(10, 10, 20, 20));
		when(decorative.getConvexHull()).thenReturn(new Rectangle(50, 10, 20, 20));
		when(ground.getConvexHull()).thenReturn(new Rectangle(90, 10, 20, 20));
		MessHallAutopilotPlugin plugin = mock(MessHallAutopilotPlugin.class);
		when(plugin.isInMess()).thenReturn(true);
		when(plugin.getState()).thenReturn(MessState.SERVE);
		when(plugin.getUpcoming()).thenReturn(MessState.IDLE);
		when(plugin.getObjects(anyInt())).thenReturn(java.util.Set.of());
		when(plugin.getObjects(MessState.SERVE.objectId)).thenReturn(java.util.Set.of(wall, decorative, ground, unknown));
		image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
		new MessHallAutopilotOverlay(plugin, h.client, h.settings).render(image.createGraphics());
		assertTrue(drawn(new Rectangle(10, 10, 20, 20), CYAN));
		assertTrue(drawn(new Rectangle(50, 10, 20, 20), CYAN));
		assertTrue(drawn(new Rectangle(90, 10, 20, 20), CYAN));
	}

	@Test
	public void objectsOffScreenAreSkipped()
	{
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, null);
		render();
		assertTrue(blank());
	}

	@Test
	public void stationShowsAmountAndItem()
	{
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, UTENSILS);
		addObject(ObjectID.HOSIDIUS_SERVERY_MEAT, MEAT);
		render();
		// Text and shadow, over the current station only
		assertEquals(List.of("14 bowls", "14 bowls"), texts);
		show(BOWL_EMPTY, 14);
		render();
		assertEquals(List.of("14 meat", "14 meat"), texts);
	}

	@Test
	public void stationAmountIsNotDrawnOverTheOpenCupboard()
	{
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, UTENSILS);
		Widget cupboard = cupboard(widget(BOWL_EMPTY, new Rectangle(200, 300, 36, 32)));
		render();
		assertEquals(List.of("Take 14", "Take 14"), texts);
		when(cupboard.isHidden()).thenReturn(true);
		render();
		assertEquals(List.of("14 bowls", "14 bowls"), texts);
	}

	@Test
	public void takeLabels()
	{
		String[][] labels = {
			{"GET_KNIFE", "1 knife", "2 knives"},
			{"GET_BOWLS", "1 bowl", "2 bowls"},
			{"GET_FLOUR", "1 flour", "2 flour"},
			{"GET_MEAT", "1 meat", "2 meat"},
			{"GET_DISHES", "1 pie dish", "2 pie dishes"},
			{"GET_POTATO", "1 potato", "2 potatoes"},
			{"GET_TOMATO", "1 tomato", "2 tomatoes"},
			{"GET_CHEESE", "1 cheese", "2 cheese"},
			{"GET_PINEAPPLE", "1 pineapple", "2 pineapples"},
		};
		List<String> covered = new ArrayList<>();
		for (String[] l : labels)
		{
			assertEquals(l[1], MessState.valueOf(l[0]).takeLabel(1));
			assertEquals(l[2], MessState.valueOf(l[0]).takeLabel(2));
			covered.add(l[0]);
		}
		// Every step that takes something has a label, and no other step does
		for (MessState s : MessState.values())
		{
			assertEquals(s.name(), s.name().startsWith("GET_"), covered.contains(s.name()));
			assertEquals(s.name(), covered.contains(s.name()), s.takeLabel(1) != null);
		}
	}

	@Test
	public void cupboardItemShowsAmount()
	{
		Rectangle bowl = new Rectangle(200, 300, 36, 32);
		Rectangle knife = new Rectangle(250, 300, 36, 32);
		cupboard(widget(BOWL_EMPTY, bowl), widget(KNIFE, knife));
		render();
		assertTrue(drawn(bowl, CYAN));
		assertFalse(drawn(knife, CYAN));
		assertTrue(texts.contains("Take 14"));
	}

	@Test
	public void hiddenCupboardPartsAreSkipped()
	{
		Rectangle bowl = new Rectangle(200, 300, 36, 32);
		Widget item = widget(BOWL_EMPTY, bowl);
		Widget cupboard = cupboard(item);
		when(item.isHidden()).thenReturn(true);
		render();
		assertTrue(blank());
		when(item.isHidden()).thenReturn(false);
		when(cupboard.isHidden()).thenReturn(true);
		render();
		assertTrue(blank());
		when(cupboard.isHidden()).thenReturn(false);
		when(cupboard.getDynamicChildren()).thenReturn(null);
		render();
		assertTrue(blank());
	}

	@Test
	public void asksToDragBeforeRepeatedClicks()
	{
		show(BOWL_WATER, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		render();
		assertTrue(drawn(slot(13), Color.GREEN));
		assertTrue(drawn(slot(26), Color.MAGENTA));
		assertFalse(drawn(slot(0), CYAN));
		assertTrue(texts.contains("Drag this to the marked slot"));
	}

	@Test
	public void highlightsOnlyThePairOnceSideBySide()
	{
		show(BOWL_WATER, 13, HOSIDIUS_SERVERY_COOKED_MEAT, 13, BOWL_WATER, 1, HOSIDIUS_SERVERY_COOKED_MEAT, 1);
		render();
		assertTrue(drawn(slot(26), CYAN));
		assertTrue(drawn(slot(27), CYAN));
		assertFalse(drawn(slot(0), CYAN));
		assertFalse(drawn(slot(25), CYAN));
		assertTrue(texts.contains("Repeatedly use meat on bowl"));
	}

	@Test
	public void pizzaToppingsAreDraggedThenRepeated()
	{
		int[][] steps = {
			{HOSIDIUS_SERVERY_PIZZA_BASE, HOSIDIUS_SERVERY_TOMATO},
			{HOSIDIUS_SERVERY_INCOMPLETE_PIZZA, HOSIDIUS_SERVERY_CHEESE},
			{HOSIDIUS_SERVERY_PLAIN_PIZZA, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS},
		};
		String[] hints = {"Repeatedly use tomato on base", "Repeatedly use cheese on pizza",
			"Repeatedly use pineapple chunks on pizza"};
		for (int i = 0; i < steps.length; i++)
		{
			int pizza = steps[i][0];
			int topping = steps[i][1];
			show(KNIFE, 2, pizza, 13, topping, 13);
			render();
			assertTrue(drawn(slot(14), Color.GREEN));
			assertTrue(drawn(slot(26), Color.MAGENTA));
			assertTrue(texts.contains("Drag this to the marked slot"));
			show(KNIFE, 2, pizza, 12, topping, 12, pizza, 1, topping, 1);
			render();
			assertTrue(drawn(slot(26), CYAN));
			assertTrue(drawn(slot(27), CYAN));
			assertFalse(drawn(slot(14), CYAN));
			assertTrue(texts.contains(hints[i]));
		}
	}

	@Test
	public void stopsAskingToDragOnceStarted()
	{
		show(BOWL_WATER, 12, HOSIDIUS_SERVERY_COOKED_MEAT, 12, HOSIDIUS_SERVERY_MEATWATER, 2);
		render();
		assertTrue(drawn(slot(0), CYAN));
		assertTrue(drawn(slot(12), CYAN));
		assertFalse(texts.contains("Drag this to the marked slot"));
		assertTrue(texts.contains("Repeatedly use meat on bowl"));
	}

	@Test
	public void sinkStepHighlightsBowlsWithoutText()
	{
		addObject(ObjectID.RIMMINGTON_SINK, UTENSILS);
		show(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		render();
		assertTrue(drawn(UTENSILS, CYAN));
		assertTrue(drawn(slot(0), CYAN));
		assertTrue(texts.toString(), texts.isEmpty());
	}

	@Test
	public void returningBowlsIsExplainedOverTheCupboard()
	{
		h.settings.mode = DishMode.MEAT_PIE;
		addObject(ObjectID.HOSIDIUS_SERVERY_CUPBOARD_UTENSILS, UTENSILS);
		show(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_PASTRY_DOUGH, 14);
		render();
		String hint = "Use an empty bowl on this to return them all";
		// Once for the text and once for its shadow, and not again over the inventory
		assertEquals(List.of(hint, hint), texts);
		assertTrue(drawn(slot(0), CYAN));
	}

	@Test
	public void knifeAndChunksHaveTheirOwnColors()
	{
		show(KNIFE, 1, HOSIDIUS_SERVERY_UNCOOKED_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE, 13);
		render();
		assertTrue(drawn(slot(0), Color.MAGENTA));
		assertTrue(drawn(slot(14), CYAN));
		// Already started, so nothing is dragged and all of both are highlighted
		show(KNIFE, 1, HOSIDIUS_SERVERY_PLAIN_PIZZA, 13, HOSIDIUS_SERVERY_PINEAPPLE_CHUNKS, 13,
			HOSIDIUS_SERVERY_PINEAPPLE_PIZZA, 1);
		render();
		assertTrue(drawn(slot(1), CYAN));
		assertTrue(drawn(slot(14), Color.GREEN));
	}

	@Test
	public void missingOrHiddenInventoryIsSkipped()
	{
		show(BOWL_WATER, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		Widget inventory = h.client.getWidget(InterfaceID.Inventory.ITEMS);
		when(inventory.isHidden()).thenReturn(true);
		render();
		assertTrue(blank());
		when(inventory.isHidden()).thenReturn(false);
		when(inventory.getDynamicChildren()).thenReturn(null);
		render();
		assertTrue(blank());
		when(h.client.getWidget(InterfaceID.Inventory.ITEMS)).thenReturn(null);
		render();
		assertTrue(blank());
	}

	@Test
	public void itemsWithoutBoundsAreSkipped()
	{
		cupboard(widget(BOWL_EMPTY, new Rectangle()));
		render();
		assertFalse(drawn(new Rectangle(0, 0, 799, 599), CYAN));
	}

	@Test
	public void textStaysOnScreen()
	{
		for (Rectangle edge : new Rectangle[]{new Rectangle(0, 0, 20, 20), new Rectangle(780, 0, 20, 20)})
		{
			cupboard(widget(BOWL_EMPTY, edge));
			Graphics2D g = recording(new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB));
			h.overlay.render(g);
			org.mockito.ArgumentCaptor<Integer> x = org.mockito.ArgumentCaptor.forClass(Integer.class);
			org.mockito.ArgumentCaptor<Integer> y = org.mockito.ArgumentCaptor.forClass(Integer.class);
			org.mockito.Mockito.verify(g, atLeastOnce()).drawString(anyString(), x.capture(), y.capture());
			int width = g.getFontMetrics().stringWidth("Take 14");
			// The shadow is drawn one pixel further
			assertTrue(x.getAllValues().stream().allMatch(v -> v >= 0 && v + width <= 801));
			assertTrue(y.getAllValues().stream().allMatch(v -> v > 0));
		}
	}

	private List<String> panel()
	{
		h.panel.getPanelComponent().getChildren().clear();
		List<String> lines = new ArrayList<>();
		Graphics2D graphics = recording(new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB));
		h.panel.render(graphics);
		mockingDetails(graphics).getInvocations().stream()
			.filter(i -> i.getMethod().getName().equals("drawString"))
			.map(i -> i.getArgument(0).toString())
			.forEach(lines::add);
		return lines;
	}

	private String panelText()
	{
		return String.join(" ", panel()).replaceAll("\\s+", " ");
	}

	@Test
	public void panelShowsDishStepsAndMeters()
	{
		String text = panelText();
		assertTrue(text, text.contains("Make: Stew"));
		assertTrue(text, text.contains("Take bowls (14)"));
		assertTrue(text, text.contains("Next:"));
		assertTrue(text, text.contains("33.3%"));
		assertTrue(text, text.contains("33.4%"));
	}

	@Test
	public void panelCanBeHidden()
	{
		h.settings.panel = false;
		assertEquals(List.of(), panel());
	}

	@Test
	public void panelIsHiddenOutside()
	{
		h.at(PluginHarness.OUTSIDE);
		h.tick();
		assertEquals(List.of(), panel());
	}

	@Test
	public void panelNextLineCanBeHidden()
	{
		h.settings.next = false;
		assertFalse(panelText().contains("Next:"));
	}

	@Test
	public void panelWithoutMetersOrDish()
	{
		h.bars(null, null, null);
		h.level(1);
		h.plugin.shutDown();
		h.tick();
		String text = panelText();
		assertTrue(text, text.contains("Mess Hall"));
		assertFalse(text, text.contains("%"));
		assertFalse(text, text.contains("Next:"));
	}

	@Test
	public void panelOmitsAmountsForOtherSteps()
	{
		show(BOWL_EMPTY, 14, HOSIDIUS_SERVERY_COOKED_MEAT, 14);
		String text = panelText();
		assertTrue(text, text.contains("Fill the bowls"));
		assertFalse(text, text.contains("(0)"));
	}

	@Test
	public void panelWarnsAboutLeftovers()
	{
		h.settings.mode = DishMode.STEW;
		show(HOSIDIUS_SERVERY_STEW, 12, HOSIDIUS_SERVERY_PIE_SHELL, 2);
		h.xp += 2000;
		show(HOSIDIUS_SERVERY_PIE_SHELL, 2);
		assertTrue(panelText().contains("leftovers"));
	}
}
