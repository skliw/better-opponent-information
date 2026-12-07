package com.betteropponentinfo;

import java.util.ArrayDeque;
import java.util.Deque;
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
	/** A queued hit that never shows a hitsplat is dropped after this many ticks; every projectile lands well before. */
	static final int TIMEOUT_TICKS = 20;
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
		final int rawDamage;
		/** Damage still to land, after the multiplier. */
		int remaining;
		int landed;
		int lastLandTick = -1;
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

	// Each opponent's attacks still to land, oldest first: one per XP drop, so a fast weapon's next attack is kept
	// while the one before it is still landing
	private final Map<Object, Deque<Entry>> entries = new HashMap<>();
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
		return damageFromXp(hitpointsXp, 1);
	}

	/**
	 * @return damage worked out from a Hitpoints XP gain on an opponent with this bonus XP multiplier, rounded once
	 * (rounding before dividing by the multiplier can be a point out)
	 */
	static int damageFromXp(int hitpointsXp, double multiplier)
	{
		return (int) Math.round(hitpointsXp / HP_XP_PER_DAMAGE / multiplier);
	}

	/**
	 * Queue an attack on an opponent.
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
		Entry entry = new Entry(npcId, tick, rawDamage, damage);
		entries.computeIfAbsent(key, k -> new ArrayDeque<>()).addLast(entry);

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
	 * One of the player's hitsplats landed. It counts against the oldest attack that still has damage to land, so a
	 * multi-hit attack counts down, and the next attack waits for its own hitsplats.
	 */
	void onHitsplat(Object key, int amount, int tick)
	{
		Deque<Entry> queue = entries.get(key);
		if (queue != null && !queue.isEmpty())
		{
			Entry target = queue.peekFirst();
			for (Entry entry : queue)
			{
				if (entry.remaining > 0)
				{
					target = entry;
					break;
				}
			}
			land(target, amount, tick);
			return;
		}

		if (tick != earlyLandingTick)
		{
			earlyLandings.clear();
			earlyLandingTick = tick;
		}
		earlyLandings.merge(key, amount, Integer::sum);
		// Another target was hit while these were queued (AoE, bounces): they can't be trusted for learning
		for (Deque<Entry> others : entries.values())
		{
			for (Entry other : others)
			{
				other.clean = false;
			}
		}
	}

	private static void land(Entry entry, int amount, int tick)
	{
		entry.remaining -= amount;
		entry.landed += amount;
		entry.lastLandTick = tick;
	}

	/**
	 * Drop attacks that have landed (a tick after their last hitsplat, so multi-hit attacks finish) or timed out.
	 * Later attacks on the same opponent stay until their own hitsplats land.
	 */
	void onTick(int tick)
	{
		for (Iterator<Deque<Entry>> queues = entries.values().iterator(); queues.hasNext(); )
		{
			Deque<Entry> queue = queues.next();
			for (Iterator<Entry> it = queue.iterator(); it.hasNext(); )
			{
				Entry entry = it.next();
				if (entry.lastLandTick >= 0 && tick > entry.lastLandTick)
				{
					it.remove();
					if (entry.clean && entry.npcId >= 0 && entry.landed >= MIN_LEARN_DAMAGE)
					{
						learner.learn(entry.npcId, entry.rawDamage, entry.landed);
					}
				}
				else if (tick - entry.queuedTick > TIMEOUT_TICKS)
				{
					it.remove();
				}
			}
			if (queue.isEmpty())
			{
				queues.remove();
			}
		}
	}

	/**
	 * @return damage queued on this opponent that hasn't landed yet
	 */
	int get(Object key)
	{
		Deque<Entry> queue = entries.get(key);
		if (queue == null)
		{
			return 0;
		}
		int total = 0;
		for (Entry entry : queue)
		{
			total += Math.max(0, entry.remaining);
		}
		return total;
	}

	/**
	 * Calls back with every opponent that has damage still to land, and how much.
	 */
	void forEach(java.util.function.BiConsumer<Object, Integer> action)
	{
		for (Object key : entries.keySet())
		{
			int damage = get(key);
			if (damage > 0)
			{
				action.accept(key, damage);
			}
		}
	}

	/**
	 * Forget the attacks queued on this tick, on every opponent: they turned out to be an area attack, whose one XP
	 * drop covers every target hit.
	 *
	 * @return true if any were removed
	 */
	boolean removeQueuedAt(int tick)
	{
		boolean removed = false;
		for (java.util.Iterator<Deque<Entry>> it = entries.values().iterator(); it.hasNext(); )
		{
			Deque<Entry> queue = it.next();
			removed |= queue.removeIf(entry -> entry.queuedTick == tick);
			if (queue.isEmpty())
			{
				it.remove();
			}
		}
		return removed;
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
