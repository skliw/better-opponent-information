package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum GrowDirection
{
	DOWN("Down"),
	UP("Up");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
