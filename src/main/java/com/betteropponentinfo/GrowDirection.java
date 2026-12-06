package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum GrowDirection
{
	/** Down, or right in a vertical layout. */
	DOWN("Below / right"),
	/** Up, or left in a vertical layout. */
	UP("Above / left");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
