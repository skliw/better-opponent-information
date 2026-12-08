package com.opponenthealthbars;

import com.google.common.base.Strings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ParamID;
import net.runelite.api.Player;
import net.runelite.client.hiscore.HiscoreEndpoint;
import net.runelite.client.hiscore.HiscoreManager;
import net.runelite.client.hiscore.HiscoreResult;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.Skill;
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
	private final NpcHitpoints hitpoints;
	private final Client client;
	private final HiscoreManager hiscoreManager;
	private final OpponentHealthBarsConfig config;
	private final QueuedDamageTracker queuedDamage;
	private final PartyQueuedDamage partyQueuedDamage;

	// Hitpoints levels looked up on the hiscores, by player name
	private final Map<String, Integer> playerHitpoints = new HashMap<>();

	@Inject
	BarDataBuilder(OpponentTracker tracker, BossBar bossBar, NpcHitpoints hitpoints, Client client,
		HiscoreManager hiscoreManager, OpponentHealthBarsConfig config, QueuedDamageTracker queuedDamage, PartyQueuedDamage partyQueuedDamage)
	{
		this.partyQueuedDamage = partyQueuedDamage;
		this.queuedDamage = queuedDamage;
		this.client = client;
		this.hiscoreManager = hiscoreManager;
		this.config = config;
		this.tracker = tracker;
		this.bossBar = bossBar;
		this.hitpoints = hitpoints;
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
			Actor actor = opponent.getActor();
			if (actor instanceof Player)
			{
				bars.add(buildPlayerBar(opponent, (Player) actor));
				continue;
			}
			if (bossShowing && bossBar.isBoss((NPC) actor))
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
		int queued = 0;
		List<BarData.QueuedPart> partyQueued = new ArrayList<>();
		int firstTick = tracker.getTickCount();
		for (TrackedOpponent opponent : tracker.getOpponents())
		{
			if (!(opponent.getActor() instanceof NPC))
			{
				continue;
			}
			NPC npc = (NPC) opponent.getActor();
			if (bossBar.isBoss(npc))
			{
				target |= tracker.isCurrentTarget(npc);
				engaged |= opponent.isHitByMe();
				queued += queuedDamage.getQueued(npc);
				partyQueued.addAll(partyQueuedDamage.partsFor(npc));
				firstTick = Math.min(firstTick, opponent.getFirstTick());
			}
		}

		return BarData.builder()
			.key(BOSS_KEY_PREFIX + bossBar.getNpcId())
			.npcId(bossBar.getNpcId())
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
			.queuedDamage(queued)
			.partyQueued(partyQueued)
			.build();
	}

	private BarData buildOpponentBar(TrackedOpponent opponent)
	{
		NPC npc = (NPC) opponent.getActor();
		Integer knownMax = hitpoints.maxHp(npc);
		boolean known = knownMax != null && knownMax > 0;

		int current;
		int max;
		if (opponent.checkDead(System.currentTimeMillis()))
		{
			current = 0;
			max = known ? knownMax : 1;
		}
		else if (known && hitpoints.tobCurrentHp(npc, knownMax) >= 0)
		{
			// A Theatre of Blood boss: its HUD gives the health to a tenth of a percent
			max = knownMax;
			current = hitpoints.tobCurrentHp(npc, knownMax);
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
		else if (hitpoints.tobPermille(npc) >= 0)
		{
			// Max HP unknown, but the Theatre of Blood's HUD gives the percentage to a tenth
			max = 1000;
			current = hitpoints.tobPermille(npc);
		}
		else
		{
			// Max HP unknown: show the game's ratio, which only gives a percentage
			max = opponent.getLastScale();
			current = opponent.getLastRatio();
		}
		// Hitsplats the game's health bar doesn't show yet; the Theatre's HUD is already up to date
		if (known && opponent.getDiedAt() == 0 && hitpoints.tobCurrentHp(npc, knownMax) < 0)
		{
			current = Math.min(max, Math.max(0, current - queuedDamage.getLanded(npc)));
		}

		return BarData.builder()
			.key(npc)
			.diedAt(opponent.getDiedAt())
			.npcId(npc.getId())
			.name(displayName(npc))
			.combatLevel(npc.getCombatLevel())
			.currentHp(current)
			.maxHp(max)
			.hitpointsKnown(known)
			.boss(KnownBosses.isBoss(npc))
			.target(tracker.isCurrentTarget(npc))
			.partyFighting(opponent.isPartyFighting())
			.engaged(opponent.isHitByMe())
			// Never for bosses: that would show who the boss is focusing
			.attackingMe(!KnownBosses.isBoss(npc) && tracker.isAttackingMe(opponent))
			.queuedDamage(queuedDamage.getQueued(opponent.getActor()))
			.partyQueued(partyQueuedDamage.partsFor(npc))
			.firstTick(opponent.getFirstTick())
			.nearby(opponent.isNearby())
			.lastEngagedTick(opponent.getLastEngagedTick())
			.build();
	}

	/**
	 * A bar for an NPC's nameplate. Uses the boss bar's exact HP when it is the boss, else the game's overhead health
	 * bar as last seen.
	 *
	 * @param ratio the last health ratio seen, or -1 if the game never showed its health bar
	 * @param scale the matching health scale
	 * @param dead true once the NPC has died; its bar then stays empty, whatever the game shows next
	 */
	BarData buildNameplate(NPC npc, int ratio, int scale, boolean dead)
	{
		BarData built = buildNameplateAlive(npc, ratio, scale);
		return dead ? built.toBuilder().currentHp(0).queuedDamage(0).partyQueued(java.util.Collections.emptyList()).build() : built;
	}

	private BarData buildNameplateAlive(NPC npc, int ratio, int scale)
	{
		TrackedOpponent opponent = tracker.get(npc);
		BarData.BarDataBuilder bar = BarData.builder()
			.key(npc)
			.npcId(npc.getId())
			.name(displayName(npc))
			.combatLevel(npc.getCombatLevel())
			.boss(KnownBosses.isBoss(npc))
			.target(tracker.isCurrentTarget(npc))
			.engaged(opponent != null && opponent.isHitByMe())
			.queuedDamage(queuedDamage.getQueued(npc))
			.partyQueued(partyQueuedDamage.partsFor(npc));

		if (bossBar.isShowing() && bossBar.isBoss(npc))
		{
			return bar.currentHp(bossBar.getCurrentHp())
				.maxHp(bossBar.getMaxHp())
				.hitpointsKnown(true)
				.boss(true)
				.build();
		}

		Integer knownMax = hitpoints.maxHp(npc);
		boolean known = knownMax != null && knownMax > 0;
		int current;
		int max;
		if (npc.isDead())
		{
			max = known ? knownMax : 1;
			current = 0;
		}
		else if (known && hitpoints.tobCurrentHp(npc, knownMax) >= 0)
		{
			max = knownMax;
			current = hitpoints.tobCurrentHp(npc, knownMax);
		}
		else if (scale <= 0 || ratio < 0)
		{
			max = known ? knownMax : 1;
			current = max;
		}
		else if (known)
		{
			max = knownMax;
			current = HealthMath.estimateHealth(ratio, scale, max);
		}
		else if (hitpoints.tobPermille(npc) >= 0)
		{
			max = 1000;
			current = hitpoints.tobPermille(npc);
		}
		else
		{
			max = scale;
			current = ratio;
		}
		if (known && !npc.isDead() && hitpoints.tobCurrentHp(npc, knownMax) < 0)
		{
			current = Math.min(max, Math.max(0, current - queuedDamage.getLanded(npc)));
		}
		return bar.currentHp(current).maxHp(max).hitpointsKnown(known).build();
	}

	private BarData buildPlayerBar(TrackedOpponent opponent, Player player)
	{
		String name = playerName(player);
		Integer knownMax = config.lookupPlayerHp() ? lookUpHitpoints(name) : null;
		boolean known = knownMax != null && knownMax > 0;

		int current;
		int max;
		if (opponent.checkDead(System.currentTimeMillis()))
		{
			current = 0;
			max = known ? knownMax : 1;
		}
		else if (!opponent.hasHealthSample())
		{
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
			max = opponent.getLastScale();
			current = opponent.getLastRatio();
		}
		if (known && opponent.getDiedAt() == 0)
		{
			current = Math.min(max, Math.max(0, current - queuedDamage.getLanded(player)));
		}

		return BarData.builder()
			.key(player)
			.diedAt(opponent.getDiedAt())
			.name(name)
			.combatLevel(player.getCombatLevel())
			.currentHp(current)
			.maxHp(max)
			.hitpointsKnown(known)
			.player(true)
			.target(tracker.isCurrentTarget(player))
			.engaged(opponent.isHitByMe())
			.attackingMe(tracker.isAttackingMe(opponent))
			.queuedDamage(queuedDamage.getQueued(opponent.getActor()))
			.firstTick(opponent.getFirstTick())
			.lastEngagedTick(opponent.getLastEngagedTick())
			.build();
	}

	/**
	 * @return the player's Hitpoints level from the hiscores, or null while it is being looked up or if they aren't
	 * on the hiscores. RuneLite's hiscore client looks it up in the background and caches it.
	 */
	private Integer lookUpHitpoints(String name)
	{
		Integer cached = playerHitpoints.get(name);
		if (cached != null)
		{
			return cached;
		}
		HiscoreResult result = hiscoreManager.lookupAsync(name, HiscoreEndpoint.fromWorldTypes(client.getWorldType()));
		if (result == null)
		{
			return null;
		}
		Skill hitpoints = result.getSkill(HiscoreSkill.HITPOINTS);
		int level = hitpoints != null ? hitpoints.getLevel() : 0;
		if (level > 0)
		{
			if (playerHitpoints.size() > 500)
			{
				playerHitpoints.clear();
			}
			playerHitpoints.put(name, level);
			return level;
		}
		return null;
	}

	static String playerName(Player player)
	{
		return Text.removeTags(Strings.nullToEmpty(player.getName())).replace(' ', ' ');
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
