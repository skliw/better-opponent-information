package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class BarSelectorTest
{
	@Test
	public void singleModePicksBossThenTargetThenMostRecentlyEngaged()
	{
		BarData guard = BarData.builder().name("Guard").lastEngagedTick(10).build();
		BarData target = BarData.builder().name("Goblin").target(true).lastEngagedTick(5).build();
		BarData boss = BarData.builder().name("Vorkath").boss(true).lastEngagedTick(1).build();

		assertEquals("Vorkath", BarSelector.select(Arrays.asList(guard, target, boss), false,
			TrackMode.BOTH, SortMode.MOST_RECENT, 4).get(0).getName());
		assertEquals("Goblin", BarSelector.select(Arrays.asList(guard, target), false,
			TrackMode.BOTH, SortMode.MOST_RECENT, 4).get(0).getName());
		assertEquals("Guard", BarSelector.select(Arrays.asList(guard,
			BarData.builder().name("Old").lastEngagedTick(2).build()), false, TrackMode.BOTH, SortMode.MOST_RECENT, 4)
			.get(0).getName());
	}

	@Test
	public void trackModeFilters()
	{
		BarData hit = BarData.builder().name("Hit").engaged(true).build();
		BarData attacker = BarData.builder().name("Attacker").attackingMe(true).build();
		BarData target = BarData.builder().name("Target").target(true).build();
		List<BarData> bars = Arrays.asList(hit, attacker, target);

		assertEquals(2, BarSelector.select(bars, true, TrackMode.HIT, SortMode.MOST_RECENT, 10).size());
		assertEquals(2, BarSelector.select(bars, true, TrackMode.ATTACKING_ME, SortMode.MOST_RECENT, 10).size());
		assertEquals(3, BarSelector.select(bars, true, TrackMode.BOTH, SortMode.MOST_RECENT, 10).size());
		assertEquals(2, BarSelector.select(bars, true, TrackMode.BOTH, SortMode.MOST_RECENT, 2).size());
	}

	@Test
	public void partyFightsPassEveryTrackMode()
	{
		List<BarData> bars = Arrays.asList(BarData.builder().name("Party").partyFighting(true).build(),
			BarData.builder().name("Idle").build());
		for (TrackMode mode : new TrackMode[]{TrackMode.HIT, TrackMode.ATTACKING_ME})
		{
			List<BarData> selected = BarSelector.select(bars, true, mode, SortMode.MOST_RECENT, 10);
			assertEquals(1, selected.size());
			assertEquals("Party", selected.get(0).getName());
		}
	}

	@Test
	public void secondsBecomeTicks()
	{
		assertEquals(9, BarSelector.secondsToTicks(5));
		assertEquals(2, BarSelector.secondsToTicks(1));
		assertEquals(100, BarSelector.secondsToTicks(60));
	}
}
