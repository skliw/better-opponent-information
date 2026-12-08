package com.opponenthealthbars;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import net.runelite.api.gameval.NpcID;
import org.junit.Test;

public class SpecialBarsTest
{
	@Test
	public void specialBarsHaveTheirColours()
	{
		assertEquals(SpecialBars.HEAT, SpecialBars.color(NpcID.TFA_SMORK));
		assertEquals(SpecialBars.SHIELD, SpecialBars.color(NpcID.DOM_BOSS_SHIELDED));
		assertEquals(SpecialBars.SHIELD, SpecialBars.color(NpcID.DT2_ANCIENT_GUARDIAN_SHIELD));
		assertEquals(SpecialBars.ICE, SpecialBars.color(NpcID.RAIDS_ICEDEMON_NONCOMBAT));
		assertEquals(SpecialBars.SHIELD, SpecialBars.color(NpcID.TFA_GUARDIAN));
		assertNull(SpecialBars.color(NpcID.TFA_GUARDIAN_UNSHIELDED));
		assertNull(SpecialBars.color(NpcID.RAIDS_ICEDEMON_COMBAT));
	}

	@Test
	public void metersAreNotHitpoints()
	{
		assertTrue(SpecialBars.isMeter(NpcID.RAIDS_ICEDEMON_NONCOMBAT));
		assertTrue(SpecialBars.isMeter(NpcID.DT2_ANCIENT_GUARDIAN_SHIELD));
		assertTrue(SpecialBars.isMeter(NpcID.TFA_DAGONHAI_LEADER));
		assertTrue(SpecialBars.isMeter(NpcID.TFA_EZEKIEL_SWORD));
		assertFalse(SpecialBars.isMeter(NpcID.TFA_SMORK));
		assertTrue(SpecialBars.isCharge(NpcID.TFA_EZEKIEL_SWORD));
		assertFalse(SpecialBars.isCharge(NpcID.TFA_GUARDIAN));
	}

	@Test
	public void nightmareTotemsGetChargeBars()
	{
		for (int id : new int[]{NpcID.NIGHTMARE_TOTEM_1_READY, NpcID.NIGHTMARE_TOTEM_4_CHARGED})
		{
			assertTrue(SpecialBars.isFightable(id));
			assertTrue(SpecialBars.isMeter(id));
			assertTrue(SpecialBars.isCharge(id));
			assertEquals(SpecialBars.CHARGE, SpecialBars.color(id));
		}
		assertFalse(SpecialBars.isFightable(NpcID.NIGHTMARE_TOTEM_1_DORMANT));
		assertFalse(SpecialBars.isFightable(NpcID.TFA_EZEKIEL));
	}

	@Test
	public void ezekielsSwordsFillAt120()
	{
		assertEquals(Integer.valueOf(120), SpecialBars.fullCharge(NpcID.TFA_EZEKIEL_SWORD));
		assertNull(SpecialBars.fullCharge(NpcID.TFA_EZEKIEL));
		// Matches the game's bar: 12 charge showed as 7/70
		assertEquals(7, 12 * 69 / 120 + 1);
	}

	@Test
	public void archiveBossBarsNeedingSpecialHandling()
	{
		assertArrayEquals(new int[]{NpcID.TFA_BORK, NpcID.TFA_SMORK},
			SpecialBars.splitBossBar(NpcID.TFA_BORK_SMORK_HP_UI_HANDLER));
		assertNull(SpecialBars.splitBossBar(NpcID.TFA_EZEKIEL));
		// Ritual Stability goes on the whole trio's bars, shielded or not, and on no one else's
		for (int id : new int[]{NpcID.TFA_DAGONHAI_LEADER, NpcID.TFA_DAGONHAI_LEADER_UNSHIELDED,
			NpcID.TFA_DAGONHAI_MINION_1, NpcID.TFA_DAGONHAI_MINION_1_UNSHIELDED, NpcID.TFA_DAGONHAI_MINION_2,
			NpcID.TFA_DAGONHAI_MINION_2_UNSHIELDED})
		{
			assertTrue(SpecialBars.sharedSecondBar(NpcID.TFA_DAGONHAI_FOCUS).contains(id));
		}
		assertFalse(SpecialBars.sharedSecondBar(NpcID.TFA_DAGONHAI_FOCUS).contains(NpcID.TFA_DAGONHAI_FOCUS));
		assertNull(SpecialBars.sharedSecondBar(NpcID.TFA_EZEKIEL));
		assertEquals(NpcID.TFA_OCELLUS_P2, SpecialBars.bossOf(NpcID.TFA_OCELLUS_P2_SWORD_HITBOX));
		assertEquals(-1, SpecialBars.bossOf(NpcID.TFA_OCELLUS_P2));
		assertEquals(NpcID.TFA_OCELLUS_P2_SWORD_HITBOX, SpecialBars.partOf(NpcID.TFA_OCELLUS_P2));
		assertEquals(-1, SpecialBars.partOf(NpcID.TFA_EZEKIEL));
	}
}
