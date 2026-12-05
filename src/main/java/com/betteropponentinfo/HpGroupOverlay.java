package com.betteropponentinfo;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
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
	protected final BetterOpponentInfoPlugin plugin;
	private final OverlayManager overlayManager;
	private final BarRenderer renderer;
	private final String name;

	private final Rectangle barBounds = new Rectangle();

	// Frame size last applied by or read from the settings, used to tell a drag apart from a settings change
	private Dimension syncedSize;

	HpGroupOverlay(String name, BetterOpponentInfoPlugin plugin, OverlayManager overlayManager, BarRenderer renderer)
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

	/** False hides the frame, for example a disabled group. */
	abstract boolean isActive();

	abstract int configuredWidth();

	abstract int configuredUnitHeight();

	/** Save a new size after the frame was dragged. */
	abstract void saveSize(int width, int unitHeight);

	abstract int spacing();

	abstract GrowDirection growDirection();

	abstract BarAlignment alignment();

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
		if (!isActive())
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

		Dimension frame = syncFrameSize(reserved, spacing);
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
			renderer.render(graphics, barBounds, bar, appearance, plugin.getBreakpoints(bar.getName(), appearance));
			BarTextPainter.paint(graphics, barBounds, BarRenderer.mainBarHeight(bar, barHeight, appearance), bar, appearance);

			cursor += slotHeight + spacing;
		}

		return frame;
	}

	/**
	 * Keeps the frame size and the group's size settings in step, and returns the frame size to draw at.
	 */
	private Dimension syncFrameSize(List<FrameLayout.SlotSpec> reserved, int spacing)
	{
		Dimension expected = FrameLayout.frameSize(configuredWidth(), configuredUnitHeight(), spacing, reserved);
		Dimension current = getPreferredSize();

		if (current == null || syncedSize == null)
		{
			// First frame, or the overlay was reset: the settings decide
			apply(expected);
		}
		else if (!current.equals(syncedSize))
		{
			// The user dragged the frame: work out the new size and save it
			int width = FrameLayout.frameWidth(current.width);
			int unit = FrameLayout.unitHeight(current.height, spacing, reserved);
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
