package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TrackMode
{
	HIT("Opponents I've hit"),
	ATTACKING_ME("Opponents attacking me"),
	BOTH("Both");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
