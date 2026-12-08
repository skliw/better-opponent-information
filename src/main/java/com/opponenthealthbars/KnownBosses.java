package com.opponenthealthbars;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.NPC;
import net.runelite.api.gameval.NpcID;

/**
 * Bosses the game doesn't put on its boss bar, which still count as bosses: their bar comes first, "Any boss" group
 * members match them, and, like every boss, whether they are attacking the player is never used (the plugin hub
 * doesn't allow showing who a boss is focusing).
 */
final class KnownBosses
{
	private static final Set<Integer> IDS = new HashSet<>(Arrays.asList(
		// God Wars Dungeon generals
		NpcID.GODWARS_SARADOMIN_AVATAR,
		NpcID.GODWARS_ZAMORAK_AVATAR,
		NpcID.GODWARS_ARMADYL_AVATAR,
		NpcID.GODWARS_BANDOS_AVATAR,
		// Nex, in each of her forms
		NpcID.NEX,
		NpcID.NEX_SPAWNING,
		NpcID.NEX_SOULSPLIT,
		NpcID.NEX_DEFLECT,
		NpcID.NEX_DYING));

	private KnownBosses()
	{
	}

	static boolean isBoss(NPC npc)
	{
		return npc != null && IDS.contains(npc.getId());
	}
}
