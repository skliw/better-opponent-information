package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SortMode
{
	BOSSES_FIRST("Bosses first"),
	CURRENT_TARGET_FIRST("Current target first"),
	MOST_RECENT("Most recent"),
	LOWEST_HP("Lowest HP"),
	HIGHEST_HP("Highest HP");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
