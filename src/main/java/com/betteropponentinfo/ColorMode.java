package com.betteropponentinfo;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How the health fill is coloured.
 */
@Getter
@RequiredArgsConstructor
public enum ColorMode
{
	/** Always the health colour. */
	SOLID("Solid"),
	/** Shifts from the health colour at full HP to the low health colour at 0, through the colours between. */
	GRADIENT("Gradient");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}

	/**
	 * @return the colour between low (at 0) and high (at 1), moving round the colour wheel so green to red passes
	 * through yellow
	 */
	static Color gradient(Color low, Color high, double fraction)
	{
		double t = Math.max(0, Math.min(1, fraction));
		float[] lo = Color.RGBtoHSB(low.getRed(), low.getGreen(), low.getBlue(), null);
		float[] hi = Color.RGBtoHSB(high.getRed(), high.getGreen(), high.getBlue(), null);
		// Hue is a circle: go the short way round
		float dh = hi[0] - lo[0];
		if (dh > 0.5f)
		{
			dh -= 1;
		}
		else if (dh < -0.5f)
		{
			dh += 1;
		}
		float h = lo[0] + (float) (dh * t);
		h -= (float) Math.floor(h);
		float s = (float) (lo[1] + (hi[1] - lo[1]) * t);
		float b = (float) (lo[2] + (hi[2] - lo[2]) * t);
		int alpha = (int) Math.round(low.getAlpha() + (high.getAlpha() - low.getAlpha()) * t);
		int rgb = Color.HSBtoRGB(h, s, b) & 0xFFFFFF;
		return new Color((alpha << 24) | rgb, true);
	}
}
