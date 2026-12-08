package com.opponenthealthbars;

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
		BarData estimated = BarData.builder().currentHp(30).maxHp(60).hitpointsKnown(true).hitpointsEstimated(true).build();
		assertEquals("~30 / 60", BarText.text(BarText.Field.HP, estimated, HpDisplay.FLAT));
		assertEquals("50.0%", BarText.text(BarText.Field.HP, estimated, HpDisplay.PERCENTAGE));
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

	@Test
	public void fitSizeCoversInsideText()
	{
		java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D g = image.createGraphics();
		try
		{
			BarAppearance appearance = BarAppearance.from(new OpponentHealthBarsConfig()
			{
			});
			java.awt.Dimension fit = BarTextPainter.fitSize(g, VASA, appearance, false);
			java.awt.Dimension withOutside = BarTextPainter.fitSize(g, VASA, appearance, true);
			assertTrue(fit.width > 50);
			assertTrue(fit.height > appearance.getBorderWidth() * 2);
			assertTrue(withOutside.width >= fit.width);
			// No inside text: nothing to fit
			BarAppearance hidden = appearance.toBuilder().namePosition(TextPosition.HIDDEN).hpPosition(TextPosition.HIDDEN)
				.levelPosition(TextPosition.HIDDEN).markerPosition(TextPosition.HIDDEN).build();
			assertEquals(new java.awt.Dimension(0, 0), BarTextPainter.fitSize(g, VASA, hidden, true));
		}
		finally
		{
			g.dispose();
		}
	}

	@Test
	public void neededWidthAlwaysFits()
	{
		int[][] cases = {{40, 0, 40}, {10, 40, 10}, {30, 40, 0}, {0, 100, 0}, {0, 0, 25}, {7, 3, 19}};
		for (int[] c : cases)
		{
			int needed = BarTextPainter.neededWidth(c);
			assertTrue(BarTextPainter.fits(needed, c[0], c[1], c[2]));
			assertFalse(BarTextPainter.fits(needed - 2, c[0], c[1], c[2]));
		}
	}

	@Test
	public void queuedTextModes()
	{
		BarData bar = VASA.toBuilder().queuedDamage(25).partyQueued(java.util.Arrays.asList(
			new BarData.QueuedPart(12, 0), new BarData.QueuedPart(8, 1))).build();
		BarAppearance base = BarAppearance.from(new OpponentHealthBarsConfig()
			{
			}).toBuilder().showQueued(true).showParty(true).build();
		assertEquals("-25", BarText.text(BarText.Field.QUEUED, bar, base.toBuilder().queuedText(QueuedTextMode.MINE).build()));
		assertEquals("-20", BarText.text(BarText.Field.QUEUED, bar, base.toBuilder().queuedText(QueuedTextMode.PARTY).build()));
		assertEquals("-45", BarText.text(BarText.Field.QUEUED, bar, base.toBuilder().queuedText(QueuedTextMode.COMBINED).build()));
		BarAppearance separate = base.toBuilder().queuedText(QueuedTextMode.SEPARATE).build();
		assertEquals("-25 -12 -8", BarText.text(BarText.Field.QUEUED, bar, separate));

		// Coloured parts: yours in the queued colour, each member in their own
		java.util.List<BarText.Part> parts = BarText.queuedParts(bar, separate);
		assertEquals(base.getQueuedColor(), parts.get(0).color);
		assertEquals(base.partyColor(1), parts.get(2).color);
		BarAppearance plain = separate.toBuilder().queuedTextColored(false).build();
		assertEquals(base.getTextColor(), BarText.queuedParts(bar, plain).get(1).color);

		// The queued switches apply, and nothing queued means no text
		assertEquals("-20", BarText.text(BarText.Field.QUEUED, bar, base.toBuilder().showQueued(false).build()));
		assertEquals("", BarText.text(BarText.Field.QUEUED, VASA, base));
		assertEquals("", BarText.text(BarText.Field.QUEUED, bar, base.toBuilder().queuedText(QueuedTextMode.PARTY).showParty(false).build()));
	}
}
