package com.betteropponentinfo;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.inject.Singleton;

/**
 * Flat, crisp bar in the style of the game's own health bars.
 */
@Singleton
class OldSchoolBarRenderer implements BarRenderer
{
	@Override
	public void render(Graphics2D g, Rectangle bounds, BarData bar, BarAppearance appearance, float[] breakpoints)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

		int mainHeight = BarRenderer.mainBarHeight(bar, bounds.height, appearance);
		drawBar(g, bounds.x, bounds.y, bounds.width, mainHeight, bar.fraction(), appearance.getHealthColor(),
			appearance, breakpoints);

		if (bar.hasExtraBar())
		{
			// The extra bar shares the main bar's bottom border line
			int border = appearance.getBorderWidth();
			int y = bounds.y + mainHeight - border;
			drawBar(g, bounds.x, y, bounds.width, bounds.height - mainHeight + border, bar.extraFraction(),
				appearance.getExtraBarColor(), appearance, Breakpoints.NONE);
		}
	}

	private static void drawBar(Graphics2D g, int x, int y, int width, int height, double fraction, Color fill,
		BarAppearance appearance, float[] breakpoints)
	{
		int border = Math.min(appearance.getBorderWidth(), Math.max(0, (height - 1) / 2));
		int innerLeft = x + border;
		int innerWidth = width - border * 2;
		int fillEnd = innerLeft + (int) Math.round(innerWidth * fraction);
		int gap = appearance.getBreakpointGap();

		// Split into segments at each breakpoint; fill is measured across the whole bar, then clipped per segment
		int segmentStart = x;
		int barEnd = x + width;
		int count = gap > 0 ? breakpoints.length : 0;
		for (int i = 0; i <= count; i++)
		{
			int segmentEnd;
			int nextStart;
			if (i < count)
			{
				segmentEnd = innerLeft + Math.round(innerWidth * breakpoints[i]) - gap / 2;
				nextStart = segmentEnd + gap;
			}
			else
			{
				segmentEnd = barEnd;
				nextStart = barEnd;
			}

			if (segmentEnd - segmentStart > border * 2)
			{
				drawSegment(g, segmentStart, y, segmentEnd - segmentStart, height, border, fillEnd, fill, appearance);
			}
			segmentStart = nextStart;
		}
	}

	private static void drawSegment(Graphics2D g, int x, int y, int w, int h, int border, int fillEnd, Color fill,
		BarAppearance appearance)
	{
		if (border > 0)
		{
			g.setColor(appearance.getBorderColor());
			g.fillRect(x, y, w, border);
			g.fillRect(x, y + h - border, w, border);
			g.fillRect(x, y + border, border, h - border * 2);
			g.fillRect(x + w - border, y + border, border, h - border * 2);
		}

		int left = x + border;
		int right = x + w - border;
		int top = y + border;
		int innerHeight = h - border * 2;
		if (innerHeight <= 0 || right <= left)
		{
			return;
		}

		int split = Math.max(left, Math.min(right, fillEnd));
		if (split > left)
		{
			g.setColor(fill);
			g.fillRect(left, top, split - left, innerHeight);
		}
		if (right > split)
		{
			g.setColor(appearance.getBackgroundColor());
			g.fillRect(split, top, right - split, innerHeight);
		}
	}
}
