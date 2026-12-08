package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import org.junit.Test;

public class StylesTest
{
	@Test
	public void gradientGoesThroughYellow()
	{
		Color green = new Color(0, 255, 0);
		Color red = new Color(255, 0, 0);
		assertEquals(green, ColorMode.gradient(red, green, 1));
		assertEquals(red, ColorMode.gradient(red, green, 0));
		Color middle = ColorMode.gradient(red, green, 0.5);
		assertTrue("expected yellow, got " + middle, middle.getRed() > 200 && middle.getGreen() > 200 && middle.getBlue() < 50);
	}

	@Test
	public void partyColors()
	{
		BarAppearance perMember = BarAppearance.builder().build();
		assertEquals(PartyColors.PALETTE[1], perMember.partyColor(1));
		assertEquals(PartyColors.PALETTE[0], perMember.partyColor(PartyColors.PALETTE.length));
		BarAppearance one = BarAppearance.builder().partyColor(Color.CYAN).build();
		assertEquals(Color.CYAN, one.partyColor(3));
	}
}
