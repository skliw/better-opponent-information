package com.betteropponentinfo;

import lombok.Data;

/**
 * Optional appearance settings for a group or a single bar. Null means "use the next level up": a bar falls back to
 * its group, and a group falls back to the global settings. Saved as JSON, so colours are stored as ARGB integers.
 */
@Data
class BarOverrides
{
	private Integer healthColor;
	private Integer backgroundColor;
	private Integer borderColor;
	private TextPosition markerPosition;
	private TextPosition namePosition;
	private TextPosition levelPosition;
	private TextPosition hpPosition;
	private HpDisplay hpFormat;
	/** Text size of the marker, name and level. */
	private Integer nameSize;
	/** Text size of the HP text. */
	private Integer hpSize;
	/** Share of the bar's height used by the game's extra bar, in percent. */
	private Integer extraBarPercent;
	/** Comma separated percentages, for example "75, 50, 25". Null or blank uses the global breakpoints list. */
	private String breakpoints;
}
