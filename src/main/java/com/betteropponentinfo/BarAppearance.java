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
	Color healthColor;
	Color backgroundColor;
	Color borderColor;
	int borderWidth;
	TextPosition markerPosition;
	TextPosition namePosition;
	TextPosition levelPosition;
	TextPosition hpPosition;
	HpDisplay hpDisplay;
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
			default:
				return hpPosition;
		}
	}

	int textSize(BarText.Field field)
	{
		return field == BarText.Field.HP ? hpSize : nameSize;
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
			.healthColor(config.healthColor())
			.backgroundColor(config.backgroundColor())
			.borderColor(config.borderColor())
			.borderWidth(config.borderWidth())
			.markerPosition(config.markerPosition())
			.namePosition(config.namePosition())
			.levelPosition(config.levelPosition())
			.hpPosition(config.hpPosition())
			.hpDisplay(config.hpDisplay())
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
		if (overrides.getExtraBarPercent() != null)
		{
			b.extraBarPercent(overrides.getExtraBarPercent());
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
		String breakpoints = overrides.getBreakpoints();
		if (breakpoints != null && !breakpoints.trim().isEmpty())
		{
			b.breakpoints(Breakpoints.parseValues(breakpoints));
		}
		return b.build();
	}
}
