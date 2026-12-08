package com.opponenthealthbars;

import com.google.common.base.Strings;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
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
	// Charge bars only show a percentage, to a tenth
	private static final int CHARGE_SCALE = 1000;

	private final OpponentTracker tracker;
	private final BossBar bossBar;
	private final NpcHitpoints hitpoints;
	private final Client client;
	private final HiscoreManager hiscoreManager;
	private final OpponentHealthBarsConfig config;
	private final QueuedDamageTracker queuedDamage;
	private final PartyQueuedDamage partyQueuedDamage;
	private final MaxHpEstimator estimator;
	private final ChargeTracker chargeTracker;

	// Hitpoints levels looked up on the hiscores, by player name
	private final Map<String, Integer> playerHitpoints = new HashMap<>();

	@Inject
	BarDataBuilder(OpponentTracker tracker, BossBar bossBar, NpcHitpoints hitpoints, Client client,
		HiscoreManager hiscoreManager, OpponentHealthBarsConfig config, QueuedDamageTracker queuedDamage, PartyQueuedDamage partyQueuedDamage,
		MaxHpEstimator estimator, ChargeTracker chargeTracker)
	{
		this.estimator = estimator;
		this.chargeTracker = chargeTracker;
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
		int[] split = bossShowing ? SpecialBars.splitBossBar(bossBar.getNpcId()) : null;
		Set<Integer> shared = bossShowing ? SpecialBars.sharedSecondBar(bossBar.getNpcId()) : null;
		if (split != null)
		{
			addSplitBossBars(bars, split);
		}
		else if (bossShowing && shared == null)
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
			int id = ((NPC) actor).getId();
			if (split != null ? id == split[0] || id == split[1] : bossShowing && bossBar.isBoss((NPC) actor))
			{
				// Already covered by the boss bar, with exact hitpoints
				continue;
			}
			BarData bar = buildOpponentBar(opponent);
			if (shared != null && shared.contains(id))
			{
				bar = withSharedSecondBar(bar);
			}
			bars.add(bar);
		}

		return bars;
	}

	/**
	 * What the player is doing to the NPCs a bar stands for: whether one is the target, has been hit, queued damage on
	 * them, and when they were first fought.
	 */
	private static final class Engagement
	{
		boolean target;
		boolean engaged;
		int queued;
		int firstTick;
	}

	private Engagement engagement(Predicate<NPC> matches)
	{
		Engagement e = new Engagement();
		e.firstTick = tracker.getTickCount();
		for (TrackedOpponent opponent : tracker.getOpponents())
		{
			if (!(opponent.getActor() instanceof NPC))
			{
				continue;
			}
			NPC npc = (NPC) opponent.getActor();
			if (matches.test(npc))
			{
				e.target |= tracker.isCurrentTarget(npc);
				e.engaged |= opponent.isHitByMe();
				e.queued += queuedDamage.getQueued(npc);
				e.firstTick = Math.min(e.firstTick, opponent.getFirstTick());
			}
		}
		return e;
	}

	/**
	 * A bar from the game's boss bar, for the NPCs that match.
	 */
	private BarData.BarDataBuilder hudBar(int npcId, String name, int level, Predicate<NPC> matches)
	{
		Engagement e = engagement(matches);
		return BarData.builder()
			.key(BOSS_KEY_PREFIX + npcId)
			.npcId(npcId)
			.name(name)
			.combatLevel(level)
			.boss(true)
			.target(e.target)
			.engaged(e.engaged)
			.firstTick(e.firstTick)
			.lastEngagedTick(tracker.getTickCount())
			.queuedDamage(e.queued)
			// Party members' damage too, even before the player has joined in
			.partyQueued(partyQueuedDamage.partsFor(matches))
			.hitpointsKnown(true);
	}

	private BarData buildBossBar()
	{
		int id = bossBar.getNpcId();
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
			// The game's own name for the bar, for bars that stand for something other than one NPC
			name = Text.removeTags(bossBar.getNameText());
		}
		int part = SpecialBars.partOf(id);
		if (part != -1)
		{
			// Fought through a part, such as Ocellus's blade: named after the part
			NPCComposition partComposition = client.getNpcDefinition(part);
			String partName = partComposition != null ? displayName(partComposition) : "";
			if (!partName.isEmpty() && !"null".equalsIgnoreCase(partName))
			{
				name = partName;
			}
			else if (!Text.removeTags(bossBar.getNameText()).isEmpty())
			{
				name = Text.removeTags(bossBar.getNameText());
			}
		}

		boolean gameColors = config.gameColors();
		Color healthColor = null;
		if (gameColors)
		{
			healthColor = bossBar.getSpecialHealthColor();
			if (healthColor == null)
			{
				healthColor = SpecialBars.color(id);
			}
		}
		Color extraColor = gameColors ? bossBar.getSpecialExtraColor() : null;
		BarData.BarDataBuilder bar = hudBar(id, name, level, bossBar::isBoss)
			.gameMarkers(config.gameMarkers() ? bossBar.getMarkers() : Breakpoints.NONE);

		if (bossBar.getMaxHp() <= 0)
		{
			// Only a bar to charge (some phases): that bar is the whole bar, empty while nothing is charging
			boolean charging = bossBar.isExtraBarShowing();
			return bar.currentHp(charging ? bossBar.getExtraCurrent() : 0)
				.maxHp(Math.max(1, bossBar.getExtraMax()))
				.hitpointsEstimated(false)
				.gameMarkers(Breakpoints.NONE)
				.specialHealthColor(extraColor != null ? extraColor : config.extraBarColor())
				.queuedDamage(0)
				.partyQueued(Collections.emptyList())
				.build();
		}
		boolean extra = bossBar.isExtraBarShowing();
		return bar.currentHp(bossBar.getCurrentHp())
			.maxHp(bossBar.getMaxHp())
			.extraCurrent(extra ? bossBar.getExtraCurrent() : 0)
			.extraMax(extra ? bossBar.getExtraMax() : 0)
			.specialHealthColor(healthColor)
			.specialExtraColor(extraColor)
			.build();
	}

	/**
	 * Some encounters put two NPCs on the game's boss bar: one's health as the bar and the other's as the second bar.
	 * They get a bar each.
	 */
	private void addSplitBossBars(List<BarData> bars, int[] split)
	{
		boolean gameColors = config.gameColors();
		Color mainColor = gameColors ? bossBar.getSpecialHealthColor() : null;
		Color extraColor = gameColors ? bossBar.getSpecialExtraColor() : null;
		bars.add(splitBar(split[0], bossBar.getCurrentHp(), bossBar.getMaxHp(), mainColor));
		if (bossBar.isExtraBarShowing())
		{
			bars.add(splitBar(split[1], bossBar.getExtraCurrent(), bossBar.getExtraMax(), extraColor));
		}
	}

	private BarData splitBar(int npcId, int current, int max, Color color)
	{
		NPCComposition composition = client.getNpcDefinition(npcId);
		String name = composition != null ? displayName(composition) : "";
		int level = composition != null ? composition.getCombatLevel() : 0;
		return hudBar(npcId, name, level, npc -> npc.getId() == npcId)
			.currentHp(current)
			.maxHp(Math.max(1, max))
			.specialHealthColor(color != null ? color : config.gameColors() ? SpecialBars.color(npcId) : null)
			.build();
	}

	/**
	 * The boss bar's second bar on an NPC's bar, such as the Dagon'hai's Ritual Stability on the Elder and the Monks.
	 */
	private BarData withSharedSecondBar(BarData bar)
	{
		if (!bossBar.isExtraBarShowing())
		{
			return bar;
		}
		return bar.toBuilder()
			.extraCurrent(bossBar.getExtraCurrent())
			.extraMax(bossBar.getExtraMax())
			.specialExtraColor(config.gameColors() ? bossBar.getSpecialExtraColor() : null)
			.build();
	}

	private BarData buildOpponentBar(TrackedOpponent opponent)
	{
		NPC npc = (NPC) opponent.getActor();
		if (SpecialBars.isCharge(npc.getId()))
		{
			return buildChargeBar(opponent, npc);
		}
		// A bar measuring something else, such as ice, only gives a percentage
		Integer knownMax = SpecialBars.isMeter(npc.getId()) ? null : hitpoints.maxHp(npc);
		// No hitpoints from RuneLite: an estimate from the hits it has taken, once there is a good one
		boolean estimated = false;
		if (knownMax == null && !SpecialBars.isMeter(npc.getId()))
		{
			knownMax = estimator.maxHp(npc);
			estimated = knownMax != null;
		}
		boolean known = knownMax != null && knownMax > 0;

		int current;
		int max;
		// A bar measuring something else never means the NPC has died: the game even marks some, such as Ezekiel's
		// swords, as dead all along because they have no hitpoints
		if (!SpecialBars.isMeter(npc.getId()) && opponent.checkDead(System.currentTimeMillis(), true))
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
			.hitpointsEstimated(estimated)
			.specialHealthColor(specialColor(npc.getId()))
			.boss(KnownBosses.isBoss(npc))
			.target(tracker.isCurrentTarget(npc))
			.partyFighting(opponent.isPartyFighting())
			.engaged(opponent.isHitByMe())
			// Never for bosses: that would show who the boss is focusing
			.attackingMe(!KnownBosses.isBoss(npc) && tracker.isAttackingMe(opponent))
			.queuedDamage(queuedDamage.getQueued(opponent.getActor()))
			.partyQueued(partyQueuedDamage.partsFor(npc))
			.firstTick(opponent.getFirstTick())
			.lastEngagedTick(opponent.getLastEngagedTick())
			.build();
	}

	/**
	 * A bar that charges as the NPC is hit, such as Ezekiel's swords: the charge added up from hits, or the game's own
	 * charge bar once it shows, whichever is further along.
	 */
	private BarData buildChargeBar(TrackedOpponent opponent, NPC npc)
	{
		double own = chargeTracker.fraction(npc);
		double game = opponent.hasHealthSample() && opponent.getLastScale() > 0
			? opponent.getLastRatio() / (double) opponent.getLastScale() : 0;
		double fraction = Math.max(0, Math.max(own, game));
		return BarData.builder()
			.key(npc)
			.npcId(npc.getId())
			.name(displayName(npc))
			.combatLevel(npc.getCombatLevel())
			.currentHp((int) Math.round(fraction * CHARGE_SCALE))
			.maxHp(CHARGE_SCALE)
			.hitpointsKnown(false)
			.specialHealthColor(specialColor(npc.getId()))
			.boss(KnownBosses.isBoss(npc))
			.target(tracker.isCurrentTarget(npc))
			.partyFighting(opponent.isPartyFighting())
			.engaged(opponent.isHitByMe())
			.firstTick(opponent.getFirstTick())
			.lastEngagedTick(opponent.getLastEngagedTick())
			.build();
	}

	/**
	 * @return the colour the game gives this NPC's overhead bar, if it's a special one and game colours are on
	 */
	private Color specialColor(int npcId)
	{
		if (!config.gameColors())
		{
			return null;
		}
		Color color = SpecialBars.color(npcId);
		return color == null && SpecialBars.isCharge(npcId) ? config.extraBarColor() : color;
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
