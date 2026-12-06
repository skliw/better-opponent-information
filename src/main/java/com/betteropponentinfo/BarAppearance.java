package com.betteropponentinfo;

import java.awt.Color;
import lombok.Builder;
import lombok.Value;

/**
 * How one bar looks, independent of its size. Resolved from the bar's own overrides, then its group's, then the
 * global settings.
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
	/** Show your own queued damage on this bar (a group setting). */
	boolean showQueued;
	/** Show party members' queued damage on this bar (a group setting). */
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
	int breakpointGap;
	Color extraBarColor;
	/** Share of the bar's height used by the extra bar, in percent. */
	int extraBarPercent;
	/** Breakpoints set on the bar or group; null means look up the global list by name. */
	float[] breakpoints;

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

	static BarAppearance from(BetterOpponentInfoConfig config)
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
			.extraBarColor(config.extraBarColor())
			.extraBarPercent(config.extraBarHeight())
			.build();
	}

	/**
	 * @return this appearance with any set values from the overrides applied
	 */
	BarAppearance with(BarOverrides overrides)
	{
		if (overrides == null)
		{
			return this;
		}
		BarAppearanceBuilder b = toBuilder();
		if (overrides.getShape() != null)
		{
			b.shape(overrides.getShape());
		}
		if (overrides.getColorMode() != null)
		{
			b.colorMode(overrides.getColorMode());
		}
		if (overrides.getLowHealthColor() != null)
		{
			b.lowHealthColor(new Color(overrides.getLowHealthColor(), true));
		}
		if (overrides.getHealthColor() != null)
		{
			b.healthColor(new Color(overrides.getHealthColor(), true));
		}
		if (overrides.getBackgroundColor() != null)
		{
			b.backgroundColor(new Color(overrides.getBackgroundColor(), true));
		}
		if (overrides.getBorderColor() != null)
		{
			b.borderColor(new Color(overrides.getBorderColor(), true));
		}
		if (overrides.getBorderWidth() != null)
		{
			b.borderWidth(overrides.getBorderWidth());
		}
		if (overrides.getExtraBarColor() != null)
		{
			b.extraBarColor(new Color(overrides.getExtraBarColor(), true));
		}
		if (overrides.getTextColor() != null)
		{
			b.textColor(new Color(overrides.getTextColor(), true));
		}
		if (overrides.getQueuedColor() != null)
		{
			b.queuedColor(new Color(overrides.getQueuedColor(), true));
		}
		if (overrides.getPartyColor() != null)
		{
			b.partyColor(new Color(overrides.getPartyColor(), true));
		}
		if (overrides.getMarkerPosition() != null)
		{
			b.markerPosition(overrides.getMarkerPosition());
		}
		if (overrides.getNamePosition() != null)
		{
			b.namePosition(overrides.getNamePosition());
		}
		if (overrides.getLevelPosition() != null)
		{
			b.levelPosition(overrides.getLevelPosition());
		}
		if (overrides.getHpPosition() != null)
		{
			b.hpPosition(overrides.getHpPosition());
		}
		if (overrides.getQueuedPosition() != null)
		{
			b.queuedPosition(overrides.getQueuedPosition());
		}
		if (overrides.getQueuedText() != null)
		{
			b.queuedText(overrides.getQueuedText());
		}
		if (overrides.getQueuedTextColored() != null)
		{
			b.queuedTextColored(overrides.getQueuedTextColored());
		}
		if (overrides.getExtraBarPercent() != null)
		{
			b.extraBarPercent(overrides.getExtraBarPercent());
		}
		if (overrides.getFont() != null)
		{
			b.font(overrides.getFont());
		}
		if (overrides.getCustomFont() != null && !overrides.getCustomFont().trim().isEmpty())
		{
			b.customFont(overrides.getCustomFont());
		}
		if (overrides.getNameSize() != null)
		{
			b.nameSize(overrides.getNameSize());
		}
		if (overrides.getHpSize() != null)
		{
			b.hpSize(overrides.getHpSize());
		}
		if (overrides.getHpFormat() != null)
		{
			b.hpDisplay(overrides.getHpFormat());
		}
		if (overrides.getTextShadow() != null)
		{
			b.textShadow(overrides.getTextShadow());
		}
		if (overrides.getBreakpointGap() != null)
		{
			b.breakpointGap(overrides.getBreakpointGap());
		}
		String breakpoints = overrides.getBreakpoints();
		if (breakpoints != null && !breakpoints.trim().isEmpty())
		{
			b.breakpoints(Breakpoints.parseValues(breakpoints));
		}
		return b.build();
	}
}
