package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ChargeTrackerTest
{
	// The game's bar formula, as for health
	private static int ratio(int charge, int full, int scale)
	{
		return charge * (scale - 1) / full + 1;
	}

	@Test
	public void learnsTheFullChargeFromTheGamesBar()
	{
		ChargeTracker.Range range = new ChargeTracker.Range();
		assertNull(range.estimate());

		int full = 120;
		assertTrue(range.observe(45, ratio(45, full, 70), 70));
		assertTrue(range.observe(80, ratio(80, full, 70), 70));
		Integer estimate = range.estimate();
		assertTrue(range.low <= full && full <= range.high);
		assertEquals(full, (double) estimate, full * 0.05);
	}

	@Test
	public void ignoresEmptyReadings()
	{
		ChargeTracker.Range range = new ChargeTracker.Range();
		assertTrue(range.observe(0, 10, 70));
		assertTrue(range.observe(30, 0, 70));
		assertTrue(range.observe(30, 10, 1));
		assertNull(range.estimate());
	}

	@Test
	public void noticesReadingsThatDisagree()
	{
		ChargeTracker.Range range = new ChargeTracker.Range();
		// 50 charge reading as a full bar, then 60 as a near empty one: no full charge fits both
		assertTrue(range.observe(50, 70, 70));
		assertFalse(range.observe(60, 2, 70));
	}
}
