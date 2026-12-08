package com.opponenthealthbars;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.runelite.client.config.ConfigManager;

/**
 * Lets the sidebar edit the global bar look with the same editor as groups and bars, by mapping
 * {@link BarOverrides} fields to config keys. A key that was never set reads as null ("factory default"), and
 * setting a field back to null unsets the key.
 */
final class GlobalSettings
{
	/** Factory defaults: the config interface's own default values. */
	static final OpponentHealthBarsConfig FACTORY = new OpponentHealthBarsConfig()
	{
	};

	private static final class Entry
	{
		final String key;
		final Class<?> type;
		final Function<BarOverrides, Object> get;
		final BiConsumer<BarOverrides, Object> set;

		Entry(String key, Class<?> type, Function<BarOverrides, Object> get, BiConsumer<BarOverrides, Object> set)
		{
			this.key = key;
			this.type = type;
			this.get = get;
			this.set = set;
		}
	}

	private static final List<Entry> ENTRIES;

	static
	{
		List<Entry> e = new ArrayList<>();
		e.add(new Entry("shape", BarShape.class, BarOverrides::getShape, (o, v) -> o.setShape((BarShape) v)));
		e.add(new Entry("colorMode", ColorMode.class, BarOverrides::getColorMode, (o, v) -> o.setColorMode((ColorMode) v)));
		e.add(new Entry("healthColor", Color.class, BarOverrides::getHealthColor, (o, v) -> o.setHealthColor((Integer) v)));
		e.add(new Entry("lowHealthColor", Color.class, BarOverrides::getLowHealthColor, (o, v) -> o.setLowHealthColor((Integer) v)));
		e.add(new Entry("backgroundColor", Color.class, BarOverrides::getBackgroundColor, (o, v) -> o.setBackgroundColor((Integer) v)));
		e.add(new Entry("borderColor", Color.class, BarOverrides::getBorderColor, (o, v) -> o.setBorderColor((Integer) v)));
		e.add(new Entry("borderWidth", Integer.class, BarOverrides::getBorderWidth, (o, v) -> o.setBorderWidth((Integer) v)));
		e.add(new Entry("queuedDamageColor", Color.class, BarOverrides::getQueuedColor, (o, v) -> o.setQueuedColor((Integer) v)));
		e.add(new Entry("partyColor", Color.class, BarOverrides::getPartyColor, (o, v) -> o.setPartyColor((Integer) v)));
		e.add(new Entry("extraBarColor", Color.class, BarOverrides::getExtraBarColor, (o, v) -> o.setExtraBarColor((Integer) v)));
		e.add(new Entry("extraBarHeight", Integer.class, BarOverrides::getExtraBarPercent, (o, v) -> o.setExtraBarPercent((Integer) v)));
		e.add(new Entry("textColor", Color.class, BarOverrides::getTextColor, (o, v) -> o.setTextColor((Integer) v)));
		e.add(new Entry("markerPosition", TextPosition.class, BarOverrides::getMarkerPosition, (o, v) -> o.setMarkerPosition((TextPosition) v)));
		e.add(new Entry("namePosition", TextPosition.class, BarOverrides::getNamePosition, (o, v) -> o.setNamePosition((TextPosition) v)));
		e.add(new Entry("levelPosition", TextPosition.class, BarOverrides::getLevelPosition, (o, v) -> o.setLevelPosition((TextPosition) v)));
		e.add(new Entry("hpPosition", TextPosition.class, BarOverrides::getHpPosition, (o, v) -> o.setHpPosition((TextPosition) v)));
		e.add(new Entry("queuedPosition", TextPosition.class, BarOverrides::getQueuedPosition, (o, v) -> o.setQueuedPosition((TextPosition) v)));
		e.add(new Entry("queuedText", QueuedTextMode.class, BarOverrides::getQueuedText, (o, v) -> o.setQueuedText((QueuedTextMode) v)));
		e.add(new Entry("queuedTextColored", Boolean.class, BarOverrides::getQueuedTextColored, (o, v) -> o.setQueuedTextColored((Boolean) v)));
		e.add(new Entry("hpDisplay", HpDisplay.class, BarOverrides::getHpFormat, (o, v) -> o.setHpFormat((HpDisplay) v)));
		e.add(new Entry("font", BarFont.class, BarOverrides::getFont, (o, v) -> o.setFont((BarFont) v)));
		e.add(new Entry("customFont", String.class, BarOverrides::getCustomFont, (o, v) -> o.setCustomFont((String) v)));
		e.add(new Entry("nameTextSize", Integer.class, BarOverrides::getNameSize, (o, v) -> o.setNameSize((Integer) v)));
		e.add(new Entry("hpTextSize", Integer.class, BarOverrides::getHpSize, (o, v) -> o.setHpSize((Integer) v)));
		e.add(new Entry("textShadow", Boolean.class, BarOverrides::getTextShadow, (o, v) -> o.setTextShadow((Boolean) v)));
		ENTRIES = Collections.unmodifiableList(e);
	}

	private GlobalSettings()
	{
	}

	/**
	 * @return the config keys this class covers
	 */
	static List<String> keys()
	{
		List<String> keys = new ArrayList<>();
		for (Entry entry : ENTRIES)
		{
			keys.add(entry.key);
		}
		return keys;
	}

	/**
	 * @return the global look as overrides: set keys filled in, unset keys null
	 */
	static BarOverrides read(ConfigManager configManager)
	{
		BarOverrides overrides = new BarOverrides();
		for (Entry entry : ENTRIES)
		{
			String raw = configManager.getConfiguration(OpponentHealthBarsConfig.GROUP, entry.key);
			if (raw == null)
			{
				continue;
			}
			Object value = configManager.getConfiguration(OpponentHealthBarsConfig.GROUP, entry.key, entry.type);
			if (value instanceof Color)
			{
				value = ((Color) value).getRGB();
			}
			if (value instanceof String && ((String) value).trim().isEmpty())
			{
				value = null;
			}
			entry.set.accept(overrides, value);
		}
		return overrides;
	}

	/**
	 * Save the fields that differ from {@code before}.
	 */
	static void write(ConfigManager configManager, BarOverrides before, BarOverrides after)
	{
		for (Entry entry : ENTRIES)
		{
			Object old = entry.get.apply(before);
			Object now = entry.get.apply(after);
			if (Objects.equals(old, now))
			{
				continue;
			}
			if (now == null)
			{
				configManager.unsetConfiguration(OpponentHealthBarsConfig.GROUP, entry.key);
			}
			else
			{
				Object value = entry.type == Color.class ? new Color((Integer) now, true) : now;
				configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, entry.key, value);
			}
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

	/**
	 * @return how bars look with every global setting at its factory default
	 */
	static BarAppearance factoryAppearance()
	{
		return BarAppearance.from(FACTORY);
	}
}
