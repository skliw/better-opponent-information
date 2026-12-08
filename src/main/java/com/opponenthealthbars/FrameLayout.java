package com.opponenthealthbars;

import java.awt.Dimension;
import java.util.List;
import lombok.Value;

/**
 * Size math for a group's frame.
 * <p>
 * A frame reserves a list of slots stacked with fixed spacing. Each slot holds one bar plus optional text lines
 * above and below it. A bar's height is the group's unit height times the bar's weight, so resizing the frame
 * changes the unit and every bar scales together. Text rows have a fixed height from their text size.
 */
final class FrameLayout
{
	static final int MIN_BAR_HEIGHT = 4;
	static final int MAX_BAR_HEIGHT = 100;
	static final int MIN_BAR_WIDTH = 40;
	static final int MAX_BAR_WIDTH = 1000;

	private FrameLayout()
	{
	}

	/**
	 * What one slot needs: its bar's relative size and whether it has text above or below.
	 */
	@Value
	static class SlotSpec
	{
		static final SlotSpec FULL_WIDTH = new SlotSpec(100, 1, 0, 0);

		int widthPercent;
		double weight;
		/** Height of the text row above the bar, 0 for none. */
		int textAbove;
		/** Height of the text row below the bar, 0 for none. */
		int textBelow;
	}

	static int barHeight(int unitHeight, double weight)
	{
		return Math.max(MIN_BAR_HEIGHT, (int) Math.round(unitHeight * weight));
	}

	static int barWidth(int frameWidth, int widthPercent)
	{
		return Math.max(1, (int) Math.round(frameWidth * widthPercent / 100.0));
	}

	static int slotHeight(SlotSpec slot, int unitHeight)
	{
		return slot.getTextAbove() + barHeight(unitHeight, slot.getWeight()) + slot.getTextBelow();
	}

	static Dimension frameSize(int width, int unitHeight, int spacing, List<SlotSpec> slots)
	{
		int height = 0;
		for (SlotSpec slot : slots)
		{
			height += slotHeight(slot, unitHeight);
		}
		height += spacing * Math.max(0, slots.size() - 1);
		return new Dimension(width, Math.max(MIN_BAR_HEIGHT, height));
	}

	/**
	 * @return the unit height that best fills a frame of the given height
	 */
	static int unitHeight(int frameHeight, int spacing, List<SlotSpec> slots)
	{
		if (slots.isEmpty())
		{
			return clamp(frameHeight, MIN_BAR_HEIGHT, MAX_BAR_HEIGHT);
		}

		int fixed = spacing * (slots.size() - 1);
		double weights = 0;
		for (SlotSpec slot : slots)
		{
			fixed += slot.getTextAbove() + slot.getTextBelow();
			weights += slot.getWeight();
		}
		int unit = (int) Math.round((frameHeight - fixed) / Math.max(0.01, weights));
		return clamp(unit, MIN_BAR_HEIGHT, MAX_BAR_HEIGHT);
	}

	static int frameWidth(int width)
	{
		return clamp(width, MIN_BAR_WIDTH, MAX_BAR_WIDTH);
	}

	/**
	 * @return the x offset of a bar of the given width inside the frame
	 */
	static int barX(int frameWidth, int barWidth, BarAlignment alignment)
	{
		switch (alignment)
		{
			case LEFT:
				return 0;
			case RIGHT:
				return frameWidth - barWidth;
			default:
				return (frameWidth - barWidth) / 2;
		}
	}

	private static int clamp(int value, int min, int max)
	{
		return Math.max(min, Math.min(max, value));
	}
}
