package com.opponenthealthbars;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Parses breakpoint lists: per-opponent lines such as {@code "Alchemical Hydra: 75, 50, 25"}, where the opponent is a
 * name or an NPC ID ({@code "8615: 50"}), or a bare list of percentages such as {@code "75, 50, 25"}.
 */
final class Breakpoints
{
	static final float[] NONE = new float[0];

	private Breakpoints()
	{
	}

	/**
	 * @return breakpoints by normalized name, each sorted ascending as fractions between 0 and 1
	 */
	static Map<String, float[]> parse(String config)
	{
		if (config == null || config.isEmpty())
		{
			return Collections.emptyMap();
		}

		Map<String, float[]> result = new HashMap<>();
		for (String line : config.split("\r?\n"))
		{
			int colon = line.indexOf(':');
			if (colon <= 0)
			{
				continue;
			}

			String name = normalizeName(line.substring(0, colon));
			float[] values = parseValues(line.substring(colon + 1));
			if (!name.isEmpty() && values.length > 0)
			{
				result.put(name, values);
			}
		}
		return result;
	}

	/**
	 * @return percentages between 0 and 100 (exclusive) as sorted fractions; anything else is skipped
	 */
	static float[] parseValues(String list)
	{
		if (list == null || list.trim().isEmpty())
		{
			return NONE;
		}

		String[] parts = list.split(",");
		float[] values = new float[parts.length];
		int count = 0;
		for (String part : parts)
		{
			try
			{
				float percent = Float.parseFloat(part.trim().replace("%", ""));
				if (percent > 0 && percent < 100)
				{
					values[count++] = percent / 100f;
				}
			}
			catch (NumberFormatException ignored)
			{
				// skip values that are not numbers
			}
		}

		float[] sorted = Arrays.copyOf(values, count);
		Arrays.sort(sorted);
		return sorted;
	}

	/**
	 * @return the breakpoints for an opponent: the line for its NPC ID if there is one, so a single phase of a boss
	 * can have its own, else the line for its name; none if neither is listed
	 */
	static float[] find(Map<String, float[]> breakpoints, int npcId, String name)
	{
		if (npcId > 0)
		{
			float[] byId = breakpoints.get(Integer.toString(npcId));
			if (byId != null)
			{
				return byId;
			}
		}
		float[] byName = name == null ? null : breakpoints.get(normalizeName(name));
		return byName != null ? byName : NONE;
	}

	static String normalizeName(String name)
	{
		return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
	}
}
