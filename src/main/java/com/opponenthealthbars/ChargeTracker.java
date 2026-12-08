package com.opponenthealthbars;

import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.client.game.NPCManager;

/**
 * Charge bars that fill as NPCs are hit, such as Ezekiel's animated swords: each hit charges the sword by its damage.
 * The game draws the charge on a second overhead bar that RuneLite can't read until the sword swings, so the charge is
 * added up from hitsplats instead, against the sword's full charge.
 * <p>
 * The full charge comes from RuneLite's hitpoints for the NPC where it has them. Otherwise it is learned the first time
 * the game's charge bar can be read: {@code ratio = floor(charge * (scale - 1) / full) + 1} narrows the full charge to a
 * range, as for {@link MaxHpEstimator}. What was learned holds for every NPC of that kind for the session.
 */
@Slf4j
@Singleton
class ChargeTracker
{
	/**
	 * The range of full charge that agrees with the readings so far.
	 */
	static final class Range
	{
		int low = 1;
		int high = MaxHpEstimator.MAX_HP;

		/**
		 * @return false if no full charge agrees with every reading any more
		 */
		boolean observe(int charge, int ratio, int scale)
		{
			if (scale <= 1 || ratio <= 0 || charge <= 0)
			{
				return true;
			}
			// ratio - 1 <= charge * (scale - 1) / full < ratio
			low = Math.max(low, (int) ((long) charge * (scale - 1) / ratio) + 1);
			if (ratio > 1)
			{
				high = Math.min(high, (int) ((long) charge * (scale - 1) / (ratio - 1)));
			}
			return low <= high;
		}

		Integer estimate()
		{
			return high >= MaxHpEstimator.MAX_HP ? null : (low + high + 1) / 2;
		}
	}

	private final NPCManager npcManager;
	// Charge dealt to each NPC so far
	private final Map<NPC, Integer> charge = new HashMap<>();
	// Full charge learned for each kind of NPC
	private final Map<Integer, Range> learned = new HashMap<>();
	// The game's last charge bar reading for each NPC, or -1 once it has started to empty and no longer shows the charge
	private final Map<NPC, Integer> lastRatio = new HashMap<>();

	@Inject
	ChargeTracker(NPCManager npcManager)
	{
		this.npcManager = npcManager;
	}

	void onHitsplat(NPC npc, int amount, int hitsplatType)
	{
		if (!SpecialBars.isCharge(npc.getId()))
		{
			return;
		}
		if (amount > 0 && hitsplatType != HitsplatID.HEAL)
		{
			charge.merge(npc, amount, Integer::sum);
		}
		log.debug("Charge hit: {} (id {}) type {} amount {}, charged {} of {}", npc.getName(), npc.getId(), hitsplatType,
			amount, charge.getOrDefault(npc, 0), fullCharge(npc));
	}

	/**
	 * The game's charge bar is showing: learn the full charge from it.
	 */
	void onGameTick(Iterable<TrackedOpponent> opponents)
	{
		for (TrackedOpponent opponent : opponents)
		{
			if (!(opponent.getActor() instanceof NPC) || !SpecialBars.isCharge(((NPC) opponent.getActor()).getId()))
			{
				continue;
			}
			NPC npc = (NPC) opponent.getActor();
			int dealt = charge.getOrDefault(npc, 0);
			int ratio = npc.getHealthRatio();
			if (dealt <= 0 || ratio <= 0 || known(npc) != null)
			{
				continue;
			}
			int previous = lastRatio.getOrDefault(npc, 0);
			if (previous < 0 || ratio < previous)
			{
				// Emptying as the sword attacks: the bar no longer matches the charge dealt
				lastRatio.put(npc, -1);
				continue;
			}
			lastRatio.put(npc, ratio);
			Range range = learned.computeIfAbsent(npc.getId(), id -> new Range());
			Integer before = range.estimate();
			if (!range.observe(dealt, ratio, npc.getHealthScale()))
			{
				// The readings disagree (a hit was missed, or the bar was something else): start again
				learned.remove(npc.getId());
			}
			else if (range.estimate() != null && !range.estimate().equals(before))
			{
				log.debug("Full charge estimate: {} (id {}) ~{} (between {} and {})", npc.getName(), npc.getId(),
					range.estimate(), range.low, range.high);
			}
		}
	}

	/**
	 * @return how charged the NPC is, from 0 to 1, or -1 if its full charge isn't known yet
	 */
	double fraction(NPC npc)
	{
		Integer full = fullCharge(npc);
		if (full == null || full <= 0)
		{
			return -1;
		}
		return Math.min(1, charge.getOrDefault(npc, 0) / (double) full);
	}

	private Integer fullCharge(NPC npc)
	{
		Integer fromRuneLite = known(npc);
		if (fromRuneLite != null)
		{
			return fromRuneLite;
		}
		// What the game's bar has shown this session beats the built-in figure, which a game update can change
		Range range = learned.get(npc.getId());
		Integer estimate = range != null ? range.estimate() : null;
		return estimate != null ? estimate : SpecialBars.fullCharge(npc.getId());
	}

	private Integer known(NPC npc)
	{
		Integer health = npcManager.getHealth(npc.getId());
		return health != null && health > 0 ? health : null;
	}

	void onDespawn(NPC npc)
	{
		charge.remove(npc);
		lastRatio.remove(npc);
	}

	void clear()
	{
		charge.clear();
		lastRatio.clear();
	}
}
