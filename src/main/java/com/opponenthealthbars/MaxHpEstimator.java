package com.opponenthealthbars;

import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.gameval.VarbitID;

/**
 * Works out the max HP of NPCs that RuneLite has no hitpoints for, from the hitsplats they take and how far the game's
 * health bar drops.
 * <p>
 * The game draws an NPC's health bar as {@code ratio = floor(hp * (scale - 1) / max) + 1} (0 once dead). Starting from
 * full health, after {@code D} damage {@code hp = max - D}, so each sight of the bar narrows the max HP to a range.
 * Every hitsplat from anyone counts, and heals count back. When the ranges stop agreeing (it wasn't at full health
 * when first seen, or a hit didn't show), the NPC is started again from its next full health bar.
 * <p>
 * An estimate is learned per NPC, and shared with others of the same kind for the rest of the session (or the raid,
 * where hitpoints scale with the party).
 */
@Slf4j
@Singleton
class MaxHpEstimator
{
	/** An estimate is used once the range is this tight, as a share of the max HP. */
	static final double TOLERANCE = 0.1;
	/** Largest max HP considered. */
	static final int MAX_HP = 50_000;

	/**
	 * The range of max HP that agrees with everything seen so far, for one NPC.
	 */
	static final class Range
	{
		/** Damage taken since full health; heals count back. */
		int damage;
		int low = 1;
		int high = MAX_HP;
		/** The tick of the last hitsplat; the bar is read once it has settled. */
		int lastHitTick = -1;
		/** Damage and bar when last read, so a reading is only used once. */
		int readDamage = -1;
		int readRatio = -1;

		/**
		 * Narrow the range with one reading of the bar.
		 *
		 * @return false if no max HP agrees with every reading any more
		 */
		boolean observe(int ratio, int scale)
		{
			if (scale <= 1 || ratio < 0)
			{
				return true;
			}
			if (ratio == 0)
			{
				// Dead: no health left
				high = Math.min(high, damage);
			}
			else if (ratio >= scale)
			{
				// Full health: any damage seen didn't really land
				return damage <= 0;
			}
			else
			{
				// ratio - 1 <= (max - damage) * (scale - 1) / max < ratio
				low = Math.max(low, Math.max(damage + 1, ceilDiv((long) damage * (scale - 1), scale - ratio)));
				if (scale - 1 - ratio > 0)
				{
					high = Math.min(high, ceilDiv((long) damage * (scale - 1), scale - 1 - ratio) - 1);
				}
			}
			return low <= high;
		}

		/**
		 * @return the middle of the range once it's tight enough to trust, or null
		 */
		Integer estimate()
		{
			if (damage <= 0 || high >= MAX_HP || high - low > Math.max(1, low * TOLERANCE))
			{
				return null;
			}
			return (low + high + 1) / 2;
		}

		private static int ceilDiv(long a, long b)
		{
			return (int) ((a + b - 1) / b);
		}
	}

	private final Client client;
	private final Map<NPC, Range> ranges = new HashMap<>();
	// Estimates for each kind of NPC, for the ones met next
	private final Map<Integer, Integer> byId = new HashMap<>();
	private boolean inRaid;

	@Inject
	MaxHpEstimator(Client client)
	{
		this.client = client;
	}

	/**
	 * A hitsplat landed on an NPC RuneLite has no hitpoints for.
	 */
	void onHitsplat(NPC npc, int amount, boolean heal)
	{
		Range range = ranges.get(npc);
		if (range == null)
		{
			if (npc.getHealthRatio() >= 0 && npc.getHealthRatio() < npc.getHealthScale())
			{
				// Already hurt before we saw it, so it can't be measured from full; wait for it to heal
				return;
			}
			range = new Range();
			ranges.put(npc, range);
		}
		range.damage += heal ? -amount : amount;
		range.lastHitTick = client.getTickCount();
	}

	/**
	 * Read each NPC's bar once it has settled after its hitsplats.
	 */
	void onGameTick()
	{
		boolean raid = inScalingRaid();
		if (raid != inRaid)
		{
			// Hitpoints scale with the party in a raid, so what was learned outside doesn't hold inside, and back
			inRaid = raid;
			byId.clear();
		}

		int tick = client.getTickCount();
		ranges.entrySet().removeIf(entry ->
		{
			NPC npc = entry.getKey();
			Range range = entry.getValue();
			int ratio = npc.getHealthRatio();
			if (range.lastHitTick >= tick || ratio < 0 || (range.readDamage == range.damage && range.readRatio == ratio))
			{
				return false;
			}
			range.readDamage = range.damage;
			range.readRatio = ratio;
			if (!range.observe(ratio, npc.getHealthScale()))
			{
				// Something didn't add up: start again
				return true;
			}
			Integer estimate = range.estimate();
			if (estimate != null && !estimate.equals(byId.put(npc.getId(), estimate)))
			{
				log.debug("Max HP estimate: {} (id {}) ~{} (between {} and {}, from {} damage)", npc.getName(), npc.getId(),
					estimate, range.low, range.high, range.damage);
			}
			return false;
		});
	}

	/**
	 * @return the estimated max HP of this NPC, or null until there's a good one
	 */
	Integer maxHp(NPC npc)
	{
		Range range = ranges.get(npc);
		Integer own = range != null ? range.estimate() : null;
		return own != null ? own : byId.get(npc.getId());
	}

	void onDespawn(NPC npc)
	{
		ranges.remove(npc);
	}

	void clear()
	{
		ranges.clear();
		byId.clear();
	}

	private boolean inScalingRaid()
	{
		return client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) == 1
			|| client.getVarbitValue(VarbitID.TOA_CLIENT_PARTYSTATUS) >= 2;
	}
}
