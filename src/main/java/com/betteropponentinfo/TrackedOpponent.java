package com.betteropponentinfo;

import lombok.Getter;
import net.runelite.api.NPC;

/**
 * Something the player is fighting, and what is known about its health.
 */
@Getter
class TrackedOpponent
{
	private final NPC actor;
	/** Tick this opponent was first tracked, used for "most recent" ordering. */
	private final int firstTick;
	/** Last tick the player and this opponent were engaged. */
	private int lastEngagedTick;
	/** True once the player has landed a hitsplat on it. */
	private boolean hitByMe;
	/** True once an attack has happened between the player and this NPC, so its bar can show. */
	private boolean attacked;
	// Last overhead health bar seen; the game hides it a few seconds after each hit
	private int lastRatio = -1;
	private int lastScale = -1;

	TrackedOpponent(NPC actor, int tick)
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

	/**
	 * @return true once the bar should show: after an attack, or once the game has shown its health bar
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
			lastScale = scale;
			lastRatio = ratio;
		}
	}

	boolean hasHealthSample()
	{
		return lastScale > 0;
	}
}
