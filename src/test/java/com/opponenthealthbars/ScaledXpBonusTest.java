package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import net.runelite.api.gameval.NpcID;
import org.junit.Test;

public class ScaledXpBonusTest
{
	@Test
	public void playersGiveBonusXpByCombatLevel()
	{
		assertEquals(1.0, ScaledXpBonus.playerModifier(3), 1e-9);
		assertEquals(1.05, ScaledXpBonus.playerModifier(40), 1e-9);
		assertEquals(1.125, ScaledXpBonus.playerModifier(126), 1e-9);
	}

	@Test
	public void theatreBonusXpFollowsPartySize()
	{
		assertEquals(1.7, ScaledXpBonus.tobModifier(NpcID.TOB_BLOAT, 2), 1e-9);
		assertEquals(1.775, ScaledXpBonus.tobModifier(NpcID.TOB_BLOAT, 4), 1e-9);
		assertEquals(1.85, ScaledXpBonus.tobModifier(NpcID.TOB_BLOAT, 5), 1e-9);
		assertEquals(1.575, ScaledXpBonus.tobModifier(NpcID.VERZIK_PHASE3, 5), 1e-9);
	}

	@Test
	public void soloChambersMatchesTheWiki()
	{
		// The wiki gives solo Tekton 35% bonus XP
		assertEquals(1.35, ScaledXpBonus.coxModifier(NpcID.RAIDS_TEKTON_FIGHTING_STANDARD, false, 1, 1), 1e-9);
		assertEquals(1.0, ScaledXpBonus.coxModifier(NpcID.OLM_HEAD, true, 10, 10), 1e-9);
		assertTrue(ScaledXpBonus.coxModifier(NpcID.RAIDS_TEKTON_FIGHTING_STANDARD, true, 5, 5) > 1.35);
		assertNull(ScaledXpBonus.coxModifier(NpcID.GODWARS_SARADOMIN_AVATAR, false, 1, 1));
	}

	@Test
	public void tombsHpFollowsTheFormulas()
	{
		// Solo, raid level 0, path level 0: Akkha has 400 HP
		assertEquals(Integer.valueOf(400), ScaledXpBonus.toaHp(NpcID.AKKHA_MELEE, 0, 1, 0));
		// Raid level 300 in a team of 2 at path level 2: round(40 * 2.2 * 1.13 * 1.9) * 10
		assertEquals(Integer.valueOf(1890), ScaledXpBonus.toaHp(NpcID.AKKHA_MELEE, 300, 2, 2));
		assertNull(ScaledXpBonus.toaHp(NpcID.GODWARS_SARADOMIN_AVATAR, 0, 1, 0));
	}

	@Test
	public void archiveHpFollowsPartySize()
	{
		assertEquals(2450, ScaledXpBonus.tfaHp(2450, 1));
		assertEquals(2450, ScaledXpBonus.tfaHp(2450, 2));
		assertEquals(3550, ScaledXpBonus.tfaHp(2450, 3));
	}

	@Test
	public void coversOnlyScalingNpcs()
	{
		assertTrue(ScaledXpBonus.covers(NpcID.TOB_BLOAT_HARD));
		assertTrue(ScaledXpBonus.covers(NpcID.DOM_BOSS));
		assertFalse(ScaledXpBonus.covers(NpcID.GODWARS_SARADOMIN_AVATAR));
		assertTrue(ScaledXpBonus.knowsMaxHp(NpcID.TFA_MOIA));
		assertFalse(ScaledXpBonus.knowsMaxHp(NpcID.TOB_BLOAT));
	}

	@Test
	public void damageIsRoundedOnce()
	{
		// A 50 on Bloat in a team of 5 gives 123 Hitpoints XP
		assertEquals(50, QueuedHits.damageFromXp(123, 1.85));
		assertEquals(92, QueuedHits.damageFromXp(123));
	}
}
