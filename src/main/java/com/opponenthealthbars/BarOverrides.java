package com.opponenthealthbars;

import lombok.Data;

/**
 * Optional appearance settings for a group or a single bar. Null means "use the next level up": a bar falls back to
 * its group, and a group falls back to the global settings. Saved as JSON, so colours are stored as ARGB integers.
 */
@Data
class BarOverrides
{
	private BarShape shape;
	private ColorMode colorMode;
	private Integer lowHealthColor;
	private Integer healthColor;
	private Integer backgroundColor;
	private Integer borderColor;
	private Integer borderWidth;
	private Integer extraBarColor;
	private Integer textColor;
	private Integer queuedColor;
	/** One colour for party members' queued damage; null inherits, and if nothing sets it each member gets their own. */
	private Integer partyColor;
	private TextPosition markerPosition;
	private TextPosition namePosition;
	private TextPosition levelPosition;
	private TextPosition hpPosition;
	private TextPosition queuedPosition;
	/** What the queued damage text shows. */
	private QueuedTextMode queuedText;
	/** Queued damage text in the queued and party colours; false uses the text colour. */
	private Boolean queuedTextColored;
	private HpDisplay hpFormat;
	private BarFont font;
	/** Font name, used when font is CUSTOM. */
	private String customFont;
	/** Text size of the marker, name and level. */
	private Integer nameSize;
	/** Text size of the HP text. */
	private Integer hpSize;
	/** Share of the bar's height used by the game's extra bar, in percent. */
	private Integer extraBarPercent;
	/** Shadow behind text. */
	private Boolean textShadow;
	/** Width of the gap at each breakpoint, in pixels. */
	private Integer breakpointGap;
	/** Comma separated percentages, for example "75, 50, 25". Null or blank uses the global breakpoints list. */
	private String breakpoints;

	/**
	 * @return true if nothing is set, so everything uses the next level up
	 */
	boolean isEmpty()
	{
		return equals(new BarOverrides());
	}

	/**
	 * @return how many settings are set here rather than taken from the next level up
	 */
	int setCount()
	{
		int count = 0;
		for (Object value : new Object[]{shape, colorMode, lowHealthColor, healthColor, backgroundColor, borderColor,
			borderWidth, extraBarColor, textColor, queuedColor, partyColor, markerPosition, namePosition, levelPosition,
			hpPosition, queuedPosition, queuedText, queuedTextColored, hpFormat, font, customFont, nameSize, hpSize,
			extraBarPercent, textShadow, breakpointGap, breakpoints})
		{
			if (value != null)
			{
				count++;
			}
		}
		return count;
	}

	BarOverrides copy()
	{
		BarOverrides c = new BarOverrides();
		c.shape = shape;
		c.colorMode = colorMode;
		c.lowHealthColor = lowHealthColor;
		c.healthColor = healthColor;
		c.backgroundColor = backgroundColor;
		c.borderColor = borderColor;
		c.borderWidth = borderWidth;
		c.extraBarColor = extraBarColor;
		c.textColor = textColor;
		c.queuedColor = queuedColor;
		c.partyColor = partyColor;
		c.markerPosition = markerPosition;
		c.namePosition = namePosition;
		c.levelPosition = levelPosition;
		c.hpPosition = hpPosition;
		c.queuedPosition = queuedPosition;
		c.queuedText = queuedText;
		c.queuedTextColored = queuedTextColored;
		c.hpFormat = hpFormat;
		c.font = font;
		c.customFont = customFont;
		c.nameSize = nameSize;
		c.hpSize = hpSize;
		c.extraBarPercent = extraBarPercent;
		c.breakpoints = breakpoints;
		c.textShadow = textShadow;
		c.breakpointGap = breakpointGap;
		return c;
	}

	/**
	 * Set everything back to "use the next level up".
	 */
	void clear()
	{
		shape = null;
		colorMode = null;
		lowHealthColor = null;
		healthColor = null;
		backgroundColor = null;
		borderColor = null;
		borderWidth = null;
		extraBarColor = null;
		textColor = null;
		queuedColor = null;
		partyColor = null;
		markerPosition = null;
		namePosition = null;
		levelPosition = null;
		hpPosition = null;
		queuedPosition = null;
		queuedText = null;
		queuedTextColored = null;
		hpFormat = null;
		font = null;
		customFont = null;
		nameSize = null;
		hpSize = null;
		extraBarPercent = null;
		breakpoints = null;
		textShadow = null;
		breakpointGap = null;
	}
}
