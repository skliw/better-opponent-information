package com.betteropponentinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class GroupAssignerTest
{
	private static BarData bar(String name, int firstTick)
	{
		return BarData.builder().key(name + firstTick).name(name).currentHp(50).maxHp(100).firstTick(firstTick).build();
	}

	private static HpGroup group(String id, String... names)
	{
		HpGroup group = new HpGroup();
		group.setId(id);
		for (String name : names)
		{
			GroupMember member = new GroupMember();
			member.setName(name);
			group.getMembers().add(member);
		}
		return group;
	}

	private static List<String> names(List<PlacedBar> bars)
	{
		List<String> names = new ArrayList<>();
		bars.forEach(b -> names.add(b.getBar().getName()));
		return names;
	}

	@Test
	public void barsGoToTheirGroupInMemberOrder()
	{
		HpGroup vasa = group("vasa", "Vasa Nistirio", "Glowing crystal");
		GroupAssigner.Result result = GroupAssigner.assign(
			Arrays.asList(bar("Glowing crystal", 5), bar("Guard", 1), bar("vasa nistirio", 2)),
			Collections.singletonList(vasa));

		assertEquals(Arrays.asList("vasa nistirio", "Glowing crystal"), names(result.byGroup.get("vasa")));
		assertEquals(1, result.unassigned.size());
		assertEquals("Guard", result.unassigned.get(0).getName());
	}

	@Test
	public void sameMemberUsesGroupSortAndMaxBars()
	{
		HpGroup crystals = group("c", "Crystal");
		crystals.setSortMode(SortMode.MOST_RECENT);
		crystals.setMaxBars(2);
		GroupAssigner.Result result = GroupAssigner.assign(
			Arrays.asList(bar("Crystal", 1), bar("Crystal", 3), bar("Crystal", 2)),
			Collections.singletonList(crystals));

		List<PlacedBar> placed = result.byGroup.get("c");
		assertEquals(2, placed.size());
		assertEquals(3, placed.get(0).getBar().getFirstTick());
		assertEquals(2, placed.get(1).getBar().getFirstTick());
	}

	@Test
	public void firstEnabledGroupWins()
	{
		HpGroup disabled = group("a", "Guard");
		disabled.setEnabled(false);
		HpGroup first = group("b", "Guard");
		HpGroup second = group("c", "Guard");
		GroupAssigner.Result result = GroupAssigner.assign(Collections.singletonList(bar("Guard", 1)),
			Arrays.asList(disabled, first, second));

		assertTrue(result.byGroup.containsKey("b"));
		assertEquals(1, result.byGroup.size());
	}

	@Test
	public void singleModePicksBossThenTargetThenMostRecentlyEngaged()
	{
		BarData guard = BarData.builder().name("Guard").lastEngagedTick(10).build();
		BarData target = BarData.builder().name("Goblin").target(true).lastEngagedTick(5).build();
		BarData boss = BarData.builder().name("Vorkath").boss(true).lastEngagedTick(1).build();

		assertEquals("Vorkath", GroupAssigner.selectDefault(Arrays.asList(guard, target, boss), false,
			TrackMode.BOTH, SortMode.MOST_RECENT, 4).get(0).getBar().getName());
		assertEquals("Goblin", GroupAssigner.selectDefault(Arrays.asList(guard, target), false,
			TrackMode.BOTH, SortMode.MOST_RECENT, 4).get(0).getBar().getName());
		assertEquals("Guard", GroupAssigner.selectDefault(Arrays.asList(guard,
			BarData.builder().name("Old").lastEngagedTick(2).build()), false, TrackMode.BOTH, SortMode.MOST_RECENT, 4)
			.get(0).getBar().getName());
	}

	@Test
	public void trackModeFilters()
	{
		BarData hit = BarData.builder().name("Hit").engaged(true).build();
		BarData attacker = BarData.builder().name("Attacker").attackingMe(true).build();
		BarData target = BarData.builder().name("Target").target(true).build();
		List<BarData> bars = Arrays.asList(hit, attacker, target);

		assertEquals(2, GroupAssigner.selectDefault(bars, true, TrackMode.HIT, SortMode.MOST_RECENT, 10).size());
		assertEquals(2, GroupAssigner.selectDefault(bars, true, TrackMode.ATTACKING_ME, SortMode.MOST_RECENT, 10).size());
		assertEquals(3, GroupAssigner.selectDefault(bars, true, TrackMode.BOTH, SortMode.MOST_RECENT, 10).size());
		assertEquals(2, GroupAssigner.selectDefault(bars, true, TrackMode.BOTH, SortMode.MOST_RECENT, 2).size());
	}

	@Test
	public void partyFightsPassEveryTrackMode()
	{
		List<BarData> bars = Arrays.asList(BarData.builder().name("Party").partyFighting(true).build(),
			BarData.builder().name("Idle").build());
		for (TrackMode mode : new TrackMode[]{TrackMode.HIT, TrackMode.ATTACKING_ME})
		{
			List<PlacedBar> placed = GroupAssigner.selectDefault(bars, true, mode, SortMode.MOST_RECENT, 10);
			assertEquals(1, placed.size());
			assertEquals("Party", placed.get(0).getBar().getName());
		}
	}
	private static GroupMember rule(MemberMatch match, String text)
	{
		GroupMember member = new GroupMember();
		member.setMatch(match);
		member.setName(text);
		return member;
	}

	@Test
	public void bossAndOtherRulesSplitOpponents()
	{
		HpGroup bosses = group("bosses");
		bosses.getMembers().add(rule(MemberMatch.ANY_BOSS, ""));
		HpGroup minions = group("minions");
		minions.getMembers().add(rule(MemberMatch.ANY_OTHER, ""));
		BarData boss = BarData.builder().key("b").name("Vorkath").boss(true).build();

		GroupAssigner.Result result = GroupAssigner.assign(Arrays.asList(boss, bar("Goblin", 1), bar("Cow", 2)),
			Arrays.asList(minions, bosses));

		assertEquals(Collections.singletonList("Vorkath"), names(result.byGroup.get("bosses")));
		assertEquals(2, result.byGroup.get("minions").size());
		assertTrue(result.unassigned.isEmpty());
	}

	@Test
	public void exactNameBeatsContainsBeatsCategory()
	{
		HpGroup general = group("general");
		general.getMembers().add(rule(MemberMatch.ANY_OTHER, ""));
		HpGroup crystals = group("crystals");
		crystals.getMembers().add(rule(MemberMatch.CONTAINS, "crystal"));
		HpGroup vasa = group("vasa", "Glowing crystal");

		GroupAssigner.Result result = GroupAssigner.assign(
			Arrays.asList(bar("Glowing crystal", 1), bar("Dark Crystal", 2), bar("Guard", 3)),
			Arrays.asList(general, crystals, vasa));

		assertEquals(Collections.singletonList("Glowing crystal"), names(result.byGroup.get("vasa")));
		assertEquals(Collections.singletonList("Dark Crystal"), names(result.byGroup.get("crystals")));
		assertEquals(Collections.singletonList("Guard"), names(result.byGroup.get("general")));
	}

	@Test
	public void emptyContainsMatchesNothing()
	{
		HpGroup group = group("g");
		group.getMembers().add(rule(MemberMatch.CONTAINS, "  "));
		GroupAssigner.Result result = GroupAssigner.assign(Collections.singletonList(bar("Guard", 1)),
			Collections.singletonList(group));
		assertEquals(1, result.unassigned.size());
	}

	@Test
	public void ruleMembersReserveRoomUpToMaxBars()
	{
		HpGroup group = group("g", "Vasa Nistirio");
		group.getMembers().add(rule(MemberMatch.CONTAINS, "crystal"));
		group.setMaxBars(4);
		List<GroupMember> slots = CustomGroupOverlay.slotMembers(group);
		assertEquals(4, slots.size());
		assertEquals("Vasa Nistirio", slots.get(0).getName());
		assertEquals("crystal", slots.get(3).getName());

		HpGroup named = group("n", "A", "B");
		assertEquals(2, CustomGroupOverlay.slotMembers(named).size());
	}
	@Test
	public void playersOnlyGoToAnyPlayer()
	{
		HpGroup minions = group("minions");
		minions.getMembers().add(rule(MemberMatch.ANY_OTHER, ""));
		HpGroup players = group("players");
		players.getMembers().add(rule(MemberMatch.ANY_PLAYER, ""));
		BarData player = BarData.builder().key("p").name("Zezima").player(true).build();

		GroupAssigner.Result result = GroupAssigner.assign(Arrays.asList(player, bar("Goblin", 1)),
			Arrays.asList(minions, players));

		assertEquals(Collections.singletonList("Zezima"), names(result.byGroup.get("players")));
		assertEquals(Collections.singletonList("Goblin"), names(result.byGroup.get("minions")));
	}

	@Test
	public void eachGroupKeepsBarsForItsOwnTime()
	{
		// 5 s is 9 ticks, 30 s is 50 ticks
		HpGroup quick = group("quick", "Goblin");
		quick.setKeepBarsSeconds(5);
		HpGroup slow = group("slow", "Guard");
		slow.setKeepBarsSeconds(30);
		BarData goblin = BarData.builder().name("Goblin").lastEngagedTick(100).build();
		BarData guard = BarData.builder().name("Guard").lastEngagedTick(100).build();
		BarData nearbyGoblin = BarData.builder().name("Goblin").lastEngagedTick(0).nearby(true).build();

		GroupAssigner.Result fresh = GroupAssigner.assign(Arrays.asList(goblin, guard), Arrays.asList(quick, slow), 109);
		assertEquals(1, fresh.byGroup.get("quick").size());

		GroupAssigner.Result later = GroupAssigner.assign(Arrays.asList(goblin, guard, nearbyGoblin),
			Arrays.asList(quick, slow), 120);
		// The old goblin is gone and doesn't fall back to the default group; the nearby one stays
		assertEquals(1, later.byGroup.get("quick").size());
		assertTrue(later.byGroup.get("quick").get(0).getBar().isNearby());
		assertEquals(1, later.byGroup.get("slow").size());
		assertTrue(later.unassigned.isEmpty());
	}

	@Test
	public void secondsBecomeTicks()
	{
		assertEquals(9, GroupAssigner.secondsToTicks(5));
		assertEquals(2, GroupAssigner.secondsToTicks(1));
		assertEquals(100, GroupAssigner.secondsToTicks(60));
	}
}
