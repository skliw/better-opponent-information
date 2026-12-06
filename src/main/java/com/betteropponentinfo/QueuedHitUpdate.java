package com.betteropponentinfo;

import lombok.Getter;
import lombok.NoArgsConstructor;
import net.runelite.client.party.messages.PartyMemberMessage;

/**
 * Party message: how much of a party member's damage is still on its way to an NPC. Sent whenever that changes;
 * 0 means it has all landed.
 * <p>
 * NPCs are identified by their index, which is the same for everyone on the same world or in the same instance,
 * so several NPCs with the same ID stay apart.
 */
@Getter
@NoArgsConstructor
class QueuedHitUpdate extends PartyMemberMessage
{
	private int world;
	private int npcIndex;
	private int damage;

	QueuedHitUpdate(int world, int npcIndex, int damage)
	{
		this.world = world;
		this.npcIndex = npcIndex;
		this.damage = damage;
	}
}
