package com.betteropponentinfo;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class HealthMathTest
{
	@Test
	public void exactWhenMaxHealthFitsInScale()
	{
		// Server: ratio = 1 + (30 - 1) * health / maxHealth
		int max = 25;
		int scale = 30;
		for (int health = 1; health <= max; health++)
		{
			int ratio = 1 + (scale - 1) * health / max;
			assertEquals(health, HealthMath.estimateHealth(ratio, scale, max));
		}
	}

	@Test
	public void deadIsZero()
	{
		assertEquals(0, HealthMath.estimateHealth(0, 30, 500));
	}

	@Test
	public void fullHealth()
	{
		assertEquals(500, HealthMath.estimateHealth(30, 30, 500));
	}

	@Test
	public void estimateStaysWithinRange()
	{
		int max = 1000;
		int scale = 30;
		for (int health = 1; health <= max; health++)
		{
			int ratio = 1 + (scale - 1) * health / max;
			int estimate = HealthMath.estimateHealth(ratio, scale, max);
			// One step of the bar is about max / (scale - 1) hitpoints
			assertEquals(health, estimate, max / (scale - 1) + 1);
		}
	}
}
