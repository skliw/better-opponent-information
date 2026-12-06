package com.betteropponentinfo;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.runelite.client.ui.FontManager;

/**
 * Draws a bar's text fields at their anchors: above, inside or below the bar, each on the left, centre or right.
 * Fields at the same anchor share a line; each field uses its own text size. When a row doesn't fit, fields are
 * dropped in {@link BarText#DROP_ORDER}, and the name is shortened with "..." before it is dropped.
 */
final class BarTextPainter
{
	static final int MIN_TEXT_SIZE = 8;
	static final int MAX_TEXT_SIZE = 32;

	private static final int INSIDE_PADDING = 3;
	private static final int OUTSIDE_PADDING = 1;
	private static final int COLUMN_GAP = 4;
	private static final String ELLIPSIS = "...";
	// A shortened name keeps at least this many letters, otherwise it is hidden
	private static final int MIN_SHORTENED_LENGTH = 2;
	private static final Color SHADOW = Color.BLACK;
	private static final TextPosition.Column[] COLUMNS = {
		TextPosition.Column.LEFT, TextPosition.Column.CENTER, TextPosition.Column.RIGHT};

	private static final Map<String, Font> FONTS = new ConcurrentHashMap<>();
	// Lower-case names of installed font families, loaded the first time a custom font is used
	private static volatile Set<String> installedFonts;

	private BarTextPainter()
	{
	}

	/**
	 * @return the appearance's font at the given size, cached
	 */
	static Font font(BarAppearance appearance, int size)
	{
		int clamped = Math.max(MIN_TEXT_SIZE, Math.min(MAX_TEXT_SIZE, size));
		Font base = baseFont(appearance);
		return FONTS.computeIfAbsent(base.getName() + ':' + clamped, k -> base.deriveFont(Font.PLAIN, (float) clamped));
	}

	private static Font baseFont(BarAppearance appearance)
	{
		BarFont font = appearance.getFont() != null ? appearance.getFont() : BarFont.RUNESCAPE_SMALL;
		switch (font)
		{
			case RUNESCAPE:
				return FontManager.getRunescapeFont();
			case RUNESCAPE_BOLD:
				return FontManager.getRunescapeBoldFont();
			case CUSTOM:
				if (isCustomFontInstalled(appearance))
				{
					return new Font(appearance.getCustomFont().trim(), Font.PLAIN, 16);
				}
				return FontManager.getRunescapeSmallFont();
			default:
				return FontManager.getRunescapeSmallFont();
		}
	}

	/**
	 * @return true if the appearance uses a custom font that is installed. Other fonts fall back to RuneScape Small.
	 */
	static boolean isCustomFontInstalled(BarAppearance appearance)
	{
		String name = appearance.getCustomFont();
		if (appearance.getFont() != BarFont.CUSTOM || name == null || name.trim().isEmpty())
		{
			return false;
		}
		Set<String> installed = installedFonts;
		if (installed == null)
		{
			installed = new HashSet<>();
			for (String family : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
			{
				installed.add(family.toLowerCase(Locale.ROOT));
			}
			installedFonts = installed;
		}
		return installed.contains(name.trim().toLowerCase(Locale.ROOT));
	}

	/**
	 * @return the height of a text row above or below a bar, 0 if the row has no text fields
	 */
	static int rowHeight(Graphics2D g, BarAppearance appearance, TextPosition.Row row)
	{
		int height = 0;
		for (BarText.Field field : BarText.Field.values())
		{
			if (appearance.position(field).getRow() == row)
			{
				FontMetrics fm = g.getFontMetrics(font(appearance, appearance.textSize(field)));
				height = Math.max(height, fm.getAscent() + fm.getDescent());
			}
		}
		return height;
	}

	/**
	 * @param bar the bar's own rectangle; text above and below is drawn just outside it. Inside text is centred on
	 * the whole bar, including any extra bar, so it sits in the same place whether or not an extra bar shows.
	 */
	static void paint(Graphics2D g, Rectangle bar, BarData data, BarAppearance appearance)
	{
		paint(g, bar, data, appearance, false);
	}

	/**
	 * @param overflow let text run past the bar's ends, centred on it, instead of shortening or hiding it. For
	 * nameplates, which are narrow and have room around them.
	 */
	static void paint(Graphics2D g, Rectangle bar, BarData data, BarAppearance appearance, boolean overflow)
	{
		paint(g, bar, data, appearance, overflow, false);
	}

	/**
	 * @param shrink make a row's text smaller, down to the smallest size, when it doesn't fit, before shortening or
	 * hiding anything
	 */
	static void paint(Graphics2D g, Rectangle bar, BarData data, BarAppearance appearance, boolean overflow,
		boolean shrink)
	{
		// The game's fonts are pixel fonts and look best without smoothing; installed fonts need it
		boolean smooth = isCustomFontInstalled(appearance);
		Object previousHint = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		if (smooth)
		{
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		}
		try
		{
			for (TextPosition.Row row : ROWS)
			{
				BarAppearance rowAppearance = shrink && !overflow ? shrunk(g, bar, data, appearance, row) : appearance;
				paintRow(g, bar, data, rowAppearance, row, overflow);
			}
		}
		finally
		{
			if (smooth && previousHint != null)
			{
				g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, previousHint);
			}
		}
	}

	private static final TextPosition.Row[] ROWS = {TextPosition.Row.ABOVE, TextPosition.Row.INSIDE, TextPosition.Row.BELOW};

	/**
	 * @return the smallest bar that shows all of its text without shortening or hiding any. Width covers the inside
	 * row, and the rows above and below too if {@code outside}; height covers the inside row.
	 */
	static Dimension fitSize(Graphics2D g, BarData data, BarAppearance appearance, boolean outside)
	{
		int width = 0;
		int height = 0;
		for (TextPosition.Row row : ROWS)
		{
			if (row != TextPosition.Row.INSIDE && !outside)
			{
				continue;
			}
			Map<BarText.Field, String> texts = rowTexts(data, appearance, row);
			if (texts.isEmpty())
			{
				continue;
			}
			int padding = padding(appearance, row);
			width = Math.max(width, neededWidth(columnWidths(g, texts.keySet(), texts, appearance)) + padding * 2);
			if (row == TextPosition.Row.INSIDE)
			{
				height = maxAscent(g, texts.keySet(), appearance) + appearance.getBorderWidth() * 2;
			}
		}
		return new Dimension(width, height);
	}

	/**
	 * @return the appearance with text sizes stepped down until this row fits the bar, or unchanged if it fits
	 * already or nothing smaller would
	 */
	private static BarAppearance shrunk(Graphics2D g, Rectangle bar, BarData data, BarAppearance appearance,
		TextPosition.Row row)
	{
		Map<BarText.Field, String> texts = rowTexts(data, appearance, row);
		if (texts.isEmpty())
		{
			return appearance;
		}
		int padding = padding(appearance, row);
		int width = bar.width - padding * 2;
		int inner = bar.height - appearance.getBorderWidth() * 2;
		for (int step = 0; ; step++)
		{
			int nameSize = appearance.getNameSize() - step;
			int hpSize = appearance.getHpSize() - step;
			if (nameSize < MIN_TEXT_SIZE && hpSize < MIN_TEXT_SIZE)
			{
				return appearance;
			}
			BarAppearance smaller = step == 0 ? appearance : appearance.toBuilder()
				.nameSize(Math.max(MIN_TEXT_SIZE, nameSize))
				.hpSize(Math.max(MIN_TEXT_SIZE, hpSize))
				.build();
			boolean fitsHeight = row != TextPosition.Row.INSIDE || maxAscent(g, texts.keySet(), smaller) <= inner + 2;
			if (fitsHeight && fits(g, width, texts.keySet(), texts, smaller))
			{
				return smaller;
			}
		}
	}

	/**
	 * @return every field on this row that has something to show
	 */
	private static Map<BarText.Field, String> rowTexts(BarData data, BarAppearance appearance, TextPosition.Row row)
	{
		Map<BarText.Field, String> texts = new EnumMap<>(BarText.Field.class);
		for (BarText.Field field : BarText.Field.values())
		{
			if (appearance.position(field).getRow() == row)
			{
				String text = BarText.text(field, data, appearance);
				if (!text.isEmpty())
				{
					texts.put(field, text);
				}
			}
		}
		return texts;
	}

	private static int maxAscent(Graphics2D g, Set<BarText.Field> fields, BarAppearance appearance)
	{
		int ascent = 0;
		for (BarText.Field field : fields)
		{
			ascent = Math.max(ascent, g.getFontMetrics(font(appearance, appearance.textSize(field))).getAscent());
		}
		return ascent;
	}

	private static int padding(BarAppearance appearance, TextPosition.Row row)
	{
		return row == TextPosition.Row.INSIDE ? INSIDE_PADDING + appearance.getBorderWidth() : OUTSIDE_PADDING;
	}

	private static void paintRow(Graphics2D g, Rectangle bar, BarData data, BarAppearance appearance,
		TextPosition.Row row, boolean overflow)
	{
		Map<BarText.Field, String> texts = new EnumMap<>(BarText.Field.class);
		int ascent = 0;
		int descent = 0;
		int inner = bar.height - appearance.getBorderWidth() * 2;
		for (Map.Entry<BarText.Field, String> entry : rowTexts(data, appearance, row).entrySet())
		{
			FontMetrics fm = g.getFontMetrics(font(appearance, appearance.textSize(entry.getKey())));
			if (row == TextPosition.Row.INSIDE && !overflow && fm.getAscent() > inner + 2)
			{
				// Too big for the bar: hide it rather than squash it
				continue;
			}
			texts.put(entry.getKey(), entry.getValue());
			ascent = Math.max(ascent, fm.getAscent());
			descent = Math.max(descent, fm.getDescent());
		}
		if (texts.isEmpty())
		{
			return;
		}

		int baseline;
		if (row == TextPosition.Row.ABOVE)
		{
			baseline = bar.y - descent;
		}
		else if (row == TextPosition.Row.BELOW)
		{
			baseline = bar.y + bar.height + ascent;
		}
		else
		{
			baseline = bar.y + (bar.height + ascent - descent) / 2;
		}
		int padding = padding(appearance, row);
		int x = bar.x + padding;
		int width = bar.width - padding * 2;
		if (overflow)
		{
			int needed = neededWidth(columnWidths(g, texts.keySet(), texts, appearance));
			if (needed > width)
			{
				x = bar.x + (bar.width - needed) / 2;
				width = needed;
			}
		}
		paintRow(g, data, texts, x, width, baseline, appearance);
	}

	/**
	 * A run of text in one font.
	 */
	private static final class Segment
	{
		final BarText.Field field;
		final String text;
		final Font font;

		Segment(BarText.Field field, String text, Font font)
		{
			this.field = field;
			this.text = text;
			this.font = font;
		}
	}

	private static void paintRow(Graphics2D g, BarData data, Map<BarText.Field, String> texts, int x, int width,
		int baseline, BarAppearance appearance)
	{
		Set<BarText.Field> shown = EnumSet.copyOf(texts.keySet());
		for (int drop = 0; ; drop++)
		{
			if (fits(g, width, shown, texts, appearance))
			{
				int[] widths = columnWidths(g, shown, texts, appearance);
				int[] starts = {x, x + (width - widths[1]) / 2, x + width - widths[2]};
				for (int c = 0; c < COLUMNS.length; c++)
				{
					drawSegments(g, data, segments(COLUMNS[c], shown, texts, appearance), starts[c], baseline, appearance);
				}
				return;
			}

			// Drop the next field that is on this row
			while (drop < BarText.DROP_ORDER.length && !shown.contains(BarText.DROP_ORDER[drop]))
			{
				drop++;
			}
			if (drop >= BarText.DROP_ORDER.length)
			{
				return;
			}

			BarText.Field next = BarText.DROP_ORDER[drop];
			if (next == BarText.Field.NAME && shortenName(g, width, shown, texts, appearance))
			{
				// The shortened name fits; go round once more to draw it
				drop--;
				continue;
			}
			shown.remove(next);
			if (shown.isEmpty())
			{
				return;
			}
		}
	}

	/**
	 * Shortens the name with "..." until its row fits. Leaves the name unchanged and returns false if even a
	 * two-letter name wouldn't fit, so the caller hides it.
	 */
	private static boolean shortenName(Graphics2D g, int width, Set<BarText.Field> shown, Map<BarText.Field, String> texts,
		BarAppearance appearance)
	{
		String full = texts.get(BarText.Field.NAME);
		if (full.endsWith(ELLIPSIS))
		{
			// Already shortened as far as it fits
			return false;
		}

		for (int length = full.length() - 1; length >= MIN_SHORTENED_LENGTH; length--)
		{
			texts.put(BarText.Field.NAME, full.substring(0, length).trim() + ELLIPSIS);
			if (fits(g, width, shown, texts, appearance))
			{
				return true;
			}
		}

		texts.put(BarText.Field.NAME, full);
		return false;
	}

	private static boolean fits(Graphics2D g, int width, Set<BarText.Field> shown, Map<BarText.Field, String> texts,
		BarAppearance appearance)
	{
		int[] widths = columnWidths(g, shown, texts, appearance);
		return fits(width, widths[0], widths[1], widths[2]);
	}

	/**
	 * @return the narrowest row that fits these column widths, by the same rules as {@link #fits}
	 */
	static int neededWidth(int[] widths)
	{
		int left = widths[0];
		int center = widths[1];
		int right = widths[2];
		if (center == 0)
		{
			return left + (left > 0 && right > 0 ? COLUMN_GAP : 0) + right;
		}
		int side = Math.max(left == 0 ? 0 : left + COLUMN_GAP, right == 0 ? 0 : right + COLUMN_GAP);
		return center + side * 2 + 1;
	}

	static boolean fits(int width, int left, int center, int right)
	{
		if (center == 0)
		{
			int gap = left > 0 && right > 0 ? COLUMN_GAP : 0;
			return left + gap + right <= width;
		}
		int side = (width - center) / 2;
		return center <= width
			&& (left == 0 || left + COLUMN_GAP <= side)
			&& (right == 0 || right + COLUMN_GAP <= side);
	}

	private static int[] columnWidths(Graphics2D g, Set<BarText.Field> shown, Map<BarText.Field, String> texts,
		BarAppearance appearance)
	{
		int[] widths = new int[COLUMNS.length];
		for (int c = 0; c < COLUMNS.length; c++)
		{
			for (Segment segment : segments(COLUMNS[c], shown, texts, appearance))
			{
				widths[c] += g.getFontMetrics(segment.font).stringWidth(segment.text);
			}
		}
		return widths;
	}

	/**
	 * The fields at one anchor, in field order, each in its own font, with spacing between them.
	 */
	private static List<Segment> segments(TextPosition.Column column, Set<BarText.Field> shown,
		Map<BarText.Field, String> texts, BarAppearance appearance)
	{
		List<Segment> segments = new ArrayList<>(4);
		BarText.Field previous = null;
		for (BarText.Field field : BarText.Field.values())
		{
			if (!shown.contains(field) || appearance.position(field).getColumn() != column)
			{
				continue;
			}
			String text = BarText.separator(previous, field) + texts.get(field);
			segments.add(new Segment(field, text, font(appearance, appearance.textSize(field))));
			previous = field;
		}
		return segments;
	}

	private static void drawSegments(Graphics2D g, BarData data, List<Segment> segments, int x, int baseline,
		BarAppearance appearance)
	{
		for (Segment segment : segments)
		{
			g.setFont(segment.font);
			if (segment.field != BarText.Field.QUEUED)
			{
				x = drawText(g, segment.text, appearance.getTextColor(), x, baseline, appearance);
				continue;
			}
			// Queued damage is drawn a part at a time, each in its own colour. The parts make up the text after the
			// spacing in front of it.
			List<BarText.Part> parts = BarText.queuedParts(data, appearance);
			int partsLength = 0;
			for (BarText.Part part : parts)
			{
				partsLength += part.text.length();
			}
			String spacing = segment.text.substring(0, Math.max(0, segment.text.length() - partsLength));
			x += g.getFontMetrics(segment.font).stringWidth(spacing);
			for (BarText.Part part : parts)
			{
				x = drawText(g, part.text, part.color, x, baseline, appearance);
			}
		}
	}

	/**
	 * Draws text in the current font, with its shadow if on.
	 *
	 * @return the x just after the text
	 */
	private static int drawText(Graphics2D g, String text, Color color, int x, int baseline, BarAppearance appearance)
	{
		if (appearance.isTextShadow())
		{
			g.setColor(SHADOW);
			g.drawString(text, x + 1, baseline + 1);
		}
		g.setColor(color);
		g.drawString(text, x, baseline);
		return x + g.getFontMetrics().stringWidth(text);
	}
}
