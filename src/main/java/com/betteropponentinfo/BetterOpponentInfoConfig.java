package com.betteropponentinfo;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * Behaviour settings show in RuneLite's settings panel. Everything visual (the default group, bar look, text and
 * breakpoints) is edited in the plugin's sidebar panel; those items are hidden here but stored the same way.
 * Never rename a key without a migration.
 */
@ConfigGroup(BetterOpponentInfoConfig.GROUP)
public interface BetterOpponentInfoConfig extends Config
{
	String GROUP = "betteropponentinfo";
	String BAR_WIDTH_KEY = "barWidth";
	String BAR_HEIGHT_KEY = "barHeight";
	String BREAKPOINTS_KEY = "breakpoints";
	/** Old "hide after" setting in ticks, migrated to {@link #keepBarsSeconds()}. */
	String OLD_HIDE_AFTER_KEY = "hideAfter";
	String KEEP_BARS_KEY = "keepBarsSeconds";
	/** Old party colour mode (Per member / One color); now a party colour set means one colour. */
	String OLD_PARTY_COLORS_KEY = "partyColors";

	// Notes: RuneLite has no text-only setting, but draws a setting of a type it doesn't know (void) as its label
	// alone, and skips it when saving defaults. Labels accept HTML, so the text can wrap.
	String NOTE_STYLE = "<html><div style='width:165px'>";

	@ConfigItem(
		keyName = "sidebarNote",
		name = NOTE_STYLE + "<b>Bars, styles, groups, queued damage, party and PvP</b> are set in this plugin's sidebar panel: click"
			+ " the health bar icon in RuneLite's toolbar.</div></html>",
		description = "The Default group, how bars look, text, custom groups, party colours and sharing settings are"
			+ " all in the sidebar panel.",
		position = -2
	)
	default void sidebarNote()
	{
	}

	@ConfigItem(
		keyName = "setupNote",
		name = NOTE_STYLE + "<b>Works best with:</b><br>- Party plugin on (for party queued damage)<br>"
			+ "- Opponent Information off<br>- The game's boss health bar on (for exact boss HP)</div></html>",
		description = "Opponent Information shows a second health bar. The game's boss health bar setting gives exact"
			+ " boss HP; the plugin hides the game's bar and shows its own.",
		position = -1
	)
	default void setupNote()
	{
	}

	// General (shown)

	@ConfigItem(
		keyName = "preview",
		name = "Preview",
		description = "Show sample bars in every group so you can place and style them outside combat. Also in the"
			+ " sidebar panel.",
		position = 0
	)
	default boolean preview()
	{
		return false;
	}

	@ConfigItem(
		keyName = "autoPreview",
		name = "Preview while sidebar is open",
		description = "Show sample bars automatically while the plugin's sidebar panel is open",
		position = 1
	)
	default boolean autoPreview()
	{
		return true;
	}

	// Players (hidden: edited in the sidebar's Default group card)

	@ConfigItem(keyName = "showPlayers", name = "Show players", description = "Bars for players you fight where the"
		+ " game lets you attack players", hidden = true)
	default boolean showPlayers()
	{
		return true;
	}

	@ConfigItem(keyName = "lookupPlayerHp", name = "Look up player HP", description = "Look up opponents' Hitpoints"
		+ " level on the hiscores", hidden = true)
	default boolean lookupPlayerHp()
	{
		return false;
	}

	@Alpha
	@ConfigItem(keyName = "partyColor", name = "Party damage", description = "One colour for party members'"
		+ " queued damage; unset gives each member their own", hidden = true)
	default Color partyColor()
	{
		return null;
	}

	// Default group (hidden: edited in the sidebar)

	@Range(min = 1, max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = KEEP_BARS_KEY, name = "Keep bars after combat for", description = "How long a bar stays"
		+ " after you stop fighting", hidden = true)
	default int keepBarsSeconds()
	{
		return 5;
	}

	@ConfigItem(keyName = "queuedDamage", name = "Queued damage", description = "Show your queued damage",
		hidden = true)
	default boolean queuedDamage()
	{
		return true;
	}

	@ConfigItem(keyName = "partyQueuedDamage", name = "Party queued damage", description = "Show party members'"
		+ " queued damage", hidden = true)
	default boolean partyQueuedDamage()
	{
		return true;
	}

	@ConfigItem(keyName = "multiCombat", name = "Multi Opponent Information",
		description = "One bar per opponent", hidden = true)
	default boolean multiCombat()
	{
		return false;
	}

	@ConfigItem(keyName = "trackMode", name = "Show bars for", description = "Which opponents get bars", hidden = true)
	default TrackMode trackMode()
	{
		return TrackMode.BOTH;
	}

	@ConfigItem(keyName = "sortMode", name = "Sort by", description = "Order of bars", hidden = true)
	default SortMode sortMode()
	{
		return SortMode.BOSSES_FIRST;
	}

	@Range(min = 2, max = 10)
	@ConfigItem(keyName = "maxBars", name = "Max bars", description = "Most bars at once", hidden = true)
	default int maxBars()
	{
		return 4;
	}

	@ConfigItem(keyName = "layout", name = "Layout", description = "Horizontal or vertical", hidden = true)
	default BarLayout layout()
	{
		return BarLayout.HORIZONTAL;
	}

	@ConfigItem(keyName = "growDirection", name = "New bars", description = "Where new bars appear", hidden = true)
	default GrowDirection growDirection()
	{
		return GrowDirection.DOWN;
	}

	@Range(max = 20)
	@ConfigItem(keyName = "barSpacing", name = "Spacing", description = "Gap between bars", hidden = true)
	default int barSpacing()
	{
		return 2;
	}

	@Range(min = FrameLayout.MIN_BAR_WIDTH, max = FrameLayout.MAX_BAR_WIDTH)
	@ConfigItem(keyName = BAR_WIDTH_KEY, name = "Width", description = "Frame width", hidden = true)
	default int barWidth()
	{
		return 200;
	}

	@Range(min = FrameLayout.MIN_BAR_HEIGHT, max = FrameLayout.MAX_BAR_HEIGHT)
	@ConfigItem(keyName = BAR_HEIGHT_KEY, name = "Normal bar height", description = "Bar height", hidden = true)
	default int barHeight()
	{
		return 20;
	}

	@ConfigItem(keyName = BREAKPOINTS_KEY, name = "Breakpoints", description = "Name: percentages, one per line",
		hidden = true)
	default String breakpoints()
	{
		return "";
	}

	// Defaults for all bars (hidden: edited in the sidebar)

	@ConfigItem(keyName = "shape", name = "Shape", description = "Bar shape", hidden = true)
	default BarShape shape()
	{
		return BarShape.OLD_SCHOOL;
	}

	@ConfigItem(keyName = "colorMode", name = "Color mode", description = "Solid or gradient", hidden = true)
	default ColorMode colorMode()
	{
		return ColorMode.SOLID;
	}

	@Range(max = 6)
	@ConfigItem(keyName = "borderWidth", name = "Border width", description = "Border thickness", hidden = true)
	default int borderWidth()
	{
		return 1;
	}

	@Alpha
	@ConfigItem(keyName = "healthColor", name = "Health", description = "Health color", hidden = true)
	default Color healthColor()
	{
		return new Color(0, 146, 54, 230);
	}

	@Alpha
	@ConfigItem(keyName = "lowHealthColor", name = "Low health", description = "Gradient color near 0 HP", hidden = true)
	default Color lowHealthColor()
	{
		return new Color(220, 30, 30);
	}

	@Alpha
	@ConfigItem(keyName = "backgroundColor", name = "Missing health", description = "Missing health color",
		hidden = true)
	default Color backgroundColor()
	{
		return new Color(102, 15, 16, 230);
	}

	@Alpha
	@ConfigItem(keyName = "borderColor", name = "Border", description = "Border color", hidden = true)
	default Color borderColor()
	{
		return new Color(0, 0, 0, 230);
	}

	@Alpha
	@ConfigItem(keyName = "queuedDamageColor", name = "Queued damage", description = "Queued damage color",
		hidden = true)
	default Color queuedDamageColor()
	{
		return new Color(255, 176, 0);
	}

	@Alpha
	@ConfigItem(keyName = "extraBarColor", name = "Second boss bar",
		description = "Color of the second bar some bosses have", hidden = true)
	default Color extraBarColor()
	{
		return new Color(230, 190, 30, 230);
	}

	@Range(min = BarRenderer.MIN_EXTRA_BAR_PERCENT, max = BarRenderer.MAX_EXTRA_BAR_PERCENT)
	@ConfigItem(keyName = "extraBarHeight", name = "Second boss bar height",
		description = "Share of the bar", hidden = true)
	default int extraBarHeight()
	{
		return 30;
	}

	@ConfigItem(keyName = "markerPosition", name = "Hit marker", description = "Where the * goes", hidden = true)
	default TextPosition markerPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(keyName = "namePosition", name = "Name", description = "Where the name goes", hidden = true)
	default TextPosition namePosition()
	{
		return TextPosition.INSIDE_LEFT;
	}

	@ConfigItem(keyName = "levelPosition", name = "Level", description = "Where the level goes", hidden = true)
	default TextPosition levelPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(keyName = "hpPosition", name = "HP", description = "Where the HP goes", hidden = true)
	default TextPosition hpPosition()
	{
		return TextPosition.INSIDE_RIGHT;
	}

	@ConfigItem(keyName = "hpDisplay", name = "HP format", description = "Flat, percentage or both", hidden = true)
	default HpDisplay hpDisplay()
	{
		return HpDisplay.BOTH;
	}

	@ConfigItem(keyName = "font", name = "Font", description = "Text font", hidden = true)
	default BarFont font()
	{
		return BarFont.RUNESCAPE_SMALL;
	}

	@ConfigItem(keyName = "customFont", name = "Custom font", description = "Installed font name", hidden = true)
	default String customFont()
	{
		return "";
	}

	@Range(min = BarTextPainter.MIN_TEXT_SIZE, max = BarTextPainter.MAX_TEXT_SIZE)
	@ConfigItem(keyName = "nameTextSize", name = "Name size", description = "Name text size", hidden = true)
	default int nameTextSize()
	{
		return 16;
	}

	@Range(min = BarTextPainter.MIN_TEXT_SIZE, max = BarTextPainter.MAX_TEXT_SIZE)
	@ConfigItem(keyName = "hpTextSize", name = "HP size", description = "HP text size", hidden = true)
	default int hpTextSize()
	{
		return 16;
	}

	@ConfigItem(keyName = "textColor", name = "Text", description = "Text color", hidden = true)
	default Color textColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(keyName = "textShadow", name = "Text shadow", description = "Shadow behind text", hidden = true)
	default boolean textShadow()
	{
		return true;
	}

	@Range(max = 10)
	@ConfigItem(keyName = "breakpointGap", name = "Breakpoint gap", description = "Gap at breakpoints", hidden = true)
	default int breakpointGap()
	{
		return 2;
	}

	// Remembered state (hidden)

	@ConfigItem(keyName = "dragHintSeen", name = "Drag hint seen", description = "The user has moved a frame",
		hidden = true)
	default boolean dragHintSeen()
	{
		return false;
	}
}
