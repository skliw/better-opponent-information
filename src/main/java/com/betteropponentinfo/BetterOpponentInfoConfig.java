package com.betteropponentinfo;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(BetterOpponentInfoConfig.GROUP)
public interface BetterOpponentInfoConfig extends Config
{
	String GROUP = "betteropponentinfo";
	String BAR_WIDTH_KEY = "barWidth";
	String BAR_HEIGHT_KEY = "barHeight";
	String BREAKPOINTS_KEY = "breakpoints";

	@ConfigSection(name = "Default Group", description = "Bars for opponents not in a custom group. Custom groups are set up"
		+ " in the sidebar panel.", position = 1)
	String defaultGroupSection = "defaultGroup";

	@ConfigSection(name = "Bar", description = "Bar size and colours. Custom groups can override these.", position = 2)
	String barSection = "bar";

	@ConfigSection(name = "Text", description = "Text shown on the bar. Custom groups can override these.", position = 3)
	String textSection = "text";

	@ConfigSection(name = "Breakpoints", description = "Split the bar at phase thresholds", position = 4, closedByDefault = true)
	String breakpointsSection = "breakpoints";

	// General

	@ConfigItem(
		keyName = "preview",
		name = "Preview",
		description = "Show sample bars in every group so you can position, resize and style them outside combat",
		position = 0
	)
	default boolean preview()
	{
		return false;
	}

	// Default group

	@ConfigItem(
		keyName = "multiCombat",
		name = "Multi Combat Health Bars",
		description = "Show a bar for each opponent instead of just your current one",
		position = 0,
		section = defaultGroupSection
	)
	default boolean multiCombat()
	{
		return false;
	}

	@ConfigItem(
		keyName = "trackMode",
		name = "Track",
		description = "Which opponents get a bar with Multi Combat Health Bars on. Your current target always does."
			+ "<br>Bosses never get a bar just for attacking you.",
		position = 1,
		section = defaultGroupSection
	)
	default TrackMode trackMode()
	{
		return TrackMode.BOTH;
	}

	@ConfigItem(
		keyName = "sortMode",
		name = "Sort by",
		description = "Order of the bars with Multi Combat Health Bars on",
		position = 2,
		section = defaultGroupSection
	)
	default SortMode sortMode()
	{
		return SortMode.BOSSES_FIRST;
	}

	@Range(min = 2, max = 10)
	@ConfigItem(
		keyName = "maxBars",
		name = "Max bars",
		description = "Most bars shown at once with Multi Combat Health Bars on",
		position = 3,
		section = defaultGroupSection
	)
	default int maxBars()
	{
		return 4;
	}

	@ConfigItem(
		keyName = "growDirection",
		name = "Grow direction",
		description = "Which way extra bars are added",
		position = 4,
		section = defaultGroupSection
	)
	default GrowDirection growDirection()
	{
		return GrowDirection.DOWN;
	}

	@Range(max = 20)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "barSpacing",
		name = "Bar spacing",
		description = "Gap between bars",
		position = 5,
		section = defaultGroupSection
	)
	default int barSpacing()
	{
		return 2;
	}

	@Range(min = 1, max = 100)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "hideAfter",
		name = "Hide after",
		description = "How long a bar stays after combat with that opponent ends",
		position = 6,
		section = defaultGroupSection
	)
	default int hideAfter()
	{
		return 8;
	}

	// Bar

	@Range(min = FrameLayout.MIN_BAR_WIDTH, max = FrameLayout.MAX_BAR_WIDTH)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = BAR_WIDTH_KEY,
		name = "Width",
		description = "Bar width. Also changes when you resize the frame by dragging (hold Alt).",
		position = 0,
		section = barSection
	)
	default int barWidth()
	{
		return 200;
	}

	@Range(min = FrameLayout.MIN_BAR_HEIGHT, max = FrameLayout.MAX_BAR_HEIGHT)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = BAR_HEIGHT_KEY,
		name = "Height",
		description = "Height of each bar. Also changes when you resize the frame by dragging (hold Alt).",
		position = 1,
		section = barSection
	)
	default int barHeight()
	{
		return 20;
	}

	@Range(max = 6)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "borderWidth",
		name = "Border width",
		description = "Border thickness, 0 for none",
		position = 2,
		section = barSection
	)
	default int borderWidth()
	{
		return 1;
	}

	@Alpha
	@ConfigItem(
		keyName = "healthColor",
		name = "Health color",
		description = "Remaining health",
		position = 3,
		section = barSection
	)
	default Color healthColor()
	{
		return new Color(0, 146, 54, 230);
	}

	@Alpha
	@ConfigItem(
		keyName = "backgroundColor",
		name = "Missing health color",
		description = "Missing health",
		position = 4,
		section = barSection
	)
	default Color backgroundColor()
	{
		return new Color(102, 15, 16, 230);
	}

	@Alpha
	@ConfigItem(
		keyName = "borderColor",
		name = "Border color",
		description = "Border around the bar",
		position = 5,
		section = barSection
	)
	default Color borderColor()
	{
		return new Color(0, 0, 0, 230);
	}

	@Alpha
	@ConfigItem(
		keyName = "extraBarColor",
		name = "Extra bar color",
		description = "Colour of the second bar some bosses have under their HP, such as a charge bar",
		position = 6,
		section = barSection
	)
	default Color extraBarColor()
	{
		return new Color(230, 190, 30, 230);
	}

	@Range(min = BarRenderer.MIN_EXTRA_BAR_PERCENT, max = BarRenderer.MAX_EXTRA_BAR_PERCENT)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "extraBarHeight",
		name = "Extra bar height",
		description = "How much of the bar's height the extra bar (such as a charge bar) takes",
		position = 7,
		section = barSection
	)
	default int extraBarHeight()
	{
		return 30;
	}

	// Text

	@ConfigItem(
		keyName = "markerPosition",
		name = "Engaged marker",
		description = "Where to put the * shown on opponents you've already hit",
		position = 0,
		section = textSection
	)
	default TextPosition markerPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(
		keyName = "namePosition",
		name = "Name",
		description = "Where to put the opponent's name",
		position = 1,
		section = textSection
	)
	default TextPosition namePosition()
	{
		return TextPosition.INSIDE_LEFT;
	}

	@ConfigItem(
		keyName = "levelPosition",
		name = "Combat level",
		description = "Where to put the opponent's combat level",
		position = 2,
		section = textSection
	)
	default TextPosition levelPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(
		keyName = "hpPosition",
		name = "HP",
		description = "Where to put the hitpoints text",
		position = 3,
		section = textSection
	)
	default TextPosition hpPosition()
	{
		return TextPosition.INSIDE_RIGHT;
	}

	@ConfigItem(
		keyName = "hpDisplay",
		name = "HP format",
		description = "Show hitpoints as a number, a percentage, or both. Shows a percentage when hitpoints are unknown.",
		position = 4,
		section = textSection
	)
	default HpDisplay hpDisplay()
	{
		return HpDisplay.BOTH;
	}

	@Range(min = BarTextPainter.MIN_TEXT_SIZE, max = BarTextPainter.MAX_TEXT_SIZE)
	@ConfigItem(
		keyName = "nameTextSize",
		name = "Name size",
		description = "Text size of the name, combat level and engaged marker. 16 is the game's normal small text.",
		position = 5,
		section = textSection
	)
	default int nameTextSize()
	{
		return 16;
	}

	@Range(min = BarTextPainter.MIN_TEXT_SIZE, max = BarTextPainter.MAX_TEXT_SIZE)
	@ConfigItem(
		keyName = "hpTextSize",
		name = "HP size",
		description = "Text size of the hitpoints. 16 is the game's normal small text.",
		position = 6,
		section = textSection
	)
	default int hpTextSize()
	{
		return 16;
	}

	@ConfigItem(
		keyName = "textColor",
		name = "Text color",
		description = "Color of the text on the bar",
		position = 7,
		section = textSection
	)
	default Color textColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(
		keyName = "textShadow",
		name = "Text shadow",
		description = "Draw a shadow behind text so it stays readable",
		position = 8,
		section = textSection
	)
	default boolean textShadow()
	{
		return true;
	}

	// Breakpoints

	@Range(max = 10)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "breakpointGap",
		name = "Gap size",
		description = "Width of the gap at each breakpoint. 0 turns breakpoints off.",
		position = 0,
		section = breakpointsSection
	)
	default int breakpointGap()
	{
		return 2;
	}

	@ConfigItem(
		keyName = BREAKPOINTS_KEY,
		name = "Breakpoints",
		description = "One opponent per line: name, a colon, then percentages. Example:<br>Alchemical Hydra: 75, 50, 25"
			+ "<br>Bars in custom groups can set their own.",
		position = 1,
		section = breakpointsSection
	)
	default String breakpoints()
	{
		return "";
	}
}
