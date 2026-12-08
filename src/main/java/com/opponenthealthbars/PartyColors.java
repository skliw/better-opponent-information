package com.opponenthealthbars;

import java.awt.Color;

/**
 * Colours for party members' queued damage. With no party colour set, each party member gets their own colour from
 * {@link #PALETTE}; setting a party colour (globally, per group or per bar) uses that one colour for everyone.
 */
final class PartyColors
{
	/** Picked to stand out from each other and from the usual health, missing health and queued colours. */
	static final Color[] PALETTE = {
		new Color(0, 200, 255),
		new Color(255, 80, 216),
		new Color(255, 225, 77),
		new Color(143, 123, 255),
		new Color(255, 255, 255),
		new Color(77, 255, 195),
		new Color(255, 155, 179),
		new Color(92, 157, 255),
	};

	private PartyColors()
	{
	}
}
