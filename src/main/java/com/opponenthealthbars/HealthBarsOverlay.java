package com.opponenthealthbars;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The frame holding the health bars: a movable, resizable overlay with the bars in order.
 * <p>
 * The frame's size is saved by RuneLite like any overlay's. The width and bar height settings mirror it: dragging
 * the frame updates them, and changing them resizes the frame.
 */
class HealthBarsOverlay extends Overlay
{
	// Key for the frame's saved position and size; never change it without migrating
	static final String OVERLAY_NAME = "opponenthealthbars.group.default";
	static final String DRAG_HINT = "Hold Alt to move or resize";
	static final String PANEL_HINT = "Change the look in the side panel (health bar icon)";

	private static final Color OUTLINE = new Color(255, 255, 255, 120);
	private static final Color WARNING = new Color(255, 120, 90);
	private static final Stroke DASHED = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{4, 3}, 0);

	private final OpponentHealthBarsPlugin plugin;
	private final OpponentHealthBarsConfig config;
	private final ConfigManager configManager;
	private final OverlayManager overlayManager;
	private final BarRenderer renderer;

	private final Rectangle barBounds = new Rectangle();

	// Position last seen, to notice the user moving the frame
	private Point lastLocation;
	private boolean locationKnown;

	// Frame size last applied by or read from the settings, used to tell a drag apart from a settings change
	private Dimension syncedSize;

	HealthBarsOverlay(OpponentHealthBarsPlugin plugin, OpponentHealthBarsConfig config, ConfigManager configManager,
		OverlayManager overlayManager, BarRenderer renderer)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		this.configManager = configManager;
		this.overlayManager = overlayManager;
		this.renderer = renderer;

		setPosition(OverlayPosition.TOP_CENTER);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_HIGH);
		setMovable(true);
		setResizable(true);
		setResettable(true);
		setMinimumSize(FrameLayout.MIN_BAR_HEIGHT);
	}

	@Override
	public String getName()
	{
		return OVERLAY_NAME;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		boolean preview = config.preview();
		List<BarData> bars = preview ? previewBars() : plugin.getBars();
		if (bars.isEmpty())
		{
			return null;
		}

		BarAppearance appearance = plugin.getAppearance();
		int spacing = config.barSpacing();
		FrameLayout.SlotSpec spec = slotSpec(graphics, appearance);
		List<FrameLayout.SlotSpec> reserved = Collections.nCopies(config.multiCombat() ? config.maxBars() : 1, spec);

		boolean vertical = config.layout() == BarLayout.VERTICAL;
		Dimension frame = syncFrameSize(reserved, spacing, vertical);
		noticeMove();
		if (config.growToFit())
		{
			frame = grown(graphics, bars, appearance, spec, reserved, frame, spacing, vertical);
		}
		if (vertical)
		{
			// A vertical frame is the horizontal layout turned a quarter left: bars fill from the bottom, the first bar
			// is on the left, text reads upwards along each bar, and "above" text sits on its left
			Graphics2D turned = (Graphics2D) graphics.create();
			try
			{
				turned.translate(0, frame.height);
				turned.rotate(-Math.PI / 2);
				renderHorizontal(turned, bars, appearance, spec, reserved, swap(frame), spacing);
			}
			finally
			{
				turned.dispose();
			}
		}
		else
		{
			renderHorizontal(graphics, bars, appearance, spec, reserved, frame, spacing);
		}
		if (preview)
		{
			paintPreviewFrame(graphics, frame);
		}
		return frame;
	}

	private List<BarData> previewBars()
	{
		int count = config.multiCombat() ? config.maxBars() : 1;
		List<BarData> bars = new ArrayList<>(count);
		for (int i = 0; i < count; i++)
		{
			bars.add(PreviewBars.sample(i, config));
		}
		return bars;
	}

	/**
	 * @return the slot every bar takes: full width, with room for its text rows above and below
	 */
	private static FrameLayout.SlotSpec slotSpec(Graphics2D graphics, BarAppearance appearance)
	{
		return new FrameLayout.SlotSpec(100, 1,
			BarTextPainter.rowHeight(graphics, appearance, TextPosition.Row.ABOVE),
			BarTextPainter.rowHeight(graphics, appearance, TextPosition.Row.BELOW));
	}

	private void renderHorizontal(Graphics2D graphics, List<BarData> bars, BarAppearance appearance,
		FrameLayout.SlotSpec spec, List<FrameLayout.SlotSpec> reserved, Dimension frame, int spacing)
	{
		int unit = FrameLayout.unitHeight(frame.height, spacing, reserved);
		int barHeight = FrameLayout.barHeight(unit, spec.getWeight());
		int slotHeight = FrameLayout.slotHeight(spec, unit);
		boolean up = config.growDirection() == GrowDirection.UP;

		int cursor = 0;
		for (BarData bar : bars)
		{
			int slotTop = up ? frame.height - cursor - slotHeight : cursor;
			barBounds.setBounds(0, slotTop + spec.getTextAbove(), frame.width, barHeight);
			Composite before = graphics.getComposite();
			if (bar.getDiedAt() > 0 && config.barDeath() == DeathMode.FADE)
			{
				float alpha = 1 - (System.currentTimeMillis() - bar.getDiedAt()) / (float) Math.max(1, config.barFadeMs());
				graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, Math.min(1, alpha))));
			}
			try
			{
				renderer.render(graphics, barBounds, bar, appearance, plugin.getBreakpoints(bar));
				BarTextPainter.paint(graphics, barBounds, bar, appearance, config.shrinkText());
			}
			finally
			{
				graphics.setComposite(before);
			}

			cursor += slotHeight + spacing;
		}
	}

	/**
	 * @return the frame, wider and taller if any bar's text wouldn't fit at the set size. Only for drawing: the saved size,
	 * and so dragging, stay as set, and the frame goes back once the text fits.
	 */
	private static Dimension grown(Graphics2D graphics, List<BarData> bars, BarAppearance appearance,
		FrameLayout.SlotSpec spec, List<FrameLayout.SlotSpec> reserved, Dimension frame, int spacing, boolean vertical)
	{
		Dimension horizontal = vertical ? swap(frame) : frame;
		int unit = FrameLayout.unitHeight(horizontal.height, spacing, reserved);
		int width = horizontal.width;
		int neededUnit = unit;
		for (BarData bar : bars)
		{
			Dimension fit = BarTextPainter.fitSize(graphics, bar, appearance, true);
			width = Math.max(width, fit.width);
			neededUnit = Math.max(neededUnit, (int) Math.ceil(fit.height / Math.max(0.01, spec.getWeight())));
		}
		if (width == horizontal.width && neededUnit == unit)
		{
			return frame;
		}
		Dimension bigger = FrameLayout.frameSize(width, neededUnit, spacing, reserved);
		bigger.height = Math.max(bigger.height, horizontal.height);
		return vertical ? swap(bigger) : bigger;
	}

	/**
	 * Keeps the frame size and the size settings in step, and returns the frame size to draw at.
	 */
	private Dimension syncFrameSize(List<FrameLayout.SlotSpec> reserved, int spacing, boolean vertical)
	{
		// Sizes are worked out as a horizontal frame; a vertical frame is the same turned on its side
		Dimension horizontal = FrameLayout.frameSize(config.barWidth(), config.barHeight(), spacing, reserved);
		Dimension expected = vertical ? swap(horizontal) : horizontal;
		Dimension current = getPreferredSize();

		if (current == null || syncedSize == null)
		{
			// First frame, or the overlay was reset: the settings decide
			apply(expected);
		}
		else if (!current.equals(syncedSize))
		{
			// The user dragged the frame: work out the new size and save it
			plugin.markDragHintSeen();
			Dimension dragged = vertical ? swap(current) : current;
			int width = FrameLayout.frameWidth(dragged.width);
			int unit = FrameLayout.unitHeight(dragged.height, spacing, reserved);
			syncedSize = new Dimension(current);
			saveSize(width, unit);
		}
		else if (!current.equals(expected))
		{
			// The settings changed (typed size, spacing, text rows, or rounding after a drag)
			apply(expected);
		}

		return getPreferredSize();
	}

	private void saveSize(int width, int unitHeight)
	{
		if (width != config.barWidth())
		{
			configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, OpponentHealthBarsConfig.BAR_WIDTH_KEY, width);
		}
		if (unitHeight != config.barHeight())
		{
			configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, OpponentHealthBarsConfig.BAR_HEIGHT_KEY, unitHeight);
		}
	}

	/**
	 * Moving the frame also means the user has found Alt-drag.
	 */
	private void noticeMove()
	{
		Point location = getPreferredLocation();
		if (locationKnown && !Objects.equals(location, lastLocation))
		{
			plugin.markDragHintSeen();
		}
		lastLocation = location == null ? null : new Point(location);
		locationKnown = true;
	}

	/**
	 * In Preview: a dashed outline, plus a hint on how to move the frame until the user has.
	 */
	private void paintPreviewFrame(Graphics2D graphics, Dimension frame)
	{
		Stroke oldStroke = graphics.getStroke();
		graphics.setFont(FontManager.getRunescapeSmallFont());
		FontMetrics metrics = graphics.getFontMetrics();

		graphics.setStroke(DASHED);
		graphics.setColor(OUTLINE);
		graphics.drawRect(-2, -2, frame.width + 3, frame.height + 3);
		graphics.setStroke(oldStroke);

		int y = frame.height + 3 + metrics.getAscent();
		if (!plugin.isDragHintSeen())
		{
			drawShadowed(graphics, DRAG_HINT, 0, y, new Color(255, 220, 120));
			y += metrics.getHeight();
		}
		if (!plugin.isStylePanelOpen())
		{
			drawShadowed(graphics, PANEL_HINT, 0, y, new Color(150, 200, 255));
			y += metrics.getHeight();
		}
		for (String warning : plugin.getSetupWarnings())
		{
			drawShadowed(graphics, warning, 0, y, WARNING);
			y += metrics.getHeight();
		}
	}

	private static void drawShadowed(Graphics2D graphics, String text, int x, int y, Color color)
	{
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, y + 1);
		graphics.setColor(color);
		graphics.drawString(text, x, y);
	}

	private static Dimension swap(Dimension d)
	{
		return new Dimension(d.height, d.width);
	}

	private void apply(Dimension size)
	{
		setPreferredSize(size);
		syncedSize = new Dimension(size);
		overlayManager.saveOverlay(this);
	}
}
