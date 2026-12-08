package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How a group lays out its bars.
 */
@Getter
@RequiredArgsConstructor
public enum BarLayout
{
	/** Bars lie down, stacked one above the other. */
	HORIZONTAL("Horizontal"),
	/** Bars stand up side by side and fill from the bottom. */
	VERTICAL("Vertical");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
