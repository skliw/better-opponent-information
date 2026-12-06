package com.betteropponentinfo;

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
	public void themeFillsOverrides()
	{
		BarOverrides overrides = new BarOverrides();
		Theme.NEON.applyTo(overrides);
		assertEquals(BarShape.SEGMENTED, overrides.getShape());
		assertEquals(Integer.valueOf(Theme.NEON.getHealth().getRGB()), overrides.getHealthColor());
		assertEquals(Integer.valueOf(1), overrides.getBorderWidth());
	}

	@Test
	public void themes()
	{
		assertEquals(7, Theme.values().length);
		assertEquals(Theme.CLASSIC, Theme.values()[0]);
		BarOverrides overrides = new BarOverrides();
		Theme.RETRO.applyTo(overrides);
		assertEquals(BarShape.SLIM, overrides.getShape());
		assertEquals(Integer.valueOf(2), overrides.getBorderWidth());
		// Dark text on a pale bar reads better without a shadow
		Theme.LIGHT.applyTo(overrides);
		assertEquals(Boolean.FALSE, overrides.getTextShadow());
	}

	@Test
	public void partyColors()
	{
		BarAppearance perMember = BarAppearance.builder().build();
		assertEquals(PartyColors.PALETTE[1], perMember.partyColor(1));
		assertEquals(PartyColors.PALETTE[0], perMember.partyColor(PartyColors.PALETTE.length));
		BarAppearance one = BarAppearance.builder().partyColor(Color.CYAN).build();
		assertEquals(Color.CYAN, one.partyColor(3));
		// A group or bar can set one colour on top of a colour per member
		BarOverrides overrides = new BarOverrides();
		overrides.setPartyColor(Color.RED.getRGB());
		assertEquals(Color.RED, perMember.with(overrides).partyColor(0));
	}
}
