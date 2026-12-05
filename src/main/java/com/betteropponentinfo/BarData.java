package com.betteropponentinfo;

import lombok.Builder;
import lombok.Value;

/**
 * Everything needed to draw one opponent's bar, rebuilt every client tick.
 */
@Value
@Builder(toBuilder = true)
class BarData
{
	/** Identifies the opponent, stable across ticks. */
	Object key;
	String name;
	int combatLevel;
	int currentHp;
	int maxHp;
	/** False when only a percentage is known. */
	boolean hitpointsKnown;
	/** On the game's boss bar. */
	boolean boss;
	/** The player's current target. */
	boolean target;
	/** The player has hit this opponent. */
	boolean engaged;
	/** This opponent is attacking the player. Never set for bosses (the hub does not allow boss focus info). */
	boolean attackingMe;
	/** Tick this opponent was first fought. */
	int firstTick;
	/** Last tick the player and this opponent were engaged. */
	int lastEngagedTick;
	/** The game's extra boss bar (such as a charge bar); 0 max when there is none. */
	int extraCurrent;
	int extraMax;

	double fraction()
	{
		return maxHp > 0 ? Math.max(0, Math.min(1, currentHp / (double) maxHp)) : 0;
	}

	boolean hasExtraBar()
	{
		return extraMax > 0;
	}

	double extraFraction()
	{
		return extraMax > 0 ? Math.max(0, Math.min(1, extraCurrent / (double) extraMax)) : 0;
	}
}
