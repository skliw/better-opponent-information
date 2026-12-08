package com.opponenthealthbars;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * Every setting, shown in RuneLite's settings panel. Never rename a key without a migration.
 */
@ConfigGroup(OpponentHealthBarsConfig.GROUP)
public interface OpponentHealthBarsConfig extends Config
{
	String GROUP = "opponenthealthbars";
	String BAR_WIDTH_KEY = "barWidth";
	String BAR_HEIGHT_KEY = "barHeight";
	String BREAKPOINTS_KEY = "breakpoints";
	String KEEP_BARS_KEY = "keepBarsSeconds";
	int DEFAULT_KEEP_BARS_SECONDS = 3;
	String BAR_DENY_KEY = "barDenyList";
	// NPCs nobody wants bars for, such as the Jewelled Crab: players hit it for mining, not to fight it
	String DEFAULT_DENY_LIST = "Jewelled Crab*";

	// Notes: RuneLite has no text-only setting, but draws a setting of a type it doesn't know (void) as its label
	// alone, and skips it when saving defaults. Labels accept HTML, so the text can wrap.
	String NOTE_STYLE = "<html><div style='width:165px'>";

	@ConfigSection(name = "Styling", description = "How the bars look", position = 5)
	String STYLING = "styling";

	@ConfigSection(name = "Which opponents", description = "Which opponents get bars, and for how long", position = 10)
	String OPPONENTS = "opponents";

	@ConfigSection(name = "Queued damage", description = "Damage on its way that hasn't landed yet", position = 50)
	String QUEUED = "queued";

	@ConfigSection(name = "Breakpoints", description = "Marks on the bar at set percentages", position = 60,
		closedByDefault = true)
	String BREAKPOINTS = "breakpointsSection";

	// General

	@ConfigItem(keyName = "replaceBossBar", name = "Replace game's boss bar",
		description = "Hide the game's boss health bar; the boss gets one of our bars instead. Turn off to keep the"
			+ " game's bar as well.", position = 2)
	default boolean replaceBossBar()
	{
		return true;
	}

	@ConfigItem(keyName = "preview", name = "Preview",
		description = "Show sample bars so you can place and style them outside combat. The look is set in the side panel.", position = 3)
	default boolean preview()
	{
		return false;
	}

	// Styling: edited in the side panel; the settings below that are hidden here are edited there too

	@ConfigItem(
		keyName = "stylingNote",
		name = NOTE_STYLE + "Colours, text, size and layout are set in the <b>Opponent Health Bars side panel</b>: click"
			+ " the health bar icon in RuneLite's sidebar.</div></html>",
		description = "The side panel has themes, colour pickers and a text placement picker",
		position = 1,
		section = STYLING
	)
	default void stylingNote()
	{
	}

	// Which opponents

	@ConfigItem(keyName = "multiCombat", name = "Multi Opponent Bars",
		description = "One bar per opponent, instead of one bar for the main one", position = 1, section = OPPONENTS)
	default boolean multiCombat()
	{
		return true;
	}

	@Range(min = 2, max = 10)
	@ConfigItem(keyName = "maxBars", name = "Max bars", description = "Most bars at once, with Multi Opponent Bars on",
		position = 2, section = OPPONENTS)
	default int maxBars()
	{
		return 4;
	}

	@ConfigItem(keyName = "trackMode", name = "Show bars for",
		description = "With Multi Opponent Bars on, which opponents get one. Bosses and your target always do.",
		position = 3, section = OPPONENTS)
	default TrackMode trackMode()
	{
		return TrackMode.BOTH;
	}

	@ConfigItem(keyName = "showPartyTargets", name = "Party's opponents",
		description = "Also give a bar to NPCs that RuneLite party members are fighting", position = 4,
		section = OPPONENTS)
	default boolean showPartyTargets()
	{
		return true;
	}

	@ConfigItem(keyName = "showPlayers", name = "Players",
		description = "Also give a bar to players you fight, where the game lets you attack players", position = 5,
		section = OPPONENTS)
	default boolean showPlayers()
	{
		return true;
	}

	@ConfigItem(keyName = "lookupPlayerHp", name = "Look up player HP",
		description = "Look up opponents' Hitpoints level on the hiscores, to show their HP in numbers", position = 6,
		section = OPPONENTS)
	default boolean lookupPlayerHp()
	{
		return false;
	}

	@ConfigItem(keyName = "sortMode", name = "Sort by", description = "Order of the bars, with Multi Opponent Bars on",
		position = 7, section = OPPONENTS)
	default SortMode sortMode()
	{
		return SortMode.BOSSES_FIRST;
	}

	@Range(min = 1, max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = KEEP_BARS_KEY, name = "Keep bars for",
		description = "How long a bar stays after you stop fighting", position = 8, section = OPPONENTS)
	default int keepBarsSeconds()
	{
		return DEFAULT_KEEP_BARS_SECONDS;
	}

	@ConfigItem(keyName = "barDeath", name = "On death", description = "When an opponent dies: fade the bar out, hide"
		+ " it at once, or keep it at 0% until it times out", position = 9, section = OPPONENTS)
	default DeathMode barDeath()
	{
		return DeathMode.KEEP;
	}

	@Range(min = 100, max = 5000)
	@Units(Units.MILLISECONDS)
	@ConfigItem(keyName = "barFadeMs", name = "Fade time", description = "How long a dead opponent's bar takes to fade"
		+ " out", position = 10, section = OPPONENTS)
	default int barFadeMs()
	{
		return 1000;
	}

	@ConfigItem(keyName = "barAllowList", name = "Only show bars for",
		description = NpcFilter.HELP + ". Empty shows everyone.",
		position = 11, section = OPPONENTS)
	default String barAllowList()
	{
		return "";
	}

	@ConfigItem(keyName = BAR_DENY_KEY, name = "Never show bars for",
		description = NpcFilter.HELP, position = 12,
		section = OPPONENTS)
	default String barDenyList()
	{
		return DEFAULT_DENY_LIST;
	}

	// Size and layout (side panel)

	@Range(min = FrameLayout.MIN_BAR_WIDTH, max = FrameLayout.MAX_BAR_WIDTH)
	@Units(Units.PIXELS)
	@ConfigItem(keyName = BAR_WIDTH_KEY, name = "Width", description = "Width of the bars; also set by resizing the"
		+ " frame with Alt held", position = 1, hidden = true)
	default int barWidth()
	{
		return 200;
	}

	@Range(min = FrameLayout.MIN_BAR_HEIGHT, max = FrameLayout.MAX_BAR_HEIGHT)
	@Units(Units.PIXELS)
	@ConfigItem(keyName = BAR_HEIGHT_KEY, name = "Height", description = "Height of each bar; also set by resizing the"
		+ " frame with Alt held", position = 2, hidden = true)
	default int barHeight()
	{
		return 20;
	}

	@Range(max = 20)
	@Units(Units.PIXELS)
	@ConfigItem(keyName = "barSpacing", name = "Spacing", description = "Gap between bars", position = 3,
		hidden = true)
	default int barSpacing()
	{
		return 2;
	}

	@ConfigItem(keyName = "layout", name = "Layout", description = "Bars side by side across, or standing upright",
		position = 4, hidden = true)
	default BarLayout layout()
	{
		return BarLayout.HORIZONTAL;
	}

	@ConfigItem(keyName = "growDirection", name = "New bars", description = "Where new bars appear", position = 5,
		hidden = true)
	default GrowDirection growDirection()
	{
		return GrowDirection.DOWN;
	}

	@ConfigItem(keyName = "growToFit", name = "Grow to fit text",
		description = "Make the frame bigger while text wouldn't fit", position = 6, hidden = true)
	default boolean growToFit()
	{
		return false;
	}

	@ConfigItem(keyName = "shrinkText", name = "Shrink text to fit",
		description = "Make text smaller while it wouldn't fit, before shortening it", position = 7, hidden = true)
	default boolean shrinkText()
	{
		return false;
	}

	// Colours and shape (side panel)

	@ConfigItem(keyName = "shape", name = "Shape", description = "Bar shape", position = 1, hidden = true)
	default BarShape shape()
	{
		return BarShape.OLD_SCHOOL;
	}

	@ConfigItem(keyName = "colorMode", name = "Colour mode",
		description = "One health colour, or a gradient to the low health colour as health drops", position = 2,
		hidden = true)
	default ColorMode colorMode()
	{
		return ColorMode.SOLID;
	}

	@Alpha
	@ConfigItem(keyName = "healthColor", name = "Health", description = "Health colour", position = 3, hidden = true)
	default Color healthColor()
	{
		return new Color(0, 146, 54, 230);
	}

	@Alpha
	@ConfigItem(keyName = "lowHealthColor", name = "Low health", description = "Gradient colour near 0 HP",
		position = 4, hidden = true)
	default Color lowHealthColor()
	{
		return new Color(220, 30, 30);
	}

	@Alpha
	@ConfigItem(keyName = "backgroundColor", name = "Missing health", description = "Colour of the health that's gone",
		position = 5, hidden = true)
	default Color backgroundColor()
	{
		return new Color(102, 15, 16, 230);
	}

	@Alpha
	@ConfigItem(keyName = "borderColor", name = "Border", description = "Border colour", position = 6, hidden = true)
	default Color borderColor()
	{
		return new Color(0, 0, 0, 230);
	}

	@Range(max = 6)
	@Units(Units.PIXELS)
	@ConfigItem(keyName = "borderWidth", name = "Border width", description = "Border thickness", position = 7,
		hidden = true)
	default int borderWidth()
	{
		return 1;
	}

	@Alpha
	@ConfigItem(keyName = "extraBarColor", name = "Second bar",
		description = "Colour of the second bar some bosses have under their health", position = 8, hidden = true)
	default Color extraBarColor()
	{
		return new Color(230, 190, 30, 230);
	}

	@Range(min = BarRenderer.MIN_EXTRA_BAR_PERCENT, max = BarRenderer.MAX_EXTRA_BAR_PERCENT)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "extraBarHeight", name = "Second bar height",
		description = "Share of the bar's height the second boss bar takes", position = 9, hidden = true)
	default int extraBarHeight()
	{
		return 30;
	}

	@ConfigItem(keyName = "gameColors", name = "Game's special colours",
		description = "Use the colours the game gives some health bars, such as blue for a boss's shield, orange for"
			+ " heat or pale blue for ice", position = 10, hidden = true)
	default boolean gameColors()
	{
		return true;
	}

	@ConfigItem(keyName = "gameMarkers", name = "Game's phase markers",
		description = "Show the dividers the game draws on a boss's health bar, unless you've set breakpoints for it",
		position = 11, hidden = true)
	default boolean gameMarkers()
	{
		return true;
	}

	// Text (side panel)

	@ConfigItem(keyName = "namePosition", name = "Name", description = "Where the name goes", position = 1,
		hidden = true)
	default TextPosition namePosition()
	{
		return TextPosition.INSIDE_LEFT;
	}

	@ConfigItem(keyName = "levelPosition", name = "Level", description = "Where the combat level goes", position = 2,
		hidden = true)
	default TextPosition levelPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(keyName = "hpPosition", name = "HP", description = "Where the HP goes", position = 3, hidden = true)
	default TextPosition hpPosition()
	{
		return TextPosition.INSIDE_RIGHT;
	}

	@ConfigItem(keyName = "hpDisplay", name = "HP format", description = "HP as numbers, a percentage or both",
		position = 4, hidden = true)
	default HpDisplay hpDisplay()
	{
		return HpDisplay.BOTH;
	}

	@ConfigItem(keyName = "markerPosition", name = "Hit marker",
		description = "Where the * goes on opponents you've hit", position = 5, hidden = true)
	default TextPosition markerPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(keyName = "font", name = "Font", description = "Text font", position = 6, hidden = true)
	default BarFont font()
	{
		return BarFont.RUNESCAPE_SMALL;
	}

	@ConfigItem(keyName = "customFont", name = "Custom font",
		description = "Name of an installed font, used when Font is Custom", position = 7, hidden = true)
	default String customFont()
	{
		return "";
	}

	@Range(min = BarTextPainter.MIN_TEXT_SIZE, max = BarTextPainter.MAX_TEXT_SIZE)
	@ConfigItem(keyName = "nameTextSize", name = "Name size", description = "Size of the name, level and marker",
		position = 8, hidden = true)
	default int nameTextSize()
	{
		return 16;
	}

	@Range(min = BarTextPainter.MIN_TEXT_SIZE, max = BarTextPainter.MAX_TEXT_SIZE)
	@ConfigItem(keyName = "hpTextSize", name = "HP size", description = "Size of the HP and queued damage text",
		position = 9, hidden = true)
	default int hpTextSize()
	{
		return 16;
	}

	@ConfigItem(keyName = "textColor", name = "Text colour", description = "Text colour", position = 10,
		hidden = true)
	default Color textColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(keyName = "textShadow", name = "Text shadow", description = "Shadow behind text", position = 11,
		hidden = true)
	default boolean textShadow()
	{
		return true;
	}

	// Queued damage

	@ConfigItem(keyName = "queuedDamage", name = "Show my queued damage",
		description = "Show the damage of your attacks that haven't landed yet", position = 1, section = QUEUED)
	default boolean queuedDamage()
	{
		return true;
	}

	@ConfigItem(keyName = "partyQueuedDamage", name = "Show party queued damage",
		description = "Show the queued damage of party members running this plugin", position = 2, section = QUEUED)
	default boolean partyQueuedDamage()
	{
		return true;
	}

	@ConfigItem(keyName = "shareQueuedDamage", name = "Share my queued damage",
		description = "Send your queued damage to your RuneLite party, so members running this plugin see it",
		position = 3, section = QUEUED)
	default boolean shareQueuedDamage()
	{
		return true;
	}

	@Alpha
	@ConfigItem(keyName = "queuedDamageColor", name = "Queued colour", description = "Colour of your queued"
		+ " damage", position = 4, hidden = true)
	default Color queuedDamageColor()
	{
		return new Color(255, 176, 0);
	}

	@Alpha
	@ConfigItem(keyName = "partyColor", name = "Party colour",
		description = "One colour for party members' queued damage; unset gives each member their own", position = 5,
		hidden = true)
	default Color partyColor()
	{
		return null;
	}

	@ConfigItem(keyName = "queuedPosition", name = "Queued text", description = "Where the queued damage text goes",
		position = 6, hidden = true)
	default TextPosition queuedPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(keyName = "queuedText", name = "Text shows",
		description = "Your queued damage, the party's, both added up or both apart", position = 7, hidden = true)
	default QueuedTextMode queuedText()
	{
		return QueuedTextMode.COMBINED;
	}

	@ConfigItem(keyName = "queuedTextColored", name = "Coloured queued text",
		description = "Queued damage text in the queued and party colours, instead of the text colour", position = 8,
		hidden = true)
	default boolean queuedTextColored()
	{
		return true;
	}

	// Breakpoints

	@ConfigItem(keyName = BREAKPOINTS_KEY, name = "Breakpoints",
		description = "One opponent per line: a name or NPC ID, a colon, then percentages. For example"
			+ " \"Vorkath: 50\" or \"12345: 75, 50, 25\". An NPC ID picks out one phase of a boss.", position = 1,
		section = BREAKPOINTS)
	default String breakpoints()
	{
		return "";
	}

	@Range(max = 10)
	@Units(Units.PIXELS)
	@ConfigItem(keyName = "breakpointGap", name = "Breakpoint width",
		description = "Thickness of the line at each breakpoint and phase marker; 0 hides them", position = 2, hidden = true)
	default int breakpointGap()
	{
		return 2;
	}

	@Alpha
	@ConfigItem(keyName = "breakpointColor", name = "Breakpoint colour",
		description = "Colour of the breakpoint lines. Fully see-through (the default) splits the bar into pieces instead.",
		position = 3, hidden = true)
	default Color breakpointColor()
	{
		return new Color(0, 0, 0, 0);
	}

	// Remembered state (hidden)

	@ConfigItem(keyName = "dragHintSeen", name = "Drag hint seen", description = "The user has moved the frame",
		hidden = true)
	default boolean dragHintSeen()
	{
		return false;
	}
}
