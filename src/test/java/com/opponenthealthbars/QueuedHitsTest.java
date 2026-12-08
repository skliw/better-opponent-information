package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class QueuedHitsTest
{
	private final List<int[]> learned = new ArrayList<>();
	private final QueuedHits hits = new QueuedHits((id, fromXp, landed) -> learned.add(new int[]{id, fromXp, landed}));

	@Test
	public void damageFromXp()
	{
		assertEquals(30, QueuedHits.damageFromXp(40));
		assertEquals(1, QueuedHits.damageFromXp(1));
		assertEquals(15, QueuedHits.damageFromXp(20));
	}

	@Test
	public void queuedUntilItLands()
	{
		hits.add("goblin", 1, 20, 20, 1);
		assertEquals(20, hits.get("goblin"));
		hits.onTick(2);
		assertEquals(20, hits.get("goblin"));

		hits.onHitsplat("goblin", 20, 3);
		assertEquals(0, hits.get("goblin"));
		hits.onTick(4);
		assertEquals(0, hits.get("goblin"));
		assertEquals(1, learned.size());
		assertEquals(20, learned.get(0)[2]);
	}

	@Test
	public void areaAttacksAreDroppedByTick()
	{
		hits.add("goblin", 1, 20, 20, 5);
		hits.add("guard", 2, 10, 10, 4);
		assertTrue(hits.removeQueuedAt(5));
		assertEquals(0, hits.get("goblin"));
		assertEquals(10, hits.get("guard"));
		assertFalse(hits.removeQueuedAt(5));
	}

	@Test
	public void multiHitAttacksCountDown()
	{
		hits.add("vorkath", 2, 45, 45, 1);
		hits.onHitsplat("vorkath", 20, 2);
		assertEquals(25, hits.get("vorkath"));
		hits.onHitsplat("vorkath", 15, 2);
		assertEquals(10, hits.get("vorkath"));
		// Whatever is left is cleared the tick after the last hitsplat
		hits.onTick(3);
		assertEquals(0, hits.get("vorkath"));
	}

	@Test
	public void nextAttackWaitsForItsOwnHitsplat()
	{
		// A fast weapon: the second attack is queued in the tick the first one lands
		hits.add("vorkath", 2, 30, 30, 1);
		hits.onHitsplat("vorkath", 30, 3);
		hits.add("vorkath", 2, 25, 25, 3);
		assertEquals(25, hits.get("vorkath"));
		hits.onTick(4);
		assertEquals(25, hits.get("vorkath"));
		hits.onTick(5);
		assertEquals(25, hits.get("vorkath"));
		hits.onHitsplat("vorkath", 25, 5);
		assertEquals(0, hits.get("vorkath"));
		hits.onTick(6);
		assertEquals(2, learned.size());
	}

	@Test
	public void twoAttacksInFlightLandInOrder()
	{
		hits.add("zulrah", 7, 20, 20, 1);
		hits.add("zulrah", 7, 15, 15, 2);
		assertEquals(35, hits.get("zulrah"));
		hits.onHitsplat("zulrah", 20, 3);
		assertEquals(15, hits.get("zulrah"));
		hits.onTick(4);
		assertEquals(15, hits.get("zulrah"));
		hits.onHitsplat("zulrah", 15, 4);
		assertEquals(0, hits.get("zulrah"));
	}

	@Test
	public void hitsplatBeforeXpInTheSameTick()
	{
		hits.onHitsplat("cow", 8, 5);
		hits.add("cow", 3, 8, 8, 5);
		assertEquals(0, hits.get("cow"));
	}

	@Test
	public void timesOut()
	{
		hits.add("guard", 4, 10, 10, 1);
		hits.onTick(1 + QueuedHits.TIMEOUT_TICKS);
		assertEquals(10, hits.get("guard"));
		hits.onTick(2 + QueuedHits.TIMEOUT_TICKS);
		assertEquals(0, hits.get("guard"));
		assertTrue(learned.isEmpty());
	}

	@Test
	public void otherTargetsHitStopLearning()
	{
		hits.add("crystal", 5, 30, 30, 1);
		hits.onHitsplat("other", 10, 2);
		hits.onHitsplat("crystal", 30, 2);
		hits.onTick(3);
		assertTrue(learned.isEmpty());
	}

	@Test
	public void smallAndPlayerHitsDontTeach()
	{
		hits.add("imp", 6, 5, 5, 1);
		hits.onHitsplat("imp", 5, 2);
		hits.add("player", -1, 30, 30, 1);
		hits.onHitsplat("player", 30, 2);
		hits.onTick(3);
		assertTrue(learned.isEmpty());
	}

	@Test
	public void multipliers()
	{
		assertEquals(1.25, XpMultipliers.sample(25, 20), 1e-9);
		assertEquals(1.0, XpMultipliers.sample(19, 20), 1e-9);
		assertTrue(Double.isNaN(XpMultipliers.sample(10, 20)));
		assertEquals(1.275, XpMultipliers.snap(1.27), 1e-9);
		assertEquals(1.0, XpMultipliers.snap(0.99), 1e-9);
	}

	@Test
	public void showsNearbyOnlyForNamedMembersWithTheOption()
	{
		HpGroup group = new HpGroup();
		GroupMember named = new GroupMember();
		named.setName("Inert guardian");
		named.setShowNearby(true);
		GroupMember rule = new GroupMember();
		rule.setMatch(MemberMatch.ANY_OTHER);
		rule.setShowNearby(true);
		group.getMembers().add(named);
		group.getMembers().add(rule);
		List<HpGroup> groups = java.util.Collections.singletonList(group);

		assertTrue(GroupAssigner.showsNearby(groups, "inert guardian"));
		assertTrue(!GroupAssigner.showsNearby(groups, "Goblin"));
		group.setEnabled(false);
		assertTrue(!GroupAssigner.showsNearby(groups, "inert guardian"));
	}
}
