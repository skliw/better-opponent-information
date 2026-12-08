package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * A group's nameplate switch: follow the NPC nameplates card, or always or never show nameplates for its NPCs.
 */
@Getter
@RequiredArgsConstructor
public enum GroupNameplates
{
	DEFAULT("Same as NPC nameplates card"),
	ON("Always"),
	OFF("Never");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
