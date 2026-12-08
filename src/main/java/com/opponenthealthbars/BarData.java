package com.opponenthealthbars;

import java.awt.Color;
import java.util.Collections;
import java.util.List;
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
	/** The NPC's ID, for NPC lists; 0 for players. */
	int npcId;
	String name;
	int combatLevel;
	int currentHp;
	int maxHp;
	/** False when only a percentage is known. */
	boolean hitpointsKnown;
	/** The max HP is worked out from the hits it has taken, so the numbers are close but not exact. */
	boolean hitpointsEstimated;
	/** On the game's boss bar. */
	boolean boss;
	/** Another player (PvP). */
	boolean player;
	/** The player's current target. */
	boolean target;
	/** The player has hit this opponent. */
	boolean engaged;
	/** A party member is fighting this opponent. */
	boolean partyFighting;
	/** This opponent is attacking the player. Never set for bosses (the hub does not allow boss focus info). */
	boolean attackingMe;
	/** Tick this opponent was first fought. */
	int firstTick;
	/** Last tick the player and this opponent were engaged. */
	int lastEngagedTick;
	/** When the opponent died, in milliseconds; 0 while alive. */
	long diedAt;
	/** The game's extra boss bar (such as a charge bar); 0 max when there is none. */
	int extraCurrent;
	int extraMax;
	/** A colour the game gives this opponent's health, such as blue for a shield; null for the usual colour. */
	Color specialHealthColor;
	/** A colour the game gives the extra bar; null for the usual colour. */
	Color specialExtraColor;
	/** Dividers the game draws on the boss bar, as ascending fractions. */
	@Builder.Default
	float[] gameMarkers = Breakpoints.NONE;
	/** Damage the player has dealt that hasn't landed yet. */
	int queuedDamage;
	/** Party members' damage that hasn't landed yet, one part per member. */
	@Builder.Default
	List<QueuedPart> partyQueued = Collections.emptyList();

	/**
	 * One party member's queued damage. The slot picks their colour.
	 */
	@Value
	static class QueuedPart
	{
		int damage;
		int slot;
	}

	double fraction()
	{
		return maxHp > 0 ? Math.max(0, Math.min(1, currentHp / (double) maxHp)) : 0;
	}

	/**
	 * @return the share of the bar that queued damage will take off, never more than the health left. Zero when the max HP
	 * isn't known, since the damage can't be measured against it
	 */
	double queuedFraction()
	{
		if (!hitpointsKnown || maxHp <= 0 || queuedDamage <= 0)
		{
			return 0;
		}
		return Math.min(fraction(), queuedDamage / (double) maxHp);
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
