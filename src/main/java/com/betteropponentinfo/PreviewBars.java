package com.betteropponentinfo;

/**
 * Sample bars for Preview mode.
 */
final class PreviewBars
{
	static final String PREVIEW_BOSS = "Preview Boss";
	static final float[] PREVIEW_BREAKPOINTS = {0.33f, 0.66f};

	private static final String[] NAMES = {PREVIEW_BOSS, "Preview Minion", "Preview Brute", "Preview Guard"};
	private static final int[][] STATS = {
		// level, current, max
		{450, 74, 120},
		{70, 12, 40},
		{88, 78, 99},
		{21, 22, 22},
	};

	private PreviewBars()
	{
	}

	/**
	 * @param name the bar's name, or null for the default sample names
	 */
	static BarData sample(int index, String name)
	{
		int[] stats = STATS[index % STATS.length];
		boolean boss = index == 0;
		return BarData.builder()
			.key("preview:" + index)
			.name(name != null ? name : NAMES[index % NAMES.length])
			.combatLevel(stats[0])
			.currentHp(stats[1])
			.maxHp(stats[2])
			.hitpointsKnown(true)
			.boss(boss)
			.engaged(index % 2 == 0)
			// The first sample shows an extra bar so its colour can be previewed
			.extraCurrent(boss ? 3 : 0)
			.extraMax(boss ? 5 : 0)
			// Every other sample shows queued damage so its colour can be previewed
			.queuedDamage(index % 2 == 0 ? stats[2] / 8 : 0)
			// The first sample also shows a party member's queued damage
			.partyQueued(index == 0
				? java.util.Collections.singletonList(new BarData.QueuedPart(stats[2] / 10, 0))
				: java.util.Collections.emptyList())
			.build();
	}
}
