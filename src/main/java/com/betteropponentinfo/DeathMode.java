package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * What a nameplate or bar does when its opponent dies.
 */
@Getter
@RequiredArgsConstructor
public enum DeathMode
{
	FADE("Fade out"),
	HIDE("Hide at once"),
	KEEP("Keep at 0%");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
