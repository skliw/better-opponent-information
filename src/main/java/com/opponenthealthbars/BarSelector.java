package com.opponenthealthbars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Picks which bars show, and in what order.
 */
final class BarSelector
{
	// One bar: the boss, else the current target, else whatever was fought most recently
	static final Comparator<BarData> SINGLE_BAR_ORDER = Comparator.comparing(BarData::isBoss).reversed()
		.thenComparing(Comparator.comparing(BarData::isTarget).reversed())
		.thenComparing(Comparator.comparingInt(BarData::getLastEngagedTick).reversed());

	private BarSelector()
	{
	}

	/**
	 * @return game ticks in this many seconds, rounded up (a tick is 0.6 seconds)
	 */
	static int secondsToTicks(int seconds)
	{
		// Whole numbers only: seconds / 0.6 in floating point can land just above a whole number
		return (5 * seconds + 2) / 3;
	}

	/**
	 * @return true if the bar was fought within the keep time
	 */
	static boolean isRecent(BarData bar, int keepSeconds, int tick)
	{
		return tick - bar.getLastEngagedTick() <= secondsToTicks(keepSeconds);
	}

	/**
	 * @return the bars to show, in order: one bar, or with several bars on, those the track mode allows, sorted and
	 * capped at the maximum
	 */
	static List<BarData> select(List<BarData> bars, boolean multi, TrackMode trackMode, SortMode sortMode, int maxBars)
	{
		List<BarData> chosen = new ArrayList<>();
		for (BarData bar : bars)
		{
			if (!multi || matches(bar, trackMode))
			{
				chosen.add(bar);
			}
		}
		if (chosen.isEmpty())
		{
			return Collections.emptyList();
		}

		if (!multi)
		{
			chosen.sort(SINGLE_BAR_ORDER);
			return Collections.singletonList(chosen.get(0));
		}
		chosen.sort(BarDataBuilder.comparator(sortMode));
		return chosen.size() > maxBars ? new ArrayList<>(chosen.subList(0, maxBars)) : chosen;
	}

	private static boolean matches(BarData bar, TrackMode mode)
	{
		if (bar.isBoss() || bar.isTarget())
		{
			return true;
		}
		switch (mode)
		{
			case HIT:
				return bar.isEngaged() || bar.isPartyFighting();
			case ATTACKING_ME:
				return bar.isAttackingMe() || bar.isPartyFighting();
			default:
				return true;
		}
	}
}
