package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * When the nameplate over the player shows.
 */
@Getter
@RequiredArgsConstructor
public enum SelfNameplateMode
{
	ALWAYS("Always"),
	/** While the game would show the player's own health bar: after taking damage, for the game's usual time. */
	IN_COMBAT("In combat"),
	DAMAGED("Below full HP");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
