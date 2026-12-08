package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Where a nameplate sits on its NPC.
 */
@Getter
@RequiredArgsConstructor
public enum NameplateAnchor
{
	HP_BAR("Game's HP bar"),
	HEAD("Above head"),
	BODY("Middle of body"),
	FEET("Feet");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
