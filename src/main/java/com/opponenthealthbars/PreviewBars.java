package com.opponenthealthbars;

import java.util.Collections;

/**
 * Sample bars for Preview mode. Between them they show every setting that changes how a bar looks, and follow the
 * settings live: the boss has a second bar and the game's phase markers, two samples have queued damage (one with a
 * party member's too), and one has a shield in the game's special colour.
 */
final class PreviewBars
{
	static final String PREVIEW_BOSS = "Preview Boss";
	static final float[] PREVIEW_MARKERS = {0.33f, 0.66f};
	/** The sample with a shield, drawn in the game's shield colour while that setting is on. */
	static final int SHIELD_SAMPLE = 3;

	private static final String[] NAMES = {PREVIEW_BOSS, "Preview Minion", "Preview Brute", "Preview Shield"};
	private static final int[][] STATS = {
		// level, current, max
		{450, 74, 120},
		{70, 12, 40},
		{88, 78, 99},
		{21, 15, 22},
	};

	private PreviewBars()
	{
	}

	static BarData sample(int index, OpponentHealthBarsConfig config)
	{
		int[] stats = STATS[index % STATS.length];
		boolean boss = index == 0;
		boolean shield = index % STATS.length == SHIELD_SAMPLE;
		return BarData.builder()
			.key("preview:" + index)
			.name(NAMES[index % NAMES.length])
			.combatLevel(stats[0])
			.currentHp(stats[1])
			.maxHp(stats[2])
			.hitpointsKnown(true)
			.boss(boss)
			.engaged(index % 2 == 0)
			// The boss shows the second bar and the game's phase markers, as a real boss bar can
			.extraCurrent(boss ? 3 : 0)
			.extraMax(boss ? 5 : 0)
			.gameMarkers(boss && config.gameMarkers() ? PREVIEW_MARKERS : Breakpoints.NONE)
			.specialHealthColor(shield && config.gameColors() ? SpecialBars.SHIELD : null)
			// Every other sample shows queued damage so its colour can be previewed
			.queuedDamage(index % 2 == 0 ? stats[2] / 8 : 0)
			// The first sample also shows a party member's queued damage
			.partyQueued(index == 0
				? Collections.singletonList(new BarData.QueuedPart(stats[2] / 10, 0))
				: Collections.emptyList())
			.build();
	}
}
