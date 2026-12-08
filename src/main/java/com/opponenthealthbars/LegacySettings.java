package com.opponenthealthbars;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.awt.Color;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Moves settings saved by older versions into the current ones, once. Runs at startup.
 */
@Slf4j
final class LegacySettings
{
	/** Old "hide after" setting in ticks, now "keep bars" in seconds. */
	static final String OLD_HIDE_AFTER_KEY = "hideAfter";
	/** Old party colour mode (Per member / One color); now a party colour set means one colour. */
	static final String OLD_PARTY_COLORS_KEY = "partyColors";
	/** Version 1's HP bars style: JSON overrides on top of the settings, edited in the old sidebar panel. */
	static final String OLD_BARS_STYLE_KEY = "barsStyle";
	/** Old "Health bars" on/off switch; turning the plugin off does the same. */
	static final String OLD_SHOW_BARS_KEY = "showBars";
	// Set once the default "Never show bars for" list has been added to a V1 user's list
	static final String DENY_LIST_ADDED_KEY = "defaultDenyListAdded";
	// Set once a V1 user's "Keep bars for" has been moved off the old default
	static final String KEEP_BARS_LOWERED_KEY = "keepBarsDefaultLowered";
	private static final String OLD_KEEP_BARS_DEFAULT = "5";

	/**
	 * Version 1's style overrides, as saved in JSON (the field names are the JSON names). Colours are ARGB integers.
	 * Null means not set.
	 */
	static final class OldStyle
	{
		BarShape shape;
		ColorMode colorMode;
		Integer lowHealthColor;
		Integer healthColor;
		Integer backgroundColor;
		Integer borderColor;
		Integer borderWidth;
		Integer extraBarColor;
		Integer textColor;
		Integer queuedColor;
		Integer partyColor;
		TextPosition markerPosition;
		TextPosition namePosition;
		TextPosition levelPosition;
		TextPosition hpPosition;
		TextPosition queuedPosition;
		QueuedTextMode queuedText;
		Boolean queuedTextColored;
		HpDisplay hpFormat;
		BarFont font;
		String customFont;
		Integer nameSize;
		Integer hpSize;
		Integer extraBarPercent;
		Boolean textShadow;
		Integer breakpointGap;
	}

	private LegacySettings()
	{
	}

	static void migrate(ConfigManager configManager, Gson gson)
	{
		migrateHideAfter(configManager);
		migratePartyColors(configManager);
		migrateBarsStyle(configManager, gson);
		configManager.unsetConfiguration(OpponentHealthBarsConfig.GROUP, OLD_SHOW_BARS_KEY);
		addDefaultDenyList(configManager);
		lowerKeepBars(configManager);
	}

	/**
	 * "Keep bars for" was hidden in V1, at 5 seconds, so a saved 5 is the old default rather than a choice: move it to
	 * the new default once.
	 */
	private static void lowerKeepBars(ConfigManager configManager)
	{
		if (get(configManager, KEEP_BARS_LOWERED_KEY) != null)
		{
			return;
		}
		if (OLD_KEEP_BARS_DEFAULT.equals(get(configManager, OpponentHealthBarsConfig.KEEP_BARS_KEY)))
		{
			set(configManager, OpponentHealthBarsConfig.KEEP_BARS_KEY, OpponentHealthBarsConfig.DEFAULT_KEEP_BARS_SECONDS);
		}
		set(configManager, KEEP_BARS_LOWERED_KEY, true);
	}

	/**
	 * V1 saved an empty "Never show bars for", so the new default list never reaches existing users. Add it to their
	 * list once; if they take it out again, it stays out.
	 */
	private static void addDefaultDenyList(ConfigManager configManager)
	{
		if (get(configManager, DENY_LIST_ADDED_KEY) != null)
		{
			return;
		}
		String saved = get(configManager, OpponentHealthBarsConfig.BAR_DENY_KEY);
		if (saved != null)
		{
			set(configManager, OpponentHealthBarsConfig.BAR_DENY_KEY, withDefaultDenyList(saved));
		}
		set(configManager, DENY_LIST_ADDED_KEY, true);
	}

	static String withDefaultDenyList(String saved)
	{
		String entry = OpponentHealthBarsConfig.DEFAULT_DENY_LIST;
		if (saved.trim().isEmpty())
		{
			return entry;
		}
		if (saved.toLowerCase().contains("jewelled crab"))
		{
			return saved;
		}
		return saved + "\n" + entry;
	}

	/**
	 * "Hide after" was in ticks; "Keep bars" is in seconds.
	 */
	private static void migrateHideAfter(ConfigManager configManager)
	{
		String ticks = get(configManager, OLD_HIDE_AFTER_KEY);
		if (ticks == null)
		{
			return;
		}
		Integer seconds = secondsFromTicks(ticks);
		if (seconds != null)
		{
			set(configManager, OpponentHealthBarsConfig.KEEP_BARS_KEY, seconds);
		}
		configManager.unsetConfiguration(OpponentHealthBarsConfig.GROUP, OLD_HIDE_AFTER_KEY);
	}

	/**
	 * Party colours had a mode (Per member / One color) plus a colour. Now a party colour that is set means one
	 * colour, and none means a colour per member.
	 */
	private static void migratePartyColors(ConfigManager configManager)
	{
		String mode = get(configManager, OLD_PARTY_COLORS_KEY);
		if (mode == null)
		{
			return;
		}
		String color = get(configManager, "partyColor");
		if ("ONE_COLOR".equals(mode))
		{
			if (color == null)
			{
				// The old default colour
				set(configManager, "partyColor", PartyColors.PALETTE[0]);
			}
		}
		else if (color != null)
		{
			configManager.unsetConfiguration(OpponentHealthBarsConfig.GROUP, "partyColor");
		}
		configManager.unsetConfiguration(OpponentHealthBarsConfig.GROUP, OLD_PARTY_COLORS_KEY);
	}

	/**
	 * Version 1 kept the HP bars' look as overrides on top of the settings. Write each override into its setting, so
	 * the bars look the same now that the settings are all there is.
	 */
	private static void migrateBarsStyle(ConfigManager configManager, Gson gson)
	{
		String json = get(configManager, OLD_BARS_STYLE_KEY);
		if (json == null)
		{
			return;
		}
		OldStyle style = parse(gson, json);
		if (style != null)
		{
			apply(configManager, style);
		}
		configManager.unsetConfiguration(OpponentHealthBarsConfig.GROUP, OLD_BARS_STYLE_KEY);
	}

	static OldStyle parse(Gson gson, String json)
	{
		if (json.trim().isEmpty())
		{
			return null;
		}
		try
		{
			return gson.fromJson(json, OldStyle.class);
		}
		catch (JsonParseException e)
		{
			log.debug("Could not read the old HP bars style", e);
			return null;
		}
	}

	private static void apply(ConfigManager c, OldStyle s)
	{
		set(c, "shape", s.shape);
		set(c, "colorMode", s.colorMode);
		set(c, "healthColor", color(s.healthColor));
		set(c, "lowHealthColor", color(s.lowHealthColor));
		set(c, "backgroundColor", color(s.backgroundColor));
		set(c, "borderColor", color(s.borderColor));
		set(c, "borderWidth", s.borderWidth);
		set(c, "queuedDamageColor", color(s.queuedColor));
		set(c, "partyColor", color(s.partyColor));
		set(c, "extraBarColor", color(s.extraBarColor));
		set(c, "extraBarHeight", s.extraBarPercent);
		set(c, "textColor", color(s.textColor));
		set(c, "markerPosition", s.markerPosition);
		set(c, "namePosition", s.namePosition);
		set(c, "levelPosition", s.levelPosition);
		set(c, "hpPosition", s.hpPosition);
		set(c, "queuedPosition", s.queuedPosition);
		set(c, "queuedText", s.queuedText);
		set(c, "queuedTextColored", s.queuedTextColored);
		set(c, "hpDisplay", s.hpFormat);
		set(c, "font", s.font);
		if (s.customFont != null && !s.customFont.trim().isEmpty())
		{
			set(c, "customFont", s.customFont);
		}
		set(c, "nameTextSize", s.nameSize);
		set(c, "hpTextSize", s.hpSize);
		set(c, "textShadow", s.textShadow);
		set(c, "breakpointGap", s.breakpointGap);
	}

	private static Color color(Integer argb)
	{
		return argb == null ? null : new Color(argb, true);
	}

	private static String get(ConfigManager configManager, String key)
	{
		return configManager.getConfiguration(OpponentHealthBarsConfig.GROUP, key);
	}

	private static void set(ConfigManager configManager, String key, Object value)
	{
		if (value != null)
		{
			configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, key, value);
		}
	}

	/**
	 * Convert the old "hide after" setting, in game ticks (0.6s), to "keep bars" seconds.
	 *
	 * @return seconds between 1 and 60, or null if the old value can't be read
	 */
	static Integer secondsFromTicks(String ticks)
	{
		try
		{
			return Math.max(1, Math.min(60, (int) Math.round(Integer.parseInt(ticks.trim()) * 0.6)));
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}
}
