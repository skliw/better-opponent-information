package com.opponenthealthbars;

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
@ConfigGroup(OpponentHealthBarsConfig.GROUP)
public interface OpponentHealthBarsConfig extends Config
{
	String GROUP = "opponenthealthbars";
	String BAR_WIDTH_KEY = "barWidth";
	String BAR_HEIGHT_KEY = "barHeight";
	String BREAKPOINTS_KEY = "breakpoints";
	/** Old "hide after" setting in ticks, migrated to {@link #keepBarsSeconds()}. */
	String OLD_HIDE_AFTER_KEY = "hideAfter";
	String KEEP_BARS_KEY = "keepBarsSeconds";
	String BAR_ALLOW_KEY = "barAllowList";
	String BAR_DENY_KEY = "barDenyList";
	String NAMEPLATE_ALLOW_KEY = "nameplateAllowList";
	String NAMEPLATE_DENY_KEY = "nameplateDenyList";
	String NAMEPLATE_STYLE_KEY = "nameplateStyle";
	String SELF_STYLE_KEY = "nameplateSelfStyle";
	String OTHERS_STYLE_KEY = "nameplateOthersStyle";
	String BARS_STYLE_KEY = "barsStyle";
	/** Old party colour mode (Per member / One color); now a party colour set means one colour. */
	String OLD_PARTY_COLORS_KEY = "partyColors";

	// Notes: RuneLite has no text-only setting, but draws a setting of a type it doesn't know (void) as its label
	// alone, and skips it when saving defaults. Labels accept HTML, so the text can wrap.
	String NOTE_STYLE = "<html><div style='width:165px'>";

	@ConfigItem(
		keyName = "sidebarNote",
		name = NOTE_STYLE + "<b>HP bars, nameplates, styles, groups, queued damage, party and PvP</b> are set in this plugin's sidebar panel: click"
			+ " the health bar icon in RuneLite's toolbar.</div></html>",
		description = "HP bars, nameplates, the shared style, groups, party colours and sharing settings are"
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

	// Features (shown): each part can be turned off on its own

	@ConfigItem(keyName = "showBars", name = "Health bars",
		description = "The HP bar overlay: the HP bars card and groups' frames. Turn off to use only nameplates or"
			+ " party sharing. Also at the top of the sidebar panel.", position = 1)
	default boolean showBars()
	{
		return true;
	}

	@ConfigItem(keyName = "replaceBossBar", name = "Replace the game's boss bar",
		description = "Hide the game's boss health bar while health bars are on; the boss gets one of our bars instead."
			+ " Turn off to keep the game's bar.", position = 2)
	default boolean replaceBossBar()
	{
		return true;
	}

	@ConfigItem(keyName = "nameplates", name = "NPC nameplates",
		description = "Bars over NPCs in the game world. Set up in the sidebar panel's NPC nameplates card. Your own nameplate"
			+ " is in the Player nameplates card.", position = 3)
	default boolean nameplates()
	{
		return false;
	}

	@ConfigItem(keyName = "playerNameplates", name = "Player nameplates",
		description = "Bars over you and, if you choose, other players. Set up in the sidebar panel's Player nameplates card.",
		position = 3)
	default boolean playerNameplates()
	{
		return true;
	}

	@ConfigItem(keyName = "shareQueuedDamage", name = "Share queued damage with party",
		description = "Send your queued damage to your RuneLite party, so members running this plugin see it. Works with"
			+ " every other part turned off.", position = 4)
	default boolean shareQueuedDamage()
	{
		return true;
	}

	// General (shown)

	@ConfigItem(
		keyName = "preview",
		name = "Preview",
		description = "Show sample bars in every group so you can place and style them outside combat. Also in the"
			+ " sidebar panel.",
		position = 5
	)
	default boolean preview()
	{
		return false;
	}

	@ConfigItem(
		keyName = "autoPreview",
		name = "Preview while sidebar is open",
		description = "Show sample bars automatically while the plugin's sidebar panel is open",
		position = 6
	)
	default boolean autoPreview()
	{
		return true;
	}

	// Players (hidden: edited in the sidebar's HP bars card)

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

	// HP bars card, the default group (hidden: edited in the sidebar)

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

	@ConfigItem(keyName = "showPartyTargets", name = "Show what my party is fighting", description = "Give a bar to NPCs"
		+ " that RuneLite party members are fighting", hidden = true)
	default boolean showPartyTargets()
	{
		return false;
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

	// Shared style (hidden: edited in the sidebar)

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

	@ConfigItem(keyName = "queuedPosition", name = "Queued", description = "Where the queued damage text goes", hidden = true)
	default TextPosition queuedPosition()
	{
		return TextPosition.HIDDEN;
	}

	@ConfigItem(keyName = "queuedText", name = "Queued text", description = "Your queued damage, the party's, both added up or both apart", hidden = true)
	default QueuedTextMode queuedText()
	{
		return QueuedTextMode.COMBINED;
	}

	@ConfigItem(keyName = "queuedTextColored", name = "Queued text colours", description = "Queued damage text in the queued and party colours", hidden = true)
	default boolean queuedTextColored()
	{
		return true;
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

	@ConfigItem(keyName = "barDeath", name = "When an opponent dies", description = "HP bars: fade, hide or keep",
		hidden = true)
	default DeathMode barDeath()
	{
		return DeathMode.KEEP;
	}

	@Range(min = 100, max = 5000)
	@ConfigItem(keyName = "barFadeMs", name = "Fade time", description = "Milliseconds", hidden = true)
	default int barFadeMs()
	{
		return 1000;
	}

	@ConfigItem(keyName = "growToFit", name = "Grow to fit text", description = "HP bars frame grows for text",
		hidden = true)
	default boolean growToFit()
	{
		return false;
	}

	@ConfigItem(keyName = "shrinkText", name = "Shrink text to fit", description = "HP bars text shrinks to fit",
		hidden = true)
	default boolean shrinkText()
	{
		return false;
	}

	// Which opponents the HP bars card shows (hidden: edited in the sidebar)

	@ConfigItem(keyName = BAR_ALLOW_KEY, name = "Only show bars for", description = "NPC list", hidden = true)
	default String barAllowList()
	{
		return "";
	}

	@ConfigItem(keyName = BAR_DENY_KEY, name = "Never show bars for", description = "NPC list", hidden = true)
	default String barDenyList()
	{
		return "";
	}

	// Nameplates (hidden: edited in the sidebar)

	@ConfigItem(keyName = "nameplateShowFor", name = "Show on", description = "Which NPCs", hidden = true)
	default NameplateTarget nameplateShowFor()
	{
		return NameplateTarget.FIGHTING;
	}

	@ConfigItem(keyName = NAMEPLATE_ALLOW_KEY, name = "Only show for", description = "NPC list", hidden = true)
	default String nameplateAllowList()
	{
		return "";
	}

	@ConfigItem(keyName = NAMEPLATE_DENY_KEY, name = "Never show for", description = "NPC list", hidden = true)
	default String nameplateDenyList()
	{
		return "";
	}

	@ConfigItem(keyName = "nameplateHideFull", name = "Hide at full HP", description = "Hide undamaged", hidden = true)
	default boolean nameplateHideFull()
	{
		return false;
	}

	@ConfigItem(keyName = "nameplateDeath", name = "When an NPC dies", description = "Fade, hide or keep", hidden = true)
	default DeathMode nameplateDeath()
	{
		return DeathMode.FADE;
	}

	@Range(min = 100, max = 5000)
	@ConfigItem(keyName = "nameplateFadeMs", name = "Fade time", description = "Milliseconds", hidden = true)
	default int nameplateFadeMs()
	{
		return 1000;
	}

	@ConfigItem(keyName = "nameplateSelf", name = "Show on me", description = "A nameplate over your character",
		hidden = true)
	default boolean nameplateSelf()
	{
		return false;
	}

	@ConfigItem(keyName = "hideGameHpBars", name = "Hide the game's HP bars",
		description = "Hide the game's overhead health bars while nameplates are on", hidden = true)
	default boolean hideGameHpBars()
	{
		return true;
	}

	@ConfigItem(keyName = "keepMyGameHpBar", name = "Keep my game HP bar",
		description = "While the game's HP bars are hidden, still show the game's bar over you", hidden = true)
	default boolean keepMyGameHpBar()
	{
		return true;
	}

	@ConfigItem(keyName = "keepPlayersGameHpBars", name = "Keep other players' game HP bars",
		description = "While the game's HP bars are hidden, still show the game's bar over other players", hidden = true)
	default boolean keepPlayersGameHpBars()
	{
		return true;
	}

	@ConfigItem(keyName = "keepNpcGameHpBars", name = "Keep game HP bars on other NPCs",
		description = "While the game's HP bars are hidden, NPCs without a nameplate still show the game's bar", hidden = true)
	default boolean keepNpcGameHpBars()
	{
		return true;
	}

	@ConfigItem(keyName = "nameplateHover", name = "Also show on hover",
		description = "Show the nameplate of the attackable NPC under the mouse", hidden = true)
	default boolean nameplateHover()
	{
		return false;
	}

	@ConfigItem(keyName = "nameplateAnchor", name = "Anchor", description = "Where on the NPC", hidden = true)
	default NameplateAnchor nameplateAnchor()
	{
		return NameplateAnchor.HP_BAR;
	}

	@Range(min = -100, max = 100)
	@ConfigItem(keyName = "nameplateOffset", name = "Offset", description = "Pixels up", hidden = true)
	default int nameplateOffset()
	{
		return 0;
	}

	@Range(min = 20, max = 200)
	@ConfigItem(keyName = "nameplateWidth", name = "Width", description = "Pixels", hidden = true)
	default int nameplateWidth()
	{
		return 60;
	}

	@Range(min = 2, max = 30)
	@ConfigItem(keyName = "nameplateHeight", name = "Height", description = "Pixels", hidden = true)
	default int nameplateHeight()
	{
		return 8;
	}

	@ConfigItem(keyName = "nameplateSelfOwnSize", name = "Own position and size",
		description = "Player nameplates use their own anchor, offset and size", hidden = true)
	default boolean nameplateSelfOwnSize()
	{
		return false;
	}

	@ConfigItem(keyName = "nameplateSelfAnchor", name = "My anchor", description = "Where on you", hidden = true)
	default NameplateAnchor nameplateSelfAnchor()
	{
		return NameplateAnchor.HP_BAR;
	}

	@Range(min = -100, max = 100)
	@ConfigItem(keyName = "nameplateSelfOffset", name = "My offset", description = "Pixels up", hidden = true)
	default int nameplateSelfOffset()
	{
		return 0;
	}

	@Range(min = 20, max = 200)
	@ConfigItem(keyName = "nameplateSelfWidth", name = "My width", description = "Pixels", hidden = true)
	default int nameplateSelfWidth()
	{
		return 60;
	}

	@Range(min = 2, max = 30)
	@ConfigItem(keyName = "nameplateSelfHeight", name = "My height", description = "Pixels", hidden = true)
	default int nameplateSelfHeight()
	{
		return 8;
	}

	@ConfigItem(keyName = "nameplateSelfAutoSize", name = "My auto size", description = "Grow to fit text", hidden = true)
	default boolean nameplateSelfAutoSize()
	{
		return true;
	}

	@ConfigItem(keyName = "nameplateAutoSize", name = "Auto size", description = "Grow to fit text", hidden = true)
	default boolean nameplateAutoSize()
	{
		return true;
	}

	@ConfigItem(keyName = "nameplateStack", name = "Stack", description = "Stack on shared tiles", hidden = true)
	default boolean nameplateStack()
	{
		return true;
	}

	@ConfigItem(keyName = "nameplateClearIcons", name = "Keep clear of overhead icons",
		description = "Move a nameplate that would cover a protection prayer or skull icon", hidden = true)
	default boolean nameplateClearIcons()
	{
		return true;
	}

	@ConfigItem(keyName = NAMEPLATE_STYLE_KEY, name = "Nameplate style", description = "JSON", hidden = true)
	default String nameplateStyle()
	{
		return "";
	}

	@ConfigItem(keyName = BARS_STYLE_KEY, name = "HP bars style", description = "JSON", hidden = true)
	default String barsStyle()
	{
		return "";
	}

	@ConfigItem(keyName = SELF_STYLE_KEY, name = "Your nameplate style", description = "JSON", hidden = true)
	default String nameplateSelfStyle()
	{
		return "";
	}

	@ConfigItem(keyName = OTHERS_STYLE_KEY, name = "Other players' nameplate style", description = "JSON", hidden = true)
	default String nameplateOthersStyle()
	{
		return "";
	}

	@ConfigItem(keyName = "nameplateOthers", name = "Other players", description = "Which other players get a nameplate",
		hidden = true)
	default OtherPlayersMode nameplateOthers()
	{
		return OtherPlayersMode.OFF;
	}

	@ConfigItem(keyName = "nameplateSelfShow", name = "Show my nameplate", description = "Always, in combat or below full HP",
		hidden = true)
	default SelfNameplateMode nameplateSelfShow()
	{
		return SelfNameplateMode.IN_COMBAT;
	}

	// Remembered state (hidden)

	@ConfigItem(keyName = "dragHintSeen", name = "Drag hint seen", description = "The user has moved a frame",
		hidden = true)
	default boolean dragHintSeen()
	{
		return false;
	}
}
