package com.opponenthealthbars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends each bar to the enabled custom group whose member matches it most specifically (see {@link MemberMatch}), and picks what the default group shows from the
 * rest.
 */
final class GroupAssigner
{
	// One bar: the boss, else the current target, else whatever was fought most recently
	static final Comparator<BarData> SINGLE_BAR_ORDER = Comparator.comparing(BarData::isBoss).reversed()
		.thenComparing(Comparator.comparing(BarData::isTarget).reversed())
		.thenComparing(Comparator.comparingInt(BarData::getLastEngagedTick).reversed());

	private GroupAssigner()
	{
	}

	static final class Result
	{
		final Map<String, List<PlacedBar>> byGroup = new HashMap<>();
		final List<BarData> unassigned = new ArrayList<>();
	}

	private static final class Slot
	{
		final HpGroup group;
		final int memberIndex;

		Slot(HpGroup group, int memberIndex)
		{
			this.group = group;
			this.memberIndex = memberIndex;
		}
	}

	/**
	 * Members of enabled groups, split into exact names (looked up directly) and rules (checked in order).
	 */
	static final class Index
	{
		final Map<String, Slot> names = new HashMap<>();
		final List<Slot> rules = new ArrayList<>();

		/**
		 * @return the group that would take this bar, or null for the Default group
		 */
		HpGroup findGroup(BarData bar)
		{
			Slot slot = find(bar);
			return slot != null ? slot.group : null;
		}

		Slot find(BarData bar)
		{
			String name = bar.getName() == null ? "" : bar.getName();
			Slot slot = names.get(Breakpoints.normalizeName(name));
			if (slot != null)
			{
				return slot;
			}
			for (Slot rule : rules)
			{
				GroupMember member = rule.group.getMembers().get(rule.memberIndex);
				if (member.getMatch().matches(member.getName(), name, bar.isBoss(), bar.isPlayer()))
				{
					return rule;
				}
			}
			return null;
		}
	}

	static Index index(List<HpGroup> groups)
	{
		Index index = new Index();
		for (HpGroup group : groups)
		{
			if (!group.isEnabled())
			{
				continue;
			}
			List<GroupMember> members = group.getMembers();
			for (int i = 0; i < members.size(); i++)
			{
				GroupMember member = members.get(i);
				if (member.getMatch() == MemberMatch.NAME)
				{
					String name = Breakpoints.normalizeName(member.getName());
					if (!name.isEmpty())
					{
						index.names.putIfAbsent(name, new Slot(group, i));
					}
				}
				else if (!member.getMatch().isUsesText() || !Breakpoints.normalizeName(member.getName()).isEmpty())
				{
					index.rules.add(new Slot(group, i));
				}
			}
		}
		// Most specific rules first; the sort is stable, so group and member order is kept within a tier
		index.rules.sort(Comparator.comparingInt(s -> s.group.getMembers().get(s.memberIndex).getMatch().getTier()));
		return index;
	}

	/**
	 * @return true if an enabled group has a "show while nearby" member that takes an NPC with this name
	 */
	static boolean showsNearby(List<HpGroup> groups, String npcName)
	{
		for (HpGroup group : groups)
		{
			if (!group.isEnabled())
			{
				continue;
			}
			for (GroupMember member : group.getMembers())
			{
				if (member.isShowNearby() && member.getMatch().isUsesText()
					&& member.getMatch().matches(member.getName(), npcName, false, false))
				{
					return true;
				}
			}
		}
		return false;
	}

	static Result assign(List<BarData> bars, List<HpGroup> groups)
	{
		return assign(bars, groups, -1);
	}

	/**
	 * @param tick the current game tick, to drop bars older than their group's "keep bars" time; -1 keeps all.
	 * Unassigned bars aren't filtered here: the default group has its own time.
	 */
	static Result assign(List<BarData> bars, List<HpGroup> groups, int tick)
	{
		Result result = new Result();
		Index index = index(groups);

		for (BarData bar : bars)
		{
			Slot slot = index.find(bar);
			if (slot == null)
			{
				result.unassigned.add(bar);
				continue;
			}
			if (tick >= 0 && !isRecent(bar, slot.group.getKeepBarsSeconds(), tick))
			{
				// Stays out of the default group too: it belongs to this group, which has let it go
				continue;
			}
			GroupMember member = slot.group.getMembers().get(slot.memberIndex);
			result.byGroup.computeIfAbsent(slot.group.getId(), id -> new ArrayList<>())
				.add(new PlacedBar(bar, member, slot.memberIndex));
		}

		for (HpGroup group : groups)
		{
			List<PlacedBar> placed = result.byGroup.get(group.getId());
			if (placed == null)
			{
				continue;
			}
			// Member order first, then the group's sort for several bars of the same member
			Comparator<BarData> within = BarDataBuilder.comparator(group.getSortMode());
			placed.sort(Comparator.comparingInt(PlacedBar::getMemberIndex)
				.thenComparing(PlacedBar::getBar, within));
			if (placed.size() > group.getMaxBars())
			{
				result.byGroup.put(group.getId(), new ArrayList<>(placed.subList(0, group.getMaxBars())));
			}
		}
		return result;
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
	 * @return true if the bar was fought within the keep time, or is shown while nearby
	 */
	static boolean isRecent(BarData bar, int keepSeconds, int tick)
	{
		return bar.isNearby() || tick - bar.getLastEngagedTick() <= secondsToTicks(keepSeconds);
	}

	/**
	 * Picks and orders the default group's bars.
	 */
	static List<PlacedBar> selectDefault(List<BarData> bars, boolean multi, TrackMode trackMode, SortMode sortMode, int maxBars)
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

		int limit;
		if (multi)
		{
			chosen.sort(BarDataBuilder.comparator(sortMode));
			limit = maxBars;
		}
		else
		{
			chosen.sort(SINGLE_BAR_ORDER);
			limit = 1;
		}

		List<PlacedBar> placed = new ArrayList<>();
		for (int i = 0; i < chosen.size() && i < limit; i++)
		{
			placed.add(new PlacedBar(chosen.get(i), null, 0));
		}
		return placed;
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
