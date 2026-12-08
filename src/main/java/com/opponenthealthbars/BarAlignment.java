package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How bars narrower than their frame line up.
 */
@Getter
@RequiredArgsConstructor
public enum BarAlignment
{
	LEFT("Left"),
	CENTER("Centre"),
	RIGHT("Right");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
