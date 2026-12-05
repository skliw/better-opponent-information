package com.betteropponentinfo;

import com.google.common.base.Strings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ParamID;
import net.runelite.client.game.NPCManager;
import net.runelite.client.util.Text;

/**
 * Turns tracked opponents and the game's boss bar into bars, then filters and orders them for a group.
 * Accessed only from the client thread.
 */
@Singleton
class BarDataBuilder
{
	private static final String BOSS_KEY_PREFIX = "boss:";

	private final OpponentTracker tracker;
	private final BossBar bossBar;
	private final NPCManager npcManager;

	@Inject
	BarDataBuilder(OpponentTracker tracker, BossBar bossBar, NPCManager npcManager)
	{
		this.tracker = tracker;
		this.bossBar = bossBar;
		this.npcManager = npcManager;
	}

	/**
	 * A bar for the game's boss bar, if showing, and for every tracked opponent ready to show, unfiltered and unordered.
	 */
	List<BarData> buildAll()
	{
		List<BarData> bars = new ArrayList<>();

		boolean bossShowing = bossBar.isShowing();
		if (bossShowing)
		{
			bars.add(buildBossBar());
		}

		for (TrackedOpponent opponent : tracker.getOpponents())
		{
			if (!opponent.isShowable())
			{
				continue;
			}
			if (bossShowing && bossBar.isBoss(opponent.getActor()))
			{
				// Already covered by the boss bar, with exact hitpoints
				continue;
			}
			bars.add(buildOpponentBar(opponent));
		}

		return bars;
	}

	private BarData buildBossBar()
	{
		String name = "";
		int level = 0;
		NPCComposition composition = bossBar.getComposition();
		if (composition != null)
		{
			name = displayName(composition);
			level = composition.getCombatLevel();
		}
		if (name.isEmpty())
		{
			name = Text.removeTags(bossBar.getNameText());
		}

		// Look up the actual NPC, if tracked, for target / engaged / first-fought info
		boolean target = false;
		boolean engaged = false;
		int firstTick = tracker.getTickCount();
		for (TrackedOpponent opponent : tracker.getOpponents())
		{
			NPC npc = opponent.getActor();
			if (bossBar.isBoss(npc))
			{
				target |= tracker.isCurrentTarget(npc);
				engaged |= opponent.isHitByMe();
				firstTick = Math.min(firstTick, opponent.getFirstTick());
			}
		}

		return BarData.builder()
			.key(BOSS_KEY_PREFIX + bossBar.getNpcId())
			.name(name)
			.combatLevel(level)
			.currentHp(bossBar.getCurrentHp())
			.maxHp(bossBar.getMaxHp())
			.hitpointsKnown(true)
			.boss(true)
			.target(target)
			.engaged(engaged)
			.firstTick(firstTick)
			.lastEngagedTick(tracker.getTickCount())
			.extraCurrent(bossBar.isExtraBarShowing() ? bossBar.getExtraCurrent() : 0)
			.extraMax(bossBar.isExtraBarShowing() ? bossBar.getExtraMax() : 0)
			.build();
	}

	private BarData buildOpponentBar(TrackedOpponent opponent)
	{
		NPC npc = opponent.getActor();
		Integer knownMax = npcManager.getHealth(npc.getId());
		boolean known = knownMax != null && knownMax > 0;

		int current;
		int max;
		if (npc.isDead())
		{
			current = 0;
			max = known ? knownMax : 1;
		}
		else if (!opponent.hasHealthSample())
		{
			// The game hasn't shown its health bar yet, so it hasn't taken damage: full health
			max = known ? knownMax : 1;
			current = max;
		}
		else if (known)
		{
			max = knownMax;
			current = HealthMath.estimateHealth(opponent.getLastRatio(), opponent.getLastScale(), max);
		}
		else
		{
			// Max HP unknown: show the game's ratio, which only gives a percentage
			max = opponent.getLastScale();
			current = opponent.getLastRatio();
		}

		return BarData.builder()
			.key(npc)
			.name(displayName(npc))
			.combatLevel(npc.getCombatLevel())
			.currentHp(current)
			.maxHp(max)
			.hitpointsKnown(known)
			.boss(false)
			.target(tracker.isCurrentTarget(npc))
			.engaged(opponent.isHitByMe())
			.attackingMe(tracker.isAttackingMe(opponent))
			.firstTick(opponent.getFirstTick())
			.lastEngagedTick(opponent.getLastEngagedTick())
			.build();
	}

	static String displayName(NPC npc)
	{
		NPCComposition composition = npc.getTransformedComposition();
		if (composition != null)
		{
			return displayName(composition);
		}
		return Text.removeTags(Strings.nullToEmpty(npc.getName()));
	}

	/**
	 * Some NPCs have a longer name for health bars, such as raid bosses.
	 */
	static String displayName(NPCComposition composition)
	{
		String longName = composition.getStringValue(ParamID.NPC_HP_NAME);
		if (!Strings.isNullOrEmpty(longName))
		{
			return longName;
		}
		return Text.removeTags(Strings.nullToEmpty(composition.getName()));
	}

	static Comparator<BarData> comparator(SortMode mode)
	{
		// Newest first breaks ties, so bars don't swap places every tick
		Comparator<BarData> newest = Comparator.comparingInt(BarData::getFirstTick).reversed();
		switch (mode)
		{
			case BOSSES_FIRST:
				return Comparator.comparing(BarData::isBoss).reversed()
					.thenComparing(Comparator.comparing(BarData::isTarget).reversed())
					.thenComparing(newest);
			case CURRENT_TARGET_FIRST:
				return Comparator.comparing(BarData::isTarget).reversed().thenComparing(newest);
			case LOWEST_HP:
				return Comparator.comparingDouble(BarData::fraction).thenComparing(newest);
			case HIGHEST_HP:
				return Comparator.comparingDouble(BarData::fraction).reversed().thenComparing(newest);
			default:
				return newest;
		}
	}
}
