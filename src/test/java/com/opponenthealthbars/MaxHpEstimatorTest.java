package com.opponenthealthbars;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MaxHpEstimatorTest
{
	/** The game's health bar for the given health. */
	private static int ratio(int hp, int max, int scale)
	{
		return hp <= 0 ? 0 : hp * (scale - 1) / max + 1;
	}

	/**
	 * Hit an NPC of the given max HP with the given hits, reading the bar after each, and check the range always holds
	 * the real max HP.
	 */
	private static MaxHpEstimator.Range fight(int max, int scale, int... hits)
	{
		MaxHpEstimator.Range range = new MaxHpEstimator.Range();
		for (int hit : hits)
		{
			range.damage += hit;
			assertTrue(range.observe(ratio(max - range.damage, max, scale), scale));
			assertTrue("range " + range.low + "-" + range.high + " lost " + max, range.low <= max && max <= range.high);
		}
		return range;
	}

	@Test
	public void narrowsToTheRealMaxHp()
	{
		for (int max : new int[]{17, 40, 85, 150, 255, 600})
		{
			int hit = Math.max(1, max / 9);
			MaxHpEstimator.Range range = fight(max, 30, hit, hit, hit, hit, hit);
			Integer estimate = range.estimate();
			assertNotNull("no estimate for " + max, estimate);
			assertTrue(max + " estimated as " + estimate, Math.abs(estimate - max) <= Math.max(1, max * MaxHpEstimator.TOLERANCE));
		}
	}

	@Test
	public void waitsUntilTheRangeIsTight()
	{
		// One small hit on a big NPC barely moves the bar
		MaxHpEstimator.Range range = fight(500, 30, 3);
		assertNull(range.estimate());
	}

	@Test
	public void aKillPinsTheMaxHp()
	{
		MaxHpEstimator.Range range = fight(62, 30, 20, 20);
		range.damage += 22;
		assertTrue(range.observe(0, 30));
		assertTrue(range.high <= 62 && range.low <= 62);
	}

	@Test
	public void noticesWhenItWasntAtFullHealth()
	{
		// 10 damage left three quarters, then 1 more left nearly full: no max HP fits both
		MaxHpEstimator.Range range = new MaxHpEstimator.Range();
		range.damage = 10;
		assertTrue(range.observe(22, 30));
		range.damage = 11;
		assertFalse(range.observe(29, 30));
	}

	@Test
	public void fullBarAfterDamageIsInconsistent()
	{
		MaxHpEstimator.Range range = new MaxHpEstimator.Range();
		range.damage = 5;
		assertFalse(range.observe(30, 30));
	}
}
