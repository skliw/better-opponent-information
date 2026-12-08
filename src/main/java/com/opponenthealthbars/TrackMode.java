package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TrackMode
{
	HIT("Ones I hit"),
	ATTACKING_ME("Hitting me"),
	BOTH("Both");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
