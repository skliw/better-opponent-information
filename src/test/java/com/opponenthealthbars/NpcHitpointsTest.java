package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class NpcHitpointsTest
{
	@Test
	public void theatreBossesScaleWithPartySize()
	{
		// The Maiden of Sugadinti: 3500 in a team of 5
		assertEquals(3500, NpcHitpoints.scaleTob(3500, 5));
		assertEquals(3062, NpcHitpoints.scaleTob(3500, 4));
		assertEquals(2625, NpcHitpoints.scaleTob(3500, 3));
		assertEquals(2625, NpcHitpoints.scaleTob(3500, 1));
		// Xarpus: 5080 in a team of 5
		assertEquals(4445, NpcHitpoints.scaleTob(5080, 4));
		assertEquals(3810, NpcHitpoints.scaleTob(5080, 2));
	}

	@Test
	public void entryModeNpcsAreRecognised()
	{
		assertTrue(NpcHitpoints.isTobEntry(10814));
		assertTrue(NpcHitpoints.isTobEntry(10820));
		assertTrue(NpcHitpoints.isTobEntry(10780));
		assertFalse(NpcHitpoints.isTobEntry(8360));
		assertFalse(NpcHitpoints.isTobEntry(10822));
		assertFalse(NpcHitpoints.isTobEntry(10813));
	}
}
