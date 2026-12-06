package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Which NPCs get a nameplate, before the allow and deny lists.
 */
@Getter
@RequiredArgsConstructor
public enum NameplateTarget
{
	OPPONENTS("Opponents I'm fighting"),
	DAMAGED("NPCs that have been hit"),
	ALL("All attackable NPCs");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
