package com.opponenthealthbars;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Point;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import java.util.Objects;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The frame for one HP group: a movable, resizable overlay holding the group's bars in order.
 * <p>
 * The frame's size is saved by RuneLite like any overlay's. The group's width and unit height mirror it: dragging
 * the frame updates them, and changing them resizes the frame.
 */
abstract class HpGroupOverlay extends Overlay
{
	protected final OpponentHealthBarsPlugin plugin;
	private final OverlayManager overlayManager;
	private final BarRenderer renderer;
	private final String name;

	private final Rectangle barBounds = new Rectangle();

	private static final Color OUTLINE = new Color(255, 255, 255, 120);
	private static final Stroke DASHED = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{4, 3}, 0);
	static final String DRAG_HINT = "Hold Alt to move or resize";

	// Position last seen, to notice the user moving the frame
	private Point lastLocation;
	private boolean locationKnown;

	// Frame size last applied by or read from the settings, used to tell a drag apart from a settings change
	private Dimension syncedSize;

	HpGroupOverlay(String name, OpponentHealthBarsPlugin plugin, OverlayManager overlayManager, BarRenderer renderer)
	{
		super(plugin);
		this.name = name;
		this.plugin = plugin;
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
		// Key for the saved position and size; never change it without migrating
		return name;
	}

	/** Name shown on the frame in Preview. */
	abstract String frameLabel();

	/** False hides the frame, for example a disabled group. */
	abstract boolean isActive();

	abstract int configuredWidth();

	abstract int configuredUnitHeight();

	/** Save a new size after the frame was dragged. */
	abstract void saveSize(int width, int unitHeight);

	abstract int spacing();

	abstract GrowDirection growDirection();

	abstract BarAlignment alignment();

	abstract BarLayout layout();

	/** Grow the frame, for drawing only, while text wouldn't fit. */
	abstract boolean growToFit();

	/** Make text smaller when it wouldn't fit. */
	abstract boolean shrinkText();

	/** What a bar does when its opponent dies; dead bars that are gone are already left out. */
	abstract DeathMode deathMode();

	abstract int fadeMs();

	/** The slots the frame reserves room for, which decide its size. */
	abstract List<FrameLayout.SlotSpec> reservedSlots(Graphics2D graphics);

	/**
	 * @return a slot spec for a bar with this appearance, measuring its text rows
	 */
	static FrameLayout.SlotSpec slotSpec(Graphics2D graphics, GroupMember member, BarAppearance appearance)
	{
		int widthPercent = member != null ? member.getWidthPercent() : GroupMember.MAX_WIDTH_PERCENT;
		double weight = member != null ? member.getHeightWeight() : 1;
		return new FrameLayout.SlotSpec(widthPercent, weight,
			BarTextPainter.rowHeight(graphics, appearance, TextPosition.Row.ABOVE),
			BarTextPainter.rowHeight(graphics, appearance, TextPosition.Row.BELOW));
	}

	abstract List<PlacedBar> bars(boolean preview);

	abstract BarAppearance appearance(PlacedBar bar);

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!isActive() || !plugin.isBarsEnabled())
		{
			return null;
		}

		List<PlacedBar> bars = bars(plugin.isPreview());
		if (bars.isEmpty())
		{
			return null;
		}

		int spacing = spacing();
		List<FrameLayout.SlotSpec> reserved = reservedSlots(graphics);

		boolean vertical = layout() == BarLayout.VERTICAL;
		Dimension frame = syncFrameSize(reserved, spacing, vertical);
		noticeMove();
		if (growToFit())
		{
			frame = grown(graphics, bars, reserved, frame, spacing, vertical);
		}
		if (vertical)
		{
			// A vertical group is the horizontal layout turned a quarter left: bars fill from the bottom, the first bar
			// is on the left, text reads upwards along each bar, and "above" text sits on its left
			Graphics2D turned = (Graphics2D) graphics.create();
			try
			{
				turned.translate(0, frame.height);
				turned.rotate(-Math.PI / 2);
				renderHorizontal(turned, bars, reserved, swap(frame), spacing);
			}
			finally
			{
				turned.dispose();
			}
		}
		else
		{
			renderHorizontal(graphics, bars, reserved, frame, spacing);
		}
		if (plugin.isPreview())
		{
			paintPreviewFrame(graphics, frame);
		}
		return frame;
	}

	private void renderHorizontal(Graphics2D graphics, List<PlacedBar> bars, List<FrameLayout.SlotSpec> reserved,
		Dimension frame, int spacing)
	{
		int unit = FrameLayout.unitHeight(frame.height, spacing, reserved);
		GrowDirection direction = growDirection();
		BarAlignment alignment = alignment();

		int cursor = 0;
		for (PlacedBar placed : bars)
		{
			BarAppearance appearance = appearance(placed);
			FrameLayout.SlotSpec spec = slotSpec(graphics, placed.getMember(), appearance);
			int barHeight = FrameLayout.barHeight(unit, spec.getWeight());
			int barWidth = FrameLayout.barWidth(frame.width, spec.getWidthPercent());
			int slotHeight = FrameLayout.slotHeight(spec, unit);
			int slotTop = direction == GrowDirection.UP ? frame.height - cursor - slotHeight : cursor;

			GroupMember member = placed.getMember();
			BarAlignment anchor = member != null && member.getAnchor() != null ? member.getAnchor() : alignment;
			barBounds.setBounds(FrameLayout.barX(frame.width, barWidth, anchor), slotTop + spec.getTextAbove(), barWidth, barHeight);
			BarData bar = placed.getBar();
			Composite before = graphics.getComposite();
			if (bar.getDiedAt() > 0 && deathMode() == DeathMode.FADE)
			{
				float alpha = 1 - (System.currentTimeMillis() - bar.getDiedAt()) / (float) Math.max(1, fadeMs());
				graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, Math.min(1, alpha))));
			}
			try
			{
				renderer.render(graphics, barBounds, bar, appearance, plugin.getBreakpoints(bar.getName(), appearance));
				BarTextPainter.paint(graphics, barBounds, bar, appearance, false, shrinkText());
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
	private Dimension grown(Graphics2D graphics, List<PlacedBar> bars, List<FrameLayout.SlotSpec> reserved, Dimension frame,
		int spacing, boolean vertical)
	{
		Dimension horizontal = vertical ? swap(frame) : frame;
		int unit = FrameLayout.unitHeight(horizontal.height, spacing, reserved);
		int width = horizontal.width;
		int neededUnit = unit;
		for (PlacedBar placed : bars)
		{
			BarAppearance appearance = appearance(placed);
			FrameLayout.SlotSpec spec = slotSpec(graphics, placed.getMember(), appearance);
			Dimension fit = BarTextPainter.fitSize(graphics, placed.getBar(), appearance, true);
			width = Math.max(width, (int) Math.ceil(fit.width * 100.0 / Math.max(1, spec.getWidthPercent())));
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
	 * Keeps the frame size and the group's size settings in step, and returns the frame size to draw at.
	 */
	private Dimension syncFrameSize(List<FrameLayout.SlotSpec> reserved, int spacing, boolean vertical)
	{
		// Sizes are worked out as a horizontal frame; a vertical frame is the same turned on its side
		Dimension horizontal = FrameLayout.frameSize(configuredWidth(), configuredUnitHeight(), spacing, reserved);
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
			if (width != configuredWidth() || unit != configuredUnitHeight())
			{
				saveSize(width, unit);
			}
		}
		else if (!current.equals(expected))
		{
			// The settings changed (typed size, spacing, members, text lines, or rounding after a drag)
			apply(expected);
		}

		return getPreferredSize();
	}

	/**
	 * Moving a frame also means the user has found Alt-drag.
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
	 * In Preview: a dashed outline and the group's name, so users can tell frames apart, plus a hint on how to move
	 * them until they have.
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

		drawShadowed(graphics, frameLabel(), 0, -4, Color.WHITE);
		if (!plugin.isDragHintSeen())
		{
			drawShadowed(graphics, DRAG_HINT, 0, frame.height + 3 + metrics.getAscent(), new Color(255, 220, 120));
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

	/**
	 * Forget the saved position and size, for a deleted group.
	 */
	void forgetSaved()
	{
		overlayManager.resetOverlay(this);
	}
}
