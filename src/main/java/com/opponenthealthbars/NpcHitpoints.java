package com.opponenthealthbars;

import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.NPCManager;

/**
 * An NPC's max hitpoints, allowing for the raids whose NPCs scale. RuneLite's NPC data has one number per NPC, which
 * is right almost everywhere, but not in raids:
 * <ul>
 * <li>Theatre of Blood: normal and hard mode bosses have 75% of their HP in teams of 1-3 and 87.5% in teams of 4.
 * In entry mode every enemy's HP scales with the team in a way that isn't published, so it is unknown. The Theatre's
 * HUD also gives the boss's health to a tenth of a percent.</li>
 * <li>Tombs of Amascut and the Fractured Archive: the NPCs that scale follow published formulas, worked out by
 * {@link ScaledXpBonus}. Any other Tombs NPC is unknown.</li>
 * <li>Chambers of Xeric: NPC HP scales with the party's combat levels, which can't be known, so the max is unknown
 * and bars show a percentage.</li>
 * </ul>
 * Bosses on the game's own boss bar don't come here: it gives their exact HP. Client thread only.
 */
@Singleton
class NpcHitpoints
{
	// TOB_CLIENT_PARTYSTATUS / TOA_CLIENT_PARTYSTATUS once the player is inside the raid
	private static final int PARTY_INSIDE = 2;

	// Entry mode Theatre of Blood NPCs, by ID range: they have their own IDs, between the hard mode ones
	private static final int[][] TOB_ENTRY_RANGES = {
		{NpcID.TOB_XARPUS_STATIC_STORY, NpcID.XARPUS_DEATH_STORY},
		{NpcID.TOB_NYLOCAS_INCOMING_MELEE_STORY, NpcID.TOB_NYLOCAS_SUPPORT_STORY},
		{NpcID.TOB_BLOAT_STORY, NpcID.TOB_BLOAT_STORY},
		{NpcID.TOB_MAIDEN_100_STORY, NpcID.MAIDEN_BLOOD_SLUG_STORY},
		{NpcID.VERZIK_INITIAL_STORY, NpcID.TOB_VERZIK_CREEPER_STORY},
		{NpcID.TOB_SOTETSEG_NONCOMBAT_STORY, NpcID.TOB_SOTETSEG_CREEPER_STORY},
	};

	private static final int[] TOB_SLOTS = {
		VarbitID.TOB_CLIENT_P0, VarbitID.TOB_CLIENT_P1, VarbitID.TOB_CLIENT_P2, VarbitID.TOB_CLIENT_P3,
		VarbitID.TOB_CLIENT_P4,
	};

	private final Client client;
	private final NPCManager npcManager;
	private final TobBossBar tob;
	private final ScaledXpBonus scaledXpBonus;

	@Inject
	NpcHitpoints(Client client, NPCManager npcManager, TobBossBar tob, ScaledXpBonus scaledXpBonus)
	{
		this.scaledXpBonus = scaledXpBonus;
		this.client = client;
		this.npcManager = npcManager;
		this.tob = tob;
	}

	/**
	 * @return the NPC's max hitpoints, or null if they aren't known
	 */
	Integer maxHp(NPC npc)
	{
		if (ScaledXpBonus.knowsMaxHp(npc.getId()))
		{
			return scaledXpBonus.maxHp(npc);
		}
		Integer base = npcManager.getHealth(npc.getId());
		if (base == null || base <= 0)
		{
			return null;
		}
		if (isTobEntry(npc.getId()))
		{
			return null;
		}
		if (inScalingRaid())
		{
			return null;
		}
		if (isScaledTobBoss(npc))
		{
			return scaleTob(base, tobPartySize());
		}
		return base;
	}

	/**
	 * @return the Theatre of Blood boss's current hitpoints from the Theatre's HUD, which is far finer than the
	 * overhead health bar, or -1 if this NPC isn't the boss the HUD is showing
	 */
	int tobCurrentHp(NPC npc, int maxHp)
	{
		if (npc != tob.getBoss())
		{
			return -1;
		}
		int value = client.getVarbitValue(VarbitID.TOB_CLIENT_WAVEPROGRESS_VAL);
		int max = client.getVarbitValue(VarbitID.TOB_CLIENT_WAVEPROGRESS_MAX);
		if (max <= 0)
		{
			return -1;
		}
		return (int) Math.round(maxHp * Math.min(1.0, value / (double) max));
	}

	/**
	 * @return the Theatre of Blood boss's health left in tenths of a percent (0-1000) from the Theatre's HUD, or -1 if
	 * this NPC isn't the boss the HUD is showing. For when its max HP is unknown.
	 */
	int tobPermille(NPC npc)
	{
		int max = client.getVarbitValue(VarbitID.TOB_CLIENT_WAVEPROGRESS_MAX);
		if (npc != tob.getBoss() || max <= 0)
		{
			return -1;
		}
		return (int) Math.round(1000 * Math.min(1.0, client.getVarbitValue(VarbitID.TOB_CLIENT_WAVEPROGRESS_VAL) / (double) max));
	}

	static boolean isTobEntry(int npcId)
	{
		for (int[] range : TOB_ENTRY_RANGES)
		{
			if (npcId >= range[0] && npcId <= range[1])
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * @return a normal or hard mode Theatre of Blood boss's max HP for the party size: 75% in teams of 1-3, 87.5% in
	 * teams of 4, full in teams of 5
	 */
	static int scaleTob(int base, int partySize)
	{
		if (partySize >= 5)
		{
			return base;
		}
		return (int) (base * (partySize == 4 ? 0.875 : 0.75));
	}

	private boolean isScaledTobBoss(NPC npc)
	{
		return npc == tob.getBoss();
	}

	/**
	 * @return how many players are in the Theatre of Blood party, from the HUD's party slots; 5 if none are known
	 */
	private int tobPartySize()
	{
		int size = 0;
		for (int slot : TOB_SLOTS)
		{
			if (client.getVarbitValue(slot) != 0)
			{
				size++;
			}
		}
		return size > 0 ? size : 5;
	}

	/**
	 * @return true inside the Chambers of Xeric or the Tombs of Amascut, where NPC HP scales in ways that can't be
	 * worked out
	 */
	private boolean inScalingRaid()
	{
		return client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) == 1
			|| client.getVarbitValue(VarbitID.TOA_CLIENT_PARTYSTATUS) >= PARTY_INSIDE;
	}
}
