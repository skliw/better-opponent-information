package com.betteropponentinfo;

/**
 * Converts the overhead health bar ratio back to hitpoints.
 */
final class HealthMath
{
	private HealthMath()
	{
	}

	/**
	 * Estimates current hitpoints from the overhead health bar.
	 * <p>
	 * The server computes {@code ratio = 1 + (scale - 1) * health / maxHealth} when health is above 0, and 0
	 * otherwise. This reverses it, and is exact when {@code maxHealth <= scale}. Same approach as RuneLite's
	 * built-in Opponent Information plugin.
	 */
	static int estimateHealth(int ratio, int scale, int maxHealth)
	{
		if (ratio <= 0 || scale <= 0 || maxHealth <= 0)
		{
			return 0;
		}

		int min = 1;
		int max;
		if (scale > 1)
		{
			if (ratio > 1)
			{
				min = (maxHealth * (ratio - 1) + scale - 2) / (scale - 1);
			}
			max = Math.min(maxHealth, (maxHealth * ratio - 1) / (scale - 1));
		}
		else
		{
			// A scale of 1 only tells us the opponent is alive
			max = maxHealth;
		}
		return Math.max(1, (min + max + 1) / 2);
	}
}
