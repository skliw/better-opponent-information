package com.opponenthealthbars;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.NPC;

/**
 * Something the player is fighting (an NPC, or a player in PvP), and what is known about its health.
 */
@Slf4j
@Getter
class TrackedOpponent
{
	private final Actor actor;
	/** Tick this opponent was first tracked, used for "most recent" ordering. */
	private final int firstTick;
	/** Last tick the player and this opponent were engaged. */
	private int lastEngagedTick;
	/** True once the player has landed a hitsplat on it. */
	private boolean hitByMe;
	/** True once an attack has happened between the player and this opponent, so its bar can show. */
	private boolean attacked;
	/** True once the player has been part of this fight; false for an opponent tracked only because a party member is fighting it. */
	private boolean mine;
	/** A party member is fighting it (only tracked when "Party's opponents" is on). */
	private boolean partyFighting;
	// Last overhead health bar seen; the game hides it a few seconds after each hit
	private int lastRatio = -1;
	private int lastScale = -1;
	// When this opponent was first seen dead, in milliseconds; 0 while alive. Once dead it stays dead.
	private long diedAt;

	TrackedOpponent(Actor actor, int tick)
	{
		this.actor = actor;
		this.firstTick = tick;
		this.lastEngagedTick = tick;
	}

	void engage(int tick)
	{
		lastEngagedTick = tick;
	}

	void markHitByMe()
	{
		hitByMe = true;
	}

	void markAttacked()
	{
		attacked = true;
	}

	void markMine()
	{
		mine = true;
	}

	void markPartyFighting()
	{
		partyFighting = true;
	}

	/**
	 * @return true once the bar should show: after an attack, once the game has shown its health bar
	 */
	boolean isShowable()
	{
		return attacked || hasHealthSample();
	}

	/**
	 * Remember the overhead health bar if the game is currently showing it.
	 */
	void sampleHealth()
	{
		int scale = actor.getHealthScale();
		int ratio = actor.getHealthRatio();
		if (scale > 0 && ratio >= 0)
		{
			if (log.isDebugEnabled() && (scale != lastScale || ratio != lastRatio) && actor instanceof NPC)
			{
				log.debug("Overhead bar: {} (id {}) {}/{}", actor.getName(), ((NPC) actor).getId(), ratio, scale);
			}
			lastScale = scale;
			lastRatio = ratio;
			if (diedAt != 0 && ratio > 0 && !actor.isDead())
			{
				// It only sat at zero for a while, as some bosses do while stunned or between phases: it's still alive
				diedAt = 0;
			}
		}
	}

	/**
	 * Remember that this opponent has died, the first time it is seen dead: the game says so, or its health bar shows
	 * zero. It comes back to life if its health bar later shows more than zero.
	 *
	 * @return true if it has died
	 */
	boolean checkDead(long now)
	{
		return checkDead(now, true);
	}

	/**
	 * @param emptyMeansDead false for bars that can sit empty while the NPC is alive, such as a charge bar
	 */
	boolean checkDead(long now, boolean emptyMeansDead)
	{
		if (diedAt == 0 && (actor.isDead() || emptyMeansDead && lastScale > 0 && lastRatio == 0))
		{
			diedAt = now;
		}
		return diedAt != 0;
	}

	boolean hasHealthSample()
	{
		return lastScale > 0;
	}
}
