package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Format of the HP text. Whether it shows at all is set by its text position.
 */
@Getter
@RequiredArgsConstructor
public enum HpDisplay
{
	FLAT("Flat"),
	PERCENTAGE("Percentage"),
	BOTH("Both");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
