package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The font used for text on bars.
 */
@Getter
@RequiredArgsConstructor
public enum BarFont
{
	RUNESCAPE_SMALL("RuneScape Small"),
	RUNESCAPE("RuneScape"),
	RUNESCAPE_BOLD("RuneScape Bold"),
	/** A font installed on the PC, named by the custom font setting. */
	CUSTOM("Custom");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
