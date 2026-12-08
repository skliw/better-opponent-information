package com.opponenthealthbars;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Singleton;

/**
 * Draws a bar in any {@link BarShape}, with any {@link ColorMode}, lying down or standing up.
 * <p>
 * Every shape is drawn lying down. A standing bar is drawn by turning the canvas, so it fills from the bottom.
 */
@Singleton
class ShapedBarRenderer implements BarRenderer
{
	private static final int SEGMENTS = 10;
	private static final Color SHINE = new Color(255, 255, 255, 70);
	private static final Color NO_SHINE = new Color(255, 255, 255, 0);

	/**
	 * Part of the fill drawn in its own colour: queued damage.
	 */
	private static final class Part
	{
		final double fraction;
		final Color color;

		Part(double fraction, Color color)
		{
			this.fraction = fraction;
			this.color = color;
		}
	}

	@Override
	public void render(Graphics2D g, Rectangle bounds, BarData bar, BarAppearance appearance, float[] breakpoints)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		try
		{
			draw(g2, bounds, bar, appearance, breakpoints);
		}
		finally
		{
			g2.dispose();
		}
	}

	private void draw(Graphics2D g, Rectangle r, BarData bar, BarAppearance appearance, float[] breakpoints)
	{
		boolean smooth = appearance.getShape() == BarShape.MODERN;
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
			smooth ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF);

		int mainHeight = BarRenderer.mainBarHeight(bar, r.height, appearance);
		double fraction = bar.fraction();
		Color health;
		if (bar.getSpecialHealthColor() != null)
		{
			// The game's own colour for this state, such as a shield, at the transparency the player chose
			health = withAlpha(bar.getSpecialHealthColor(), appearance.getHealthColor());
		}
		else
		{
			health = appearance.getColorMode() == ColorMode.GRADIENT
				? ColorMode.gradient(appearance.getLowHealthColor(), appearance.getHealthColor(), fraction)
				: appearance.getHealthColor();
		}
		drawTrack(g, new Rectangle(r.x, r.y, r.width, mainHeight), fraction, health, queuedParts(bar, appearance),
			appearance, breakpoints);

		if (bar.hasExtraBar())
		{
			// The extra bar shares the main bar's bottom border line
			int border = appearance.getShape() == BarShape.OLD_SCHOOL ? appearance.getBorderWidth() : 0;
			int y = r.y + mainHeight - border;
			drawTrack(g, new Rectangle(r.x, y, r.width, r.height - mainHeight + border), bar.extraFraction(),
				bar.getSpecialExtraColor() != null ? withAlpha(bar.getSpecialExtraColor(), appearance.getExtraBarColor())
					: appearance.getExtraBarColor(), new ArrayList<>(), appearance, Breakpoints.NONE);
		}
	}

	private static Color withAlpha(Color color, Color alphaFrom)
	{
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alphaFrom.getAlpha());
	}

	/**
	 * Queued damage, nearest the end of the fill first.
	 */
	private static List<Part> queuedParts(BarData bar, BarAppearance appearance)
	{
		List<Part> parts = new ArrayList<>(2);
		// Damage can only be measured against a known max HP
		if (bar.getMaxHp() <= 0 || !bar.isHitpointsKnown())
		{
			return parts;
		}
		if (appearance.isShowQueued() && bar.getQueuedDamage() > 0)
		{
			parts.add(new Part(bar.getQueuedDamage() / (double) bar.getMaxHp(), appearance.getQueuedColor()));
		}
		if (!appearance.isShowParty())
		{
			return parts;
		}
		for (BarData.QueuedPart party : bar.getPartyQueued())
		{
			parts.add(new Part(party.getDamage() / (double) bar.getMaxHp(), appearance.partyColor(party.getSlot())));
		}
		return parts;
	}

	private void drawTrack(Graphics2D g, Rectangle r, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance, float[] breakpoints)
	{
		if (r.width <= 0 || r.height <= 0)
		{
			return;
		}
		int lineWidth = appearance.getBreakpointGap();
		if (lineWidth > 0 && breakpoints.length > 0 && appearance.getShape() != BarShape.OLD_SCHOOL)
		{
			// Cut the bar at each breakpoint, so a see-through colour splits it, then draw the lines in their colour.
			// Old School splits itself, giving each piece its own border.
			Rectangle lines = appearance.getShape() == BarShape.SLIM ? slimRect(r) : r;
			List<Rectangle> cuts = breakpointLines(lines, breakpoints, lineWidth);
			Shape clip = g.getClip();
			Area keep = new Area(clip != null ? clip : new Rectangle(r.x - 1, r.y - 1, r.width + 2, r.height + 2));
			for (Rectangle cut : cuts)
			{
				keep.subtract(new Area(cut));
			}
			g.setClip(keep);
			drawShape(g, r, fraction, fill, parts, appearance, Breakpoints.NONE);
			g.setClip(clip);
			fillLines(g, cuts, appearance.getBreakpointColor());
			return;
		}
		drawShape(g, r, fraction, fill, parts, appearance, breakpoints);
	}

	private void drawShape(Graphics2D g, Rectangle r, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance, float[] breakpoints)
	{
		switch (appearance.getShape())
		{
			case MODERN:
				drawModern(g, r, fraction, fill, parts, appearance, breakpoints);
				break;
			case SLIM:
				drawSlim(g, r, fraction, fill, parts, appearance, breakpoints);
				break;
			case SEGMENTED:
				drawSegmented(g, r, fraction, fill, parts, appearance, breakpoints);
				break;
			default:
				drawOldSchool(g, r, fraction, fill, parts, appearance, breakpoints);
				break;
		}
	}

	/**
	 * Fills the inside of a bar: missing health, then health, then queued damage at the end of the health. Measured
	 * across the whole inside, so a clip can cut it into pieces (blocks, breakpoint segments).
	 */
	private static void fillInside(Graphics2D g, int x, int y, int w, int h, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance)
	{
		g.setColor(appearance.getBackgroundColor());
		g.fillRect(x, y, w, h);

		int fillEnd = x + (int) Math.round(w * Math.max(0, Math.min(1, fraction)));
		int cursor = fillEnd;
		int[] starts = new int[parts.size()];
		for (int i = 0; i < parts.size(); i++)
		{
			starts[i] = Math.max(x, cursor - (int) Math.round(w * parts.get(i).fraction));
			cursor = starts[i];
		}
		if (cursor > x)
		{
			g.setColor(fill);
			g.fillRect(x, y, cursor - x, h);
		}
		int end = fillEnd;
		for (int i = 0; i < parts.size(); i++)
		{
			if (end > starts[i])
			{
				g.setColor(parts.get(i).color);
				g.fillRect(starts[i], y, end - starts[i], h);
			}
			end = starts[i];
		}
	}

	// Old School: flat, with a solid border; breakpoints split the bar into pieces, each with its own border, and the
	// gaps between them are filled with the breakpoint colour

	private static void drawOldSchool(Graphics2D g, Rectangle r, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance, float[] breakpoints)
	{
		int border = Math.min(appearance.getBorderWidth(), Math.max(0, (r.height - 1) / 2));
		int innerLeft = r.x + border;
		int innerWidth = r.width - border * 2;
		int gap = appearance.getBreakpointGap();

		int segmentStart = r.x;
		int barEnd = r.x + r.width;
		int count = gap > 0 ? breakpoints.length : 0;
		List<Rectangle> gaps = new ArrayList<>(count);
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

			int w = segmentEnd - segmentStart;
			if (w > border * 2)
			{
				if (border > 0)
				{
					g.setColor(appearance.getBorderColor());
					g.fillRect(segmentStart, r.y, w, r.height);
				}
				Shape clip = g.getClip();
				g.clipRect(segmentStart + border, r.y + border, w - border * 2, r.height - border * 2);
				fillInside(g, innerLeft, r.y + border, innerWidth, r.height - border * 2, fraction, fill, parts, appearance);
				g.setClip(clip);
			}
			if (i < count)
			{
				gaps.add(new Rectangle(segmentEnd, r.y, gap, r.height));
			}
			segmentStart = nextStart;
		}
		fillLines(g, gaps, appearance.getBreakpointColor());
	}

	// Modern: rounded, with a soft shine on the top half

	private static void drawModern(Graphics2D g, Rectangle r, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance, float[] breakpoints)
	{
		float arc = Math.min(r.height, 10);
		RoundRectangle2D outline = new RoundRectangle2D.Float(r.x + 0.5f, r.y + 0.5f, r.width - 1, r.height - 1, arc, arc);

		Shape clip = g.getClip();
		g.clip(outline);
		fillInside(g, r.x, r.y, r.width, r.height, fraction, fill, parts, appearance);
		g.setPaint(new GradientPaint(0, r.y, SHINE, 0, r.y + r.height / 2f, NO_SHINE));
		g.fillRect(r.x, r.y, r.width, (r.height + 1) / 2);
		g.setClip(clip);

		int border = appearance.getBorderWidth();
		if (border > 0)
		{
			g.setColor(appearance.getBorderColor());
			g.setStroke(new BasicStroke(border));
			g.draw(outline);
		}
	}

	// Slim: a thin flat bar across the middle of its space

	private static void drawSlim(Graphics2D g, Rectangle r, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance, float[] breakpoints)
	{
		Rectangle slim = slimRect(r);
		int border = Math.min(1, appearance.getBorderWidth());
		if (border > 0)
		{
			g.setColor(appearance.getBorderColor());
			g.fillRect(slim.x, slim.y, slim.width, slim.height);
		}
		Rectangle inner = new Rectangle(slim.x + border, slim.y + border, slim.width - border * 2, slim.height - border * 2);
		if (inner.width <= 0 || inner.height <= 0)
		{
			return;
		}
		Shape clip = g.getClip();
		g.clip(inner);
		fillInside(g, inner.x, inner.y, inner.width, inner.height, fraction, fill, parts, appearance);
		g.setClip(clip);
	}

	// Segmented: ten blocks with small gaps; the fill runs across them

	private static void drawSegmented(Graphics2D g, Rectangle r, double fraction, Color fill, List<Part> parts,
		BarAppearance appearance, float[] breakpoints)
	{
		int gap = Math.max(1, r.width / 100);
		int border = Math.min(appearance.getBorderWidth(), Math.max(0, (r.height - 1) / 2));
		Shape clip = g.getClip();
		for (int i = 0; i < SEGMENTS; i++)
		{
			int left = r.x + (r.width + gap) * i / SEGMENTS;
			int right = r.x + (r.width + gap) * (i + 1) / SEGMENTS - gap;
			if (right - left <= border * 2)
			{
				continue;
			}
			if (border > 0)
			{
				g.setColor(appearance.getBorderColor());
				g.fillRect(left, r.y, right - left, r.height);
			}
			g.setClip(clip);
			g.clipRect(left + border, r.y + border, right - left - border * 2, r.height - border * 2);
			fillInside(g, r.x, r.y + border, r.width, r.height - border * 2, fraction, fill, parts, appearance);
		}
		g.setClip(clip);
	}

	/**
	 * @return a line of the given width centred on each breakpoint, the height of the bar
	 */
	static List<Rectangle> breakpointLines(Rectangle r, float[] breakpoints, int width)
	{
		List<Rectangle> lines = new ArrayList<>(breakpoints.length);
		for (float breakpoint : breakpoints)
		{
			int x = r.x + Math.round(r.width * breakpoint) - width / 2;
			lines.add(new Rectangle(x, r.y, width, r.height));
		}
		return lines;
	}

	private static void fillLines(Graphics2D g, List<Rectangle> lines, Color color)
	{
		if (color.getAlpha() == 0)
		{
			return;
		}
		g.setColor(color);
		for (Rectangle line : lines)
		{
			g.fillRect(line.x, line.y, line.width, line.height);
		}
	}

	private static Rectangle slimRect(Rectangle r)
	{
		int h = Math.max(2, Math.min(r.height, Math.round(r.height * 0.35f)));
		return new Rectangle(r.x, r.y + (r.height - h) / 2, r.width, h);
	}
}
