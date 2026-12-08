package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Which other players get a nameplate. Where players can be attacked (the Wilderness, PvP worlds, LMS and so on)
 * only party members do, so nameplates never help pick out targets.
 */
@Getter
@RequiredArgsConstructor
public enum OtherPlayersMode
{
	OFF("Off"),
	PARTY("Party members"),
	ALL("All players");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
