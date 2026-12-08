package com.opponenthealthbars;

import java.awt.Color;
import lombok.Builder;
import lombok.Value;

/**
 * How the bars look, independent of their size, read from the settings.
 */
@Value
@Builder(toBuilder = true)
class BarAppearance
{
	BarShape shape;
	ColorMode colorMode;
	Color lowHealthColor;
	Color healthColor;
	Color backgroundColor;
	Color borderColor;
	Color queuedColor;
	/** One colour for every party member's queued damage, or null for a colour per member. */
	Color partyColor;
	/** Show your own queued damage. */
	boolean showQueued;
	/** Show party members' queued damage. */
	boolean showParty;
	int borderWidth;
	TextPosition markerPosition;
	TextPosition namePosition;
	TextPosition levelPosition;
	TextPosition hpPosition;
	TextPosition queuedPosition;
	QueuedTextMode queuedText;
	/** Queued damage text in the queued and party colours; false uses the text colour. */
	boolean queuedTextColored;
	HpDisplay hpDisplay;
	BarFont font;
	/** Installed font name, used when font is CUSTOM. */
	String customFont;
	/** Text size of the marker, name and level. */
	int nameSize;
	/** Text size of the HP text. */
	int hpSize;
	Color textColor;
	boolean textShadow;
	/** Thickness of the line at each breakpoint; 0 draws none. */
	int breakpointGap;
	/** Colour of the breakpoint lines; see-through cuts the bar instead. */
	Color breakpointColor;
	Color extraBarColor;
	/** Share of the bar's height used by the extra bar, in percent. */
	int extraBarPercent;

	TextPosition position(BarText.Field field)
	{
		switch (field)
		{
			case MARKER:
				return markerPosition;
			case NAME:
				return namePosition;
			case LEVEL:
				return levelPosition;
			case QUEUED:
				return queuedPosition;
			default:
				return hpPosition;
		}
	}

	/**
	 * @return the colour of a party member's queued damage
	 */
	Color partyColor(int slot)
	{
		if (partyColor != null)
		{
			return partyColor;
		}
		return PartyColors.PALETTE[Math.floorMod(slot, PartyColors.PALETTE.length)];
	}

	int textSize(BarText.Field field)
	{
		return field == BarText.Field.HP || field == BarText.Field.QUEUED ? hpSize : nameSize;
	}

	boolean hasText(TextPosition.Row row)
	{
		for (BarText.Field field : BarText.Field.values())
		{
			if (position(field).getRow() == row)
			{
				return true;
			}
		}
		return false;
	}

	static BarAppearance from(OpponentHealthBarsConfig config)
	{
		return BarAppearance.builder()
			.shape(config.shape())
			.colorMode(config.colorMode())
			.lowHealthColor(config.lowHealthColor())
			.healthColor(config.healthColor())
			.backgroundColor(config.backgroundColor())
			.borderColor(config.borderColor())
			.queuedColor(config.queuedDamageColor())
			.partyColor(config.partyColor())
			.showQueued(config.queuedDamage())
			.showParty(config.partyQueuedDamage())
			.borderWidth(config.borderWidth())
			.markerPosition(config.markerPosition())
			.namePosition(config.namePosition())
			.levelPosition(config.levelPosition())
			.hpPosition(config.hpPosition())
			.queuedPosition(config.queuedPosition())
			.queuedText(config.queuedText())
			.queuedTextColored(config.queuedTextColored())
			.hpDisplay(config.hpDisplay())
			.font(config.font())
			.customFont(config.customFont())
			.nameSize(config.nameTextSize())
			.hpSize(config.hpTextSize())
			.textColor(config.textColor())
			.textShadow(config.textShadow())
			.breakpointGap(config.breakpointGap())
			.breakpointColor(config.breakpointColor())
			.extraBarColor(config.extraBarColor())
			.extraBarPercent(config.extraBarHeight())
			.build();
	}
}
