package com.betteropponentinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BarTextTest
{
	private static final BarData VASA = BarData.builder().name("Vasa Nistirio").combatLevel(202).engaged(true)
		.currentHp(250).maxHp(500).hitpointsKnown(true).build();

	@Test
	public void fieldTexts()
	{
		assertEquals("*", BarText.text(BarText.Field.MARKER, VASA, HpDisplay.BOTH));
		assertEquals("Vasa Nistirio", BarText.text(BarText.Field.NAME, VASA, HpDisplay.BOTH));
		assertEquals("(level-202)", BarText.text(BarText.Field.LEVEL, VASA, HpDisplay.BOTH));
		assertEquals("250 / 500 (50.0%)", BarText.text(BarText.Field.HP, VASA, HpDisplay.BOTH));
		assertEquals("", BarText.text(BarText.Field.MARKER, VASA.toBuilder().engaged(false).build(), HpDisplay.BOTH));
	}

	@Test
	public void separators()
	{
		assertEquals("", BarText.separator(null, BarText.Field.NAME));
		assertEquals("", BarText.separator(BarText.Field.MARKER, BarText.Field.NAME));
		assertEquals("", BarText.separator(BarText.Field.MARKER, BarText.Field.LEVEL));
		assertEquals(" ", BarText.separator(BarText.Field.NAME, BarText.Field.LEVEL));
		assertEquals("  ", BarText.separator(BarText.Field.LEVEL, BarText.Field.HP));
	}

	@Test
	public void hitpointsFormats()
	{
		assertEquals("250 / 500", BarText.hitpoints(HpDisplay.FLAT, 250, 500, true));
		assertEquals("50.0%", BarText.hitpoints(HpDisplay.PERCENTAGE, 250, 500, true));
		assertEquals("250 / 500 (50.0%)", BarText.hitpoints(HpDisplay.BOTH, 250, 500, true));
	}

	@Test
	public void unknownHitpointsShowPercentage()
	{
		assertEquals("50.0%", BarText.hitpoints(HpDisplay.FLAT, 15, 30, false));
	}

	@Test
	public void percentNeverRoundsToZeroOrFull()
	{
		assertEquals("0.1%", BarText.percent(1, 5000));
		assertEquals("99.9%", BarText.percent(4999, 5000));
		assertEquals("100.0%", BarText.percent(5000, 5000));
		assertEquals("0.0%", BarText.percent(0, 5000));
	}

	@Test
	public void rowFitting()
	{
		// left + gap + right
		assertTrue(BarTextPainter.fits(100, 40, 0, 40));
		assertFalse(BarTextPainter.fits(100, 50, 0, 50));
		// centre text must leave room for the sides
		assertTrue(BarTextPainter.fits(100, 10, 40, 10));
		assertFalse(BarTextPainter.fits(100, 30, 40, 0));
		assertTrue(BarTextPainter.fits(100, 0, 100, 0));
	}
}
