package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Which NPCs get a nameplate, before the allow and deny lists.
 */
@Getter
@RequiredArgsConstructor
public enum NameplateTarget
{
	/** Only the NPC the player is attacking. */
	TARGET("My target only"),
	/** NPCs the player has attacked, or that have attacked the player. */
	FIGHTING("Fighting me"),
	/** Also NPCs on their way to attack the player. */
	OPPONENTS("Fighting or coming for me"),
	DAMAGED("NPCs that have been hit"),
	ALL("All attackable NPCs");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
