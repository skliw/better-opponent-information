package com.betteropponentinfo;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Damage the player has dealt but that hasn't landed yet, per opponent. A hit is queued when its XP drop arrives
 * and taken off as the player's hitsplats land.
 * <p>
 * Plain logic with no game types, so it can be tested; keys are whatever identifies an opponent.
 */
class QueuedHits
{
	/** Hitpoints XP per point of damage is 4/3. */
	static final double HP_XP_PER_DAMAGE = 4 / 3.0;
	/** A queued hit that never lands (missed tick, despawn) is dropped after this many ticks. */
	static final int TIMEOUT_TICKS = 10;
	/** Hits smaller than this aren't used to learn XP multipliers: rounding would throw the ratio off. */
	static final int MIN_LEARN_DAMAGE = 12;

	/** Told about each clean hit, to learn the opponent's bonus XP multiplier. */
	interface Learner
	{
		void learn(int npcId, int damageFromXp, int damageLanded);
	}

	private static final class Entry
	{
		final int npcId;
		final int queuedTick;
		/** Damage worked out from XP, before the bonus XP multiplier. */
		int rawDamage;
		/** Damage still to land, after the multiplier. */
		int remaining;
		int landed;
		int lastLandTick = -1;
		int drops = 1;
		/** False once something makes this hit unusable for learning, such as other targets being hit. */
		boolean clean = true;

		Entry(int npcId, int tick, int rawDamage, int damage)
		{
			this.npcId = npcId;
			this.queuedTick = tick;
			this.rawDamage = rawDamage;
			this.remaining = damage;
		}
	}

	private final Map<Object, Entry> entries = new HashMap<>();
	// Hitsplats that landed with no queued hit yet; the XP drop can arrive just after the hitsplat in the same tick
	private final Map<Object, Integer> earlyLandings = new HashMap<>();
	private int earlyLandingTick = -1;
	private final Learner learner;

	QueuedHits(Learner learner)
	{
		this.learner = learner;
	}

	/**
	 * @return damage worked out from a Hitpoints XP gain, before any bonus XP multiplier
	 */
	static int damageFromXp(int hitpointsXp)
	{
		return (int) Math.round(hitpointsXp / HP_XP_PER_DAMAGE);
	}

	/**
	 * Queue a hit on an opponent.
	 *
	 * @param npcId the NPC's ID for learning its multiplier, or -1 to never learn from it (players)
	 * @param rawDamage damage worked out from XP, before the multiplier
	 * @param damage the damage expected to land
	 */
	void add(Object key, int npcId, int rawDamage, int damage, int tick)
	{
		if (damage <= 0)
		{
			return;
		}
		Entry entry = entries.get(key);
		if (entry == null)
		{
			entry = new Entry(npcId, tick, rawDamage, damage);
			entries.put(key, entry);
		}
		else
		{
			entry.rawDamage += rawDamage;
			entry.remaining += damage;
			entry.drops++;
		}

		if (tick == earlyLandingTick)
		{
			Integer early = earlyLandings.remove(key);
			if (early != null)
			{
				land(entry, early, tick);
			}
		}
	}

	/**
	 * One of the player's hitsplats landed.
	 */
	void onHitsplat(Object key, int amount, int tick)
	{
		Entry entry = entries.get(key);
		if (entry != null)
		{
			land(entry, amount, tick);
			return;
		}

		if (tick != earlyLandingTick)
		{
			earlyLandings.clear();
			earlyLandingTick = tick;
		}
		earlyLandings.merge(key, amount, Integer::sum);
		// Another target was hit while these were queued (AoE, bounces): they can't be trusted for learning
		for (Entry other : entries.values())
		{
			other.clean = false;
		}
	}

	private static void land(Entry entry, int amount, int tick)
	{
		entry.remaining -= amount;
		entry.landed += amount;
		entry.lastLandTick = tick;
	}

	/**
	 * Drop hits that have landed (a tick after their last hitsplat, so multi-hit attacks finish) or timed out.
	 */
	void onTick(int tick)
	{
		for (Iterator<Entry> it = entries.values().iterator(); it.hasNext(); )
		{
			Entry entry = it.next();
			if (entry.lastLandTick >= 0 && tick > entry.lastLandTick)
			{
				it.remove();
				if (entry.clean && entry.drops == 1 && entry.npcId >= 0 && entry.landed >= MIN_LEARN_DAMAGE)
				{
					learner.learn(entry.npcId, entry.rawDamage, entry.landed);
				}
			}
			else if (tick - entry.queuedTick > TIMEOUT_TICKS)
			{
				it.remove();
			}
		}
	}

	/**
	 * @return damage queued on this opponent that hasn't landed yet
	 */
	int get(Object key)
	{
		Entry entry = entries.get(key);
		return entry != null ? Math.max(0, entry.remaining) : 0;
	}

	/**
	 * Calls back with every opponent that has damage still to land, and how much.
	 */
	void forEach(java.util.function.BiConsumer<Object, Integer> action)
	{
		for (Map.Entry<Object, Entry> entry : entries.entrySet())
		{
			if (entry.getValue().remaining > 0)
			{
				action.accept(entry.getKey(), entry.getValue().remaining);
			}
		}
	}

	void remove(Object key)
	{
		entries.remove(key);
	}

	void clear()
	{
		entries.clear();
		earlyLandings.clear();
	}
}
