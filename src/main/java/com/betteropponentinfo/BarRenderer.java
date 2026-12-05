package com.betteropponentinfo;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Draws one bar's body in a given style; text is drawn separately by {@link BarTextPainter}. New styles implement
 * this.
 */
interface BarRenderer
{
	int MIN_EXTRA_BAR_PERCENT = 10;
	int MAX_EXTRA_BAR_PERCENT = 60;

	/**
	 * @param bounds where to draw, already sized by the group's frame. If the bar has an extra bar, the bottom
	 * {@link #extraBarHeight} pixels are for it.
	 * @param breakpoints ascending fractions between 0 and 1 to split the bar at; may be empty
	 */
	void render(Graphics2D g, Rectangle bounds, BarData bar, BarAppearance appearance, float[] breakpoints);

	/**
	 * @return how much of a bar's height goes to the game's extra bar, such as a charge bar
	 */
	static int extraBarHeight(int barHeight, int percent)
	{
		int clamped = Math.max(MIN_EXTRA_BAR_PERCENT, Math.min(MAX_EXTRA_BAR_PERCENT, percent));
		return Math.max(3, Math.round(barHeight * clamped / 100f));
	}

	/**
	 * @return the height of the main HP part of the bar
	 */
	static int mainBarHeight(BarData bar, int barHeight, BarAppearance appearance)
	{
		return bar.hasExtraBar()
			? Math.max(1, barHeight - extraBarHeight(barHeight, appearance.getExtraBarPercent()))
			: barHeight;
	}
}
