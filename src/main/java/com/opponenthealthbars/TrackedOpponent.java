package com.opponenthealthbars;

import lombok.Getter;
import net.runelite.api.Actor;

/**
 * Something the player is fighting (an NPC, or a player in PvP), and what is known about its health.
 */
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
	/** Named in a group as "show while nearby": shows without a fight and stays until it despawns. */
	private boolean nearby;
	/** True once an attack has happened between the player and this opponent, so its bar can show. */
	private boolean attacked;
	/** True once the player has been part of this fight; false for an opponent tracked only because a party member is fighting it. */
	private boolean mine;
	/** A party member is fighting it (only tracked when "Show what my party is fighting" is on). */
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

	void setNearby(boolean nearby)
	{
		this.nearby = nearby;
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
	 * @return true once the bar should show: after an attack, once the game has shown its health bar, or right away
	 * for an opponent shown while nearby
	 */
	boolean isShowable()
	{
		return nearby || attacked || hasHealthSample();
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
			lastScale = scale;
			lastRatio = ratio;
		}
	}

	/**
	 * Remember that this opponent has died, the first time it is seen dead: the game says so, or its health bar shows
	 * zero. Later health bar updates can't bring it back.
	 *
	 * @return true if it has died
	 */
	boolean checkDead(long now)
	{
		if (diedAt == 0 && (actor.isDead() || lastScale > 0 && lastRatio == 0))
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
