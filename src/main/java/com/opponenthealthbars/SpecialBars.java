package com.opponenthealthbars;

import java.awt.Color;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.NpcID;

/**
 * NPCs whose overhead health bar the game draws in a special style instead of the usual green: heat (orange), ice
 * (pale blue) or a shield (teal). RuneLite doesn't say which style an NPC's bar is using, so they are listed here, along with encounters
 * whose boss bar needs special handling.
 * The game's boss bar is read directly instead (see {@link BossBar#getSpecialHealthColor()}); this list is the
 * fallback.
 */
final class SpecialBars
{
	// The game's own colours, as read from its boss bar (heat and shield); ice is a close match by eye
	static final Color HEAT = new Color(0xf06000);
	static final Color ICE = new Color(150, 212, 240);
	static final Color SHIELD = new Color(0x00d0a8);
	// The yellow the game draws charge bars in, such as the Dagon'hai's Ritual Stability
	static final Color CHARGE = new Color(0xd8d000);

	private static final Map<Integer, Color> COLORS = new HashMap<>();
	// Bars that measure something other than hitpoints (such as ice left or a shield), so only a percentage means
	// anything, and an empty bar doesn't mean the NPC has died
	private static final Set<Integer> METERS = new HashSet<>();
	// Bars that fill up as they are charged rather than empty as they are hit
	private static final Set<Integer> CHARGES = new HashSet<>();
	// NPCs players fight through a menu option other than "Attack"
	private static final Set<Integer> FIGHTABLE = new HashSet<>();
	// How much damage fills a charge bar, where RuneLite has no hitpoints for the NPC
	private static final Map<Integer, Integer> FULL_CHARGE = new HashMap<>();

	static
	{
		COLORS.put(NpcID.TFA_SMORK, HEAT);

		// The Chambers of Xeric's ice demon, while still frozen: its bar is the ice left to melt
		COLORS.put(NpcID.RAIDS_ICEDEMON_NONCOMBAT, ICE);
		METERS.add(NpcID.RAIDS_ICEDEMON_NONCOMBAT);

		// The Fractured Archive's shielded enemies: their bar is the shield until it breaks and they change to the
		// unshielded NPC
		for (int id : new int[]{NpcID.TFA_GUARDIAN, NpcID.TFA_DAGONHAI_LEADER, NpcID.TFA_DAGONHAI_MINION_1,
			NpcID.TFA_DAGONHAI_MINION_2})
		{
			COLORS.put(id, SHIELD);
			METERS.add(id);
		}

		// Ezekiel's animated swords have no hitpoints, only a bar players charge up
		METERS.add(NpcID.TFA_EZEKIEL_SWORD);
		CHARGES.add(NpcID.TFA_EZEKIEL_SWORD);
		COLORS.put(NpcID.TFA_EZEKIEL_SWORD, CHARGE);
		// The wiki gives the sword 120 "health", and its charge bar agrees: 120 damage fills it
		FULL_CHARGE.put(NpcID.TFA_EZEKIEL_SWORD, 120);

		// The Doom of Mokhaiotl with its demonic shield up: the wiki says the game's boss bar turns blue
		COLORS.put(NpcID.DOM_BOSS_SHIELDED, SHIELD);

		// Desert Treasure II's Ancient Guardian: its shield health has to go before its health
		COLORS.put(NpcID.DT2_ANCIENT_GUARDIAN_SHIELD, SHIELD);
		METERS.add(NpcID.DT2_ANCIENT_GUARDIAN_SHIELD);

		// Kephri (Tombs of Amascut) while shielded. Going by the game's own name for this form; not confirmed in-game
		COLORS.put(NpcID.TOA_KEPHRI_BOSS_SHIELDED, SHIELD);

		// The Nightmare and Phosani's Nightmare with their shield up
		for (int id : new int[]{NpcID.NIGHTMARE_PHASE_01, NpcID.NIGHTMARE_PHASE_02, NpcID.NIGHTMARE_PHASE_03,
			NpcID.NIGHTMARE_CHALLENGE_PHASE_01, NpcID.NIGHTMARE_CHALLENGE_PHASE_02, NpcID.NIGHTMARE_CHALLENGE_PHASE_03})
		{
			COLORS.put(id, SHIELD);
		}

		// The Nightmare's and Phosani's totems: players charge them by attacking, and the game's bar over them shows the
		// charge. Their menu option isn't "Attack", so they need adding by hand. Dormant totems can't be charged
		for (int id : new int[]{NpcID.NIGHTMARE_TOTEM_1_READY, NpcID.NIGHTMARE_TOTEM_2_READY,
			NpcID.NIGHTMARE_TOTEM_3_READY, NpcID.NIGHTMARE_TOTEM_4_READY, NpcID.NIGHTMARE_TOTEM_1_CHARGED,
			NpcID.NIGHTMARE_TOTEM_2_CHARGED, NpcID.NIGHTMARE_TOTEM_3_CHARGED, NpcID.NIGHTMARE_TOTEM_4_CHARGED})
		{
			METERS.add(id);
			FIGHTABLE.add(id);
			CHARGES.add(id);
			COLORS.put(id, CHARGE);
		}
	}

	// Boss bars that stand for two NPCs: the bar is the first one's health and the second bar the other's
	private static final Map<Integer, int[]> SPLIT_BOSS_BARS = new HashMap<>();
	// Boss bars whose health never changes and whose second bar belongs on other NPCs' bars instead
	private static final Map<Integer, Set<Integer>> SHARED_SECOND_BARS = new HashMap<>();
	// NPCs that are part of another NPC on the boss bar, such as a weapon the player attacks instead of the boss
	private static final Map<Integer, Integer> BOSS_PARTS = new HashMap<>();

	static
	{
		// The Fractured Archive's Bork and Smork share a boss bar, run by an invisible NPC: Bork's health, then Smork's
		SPLIT_BOSS_BARS.put(NpcID.TFA_BORK_SMORK_HP_UI_HANDLER, new int[]{NpcID.TFA_BORK, NpcID.TFA_SMORK});
			// The Dagon'hai's focus: its health never changes, and its second bar is the trio's Ritual Stability, so that goes
		// on the Elder's and the Monks' bars as their second bar
		SHARED_SECOND_BARS.put(NpcID.TFA_DAGONHAI_FOCUS, new HashSet<>(Arrays.asList(NpcID.TFA_DAGONHAI_LEADER,
			NpcID.TFA_DAGONHAI_LEADER_UNSHIELDED, NpcID.TFA_DAGONHAI_MINION_1, NpcID.TFA_DAGONHAI_MINION_1_UNSHIELDED,
			NpcID.TFA_DAGONHAI_MINION_2, NpcID.TFA_DAGONHAI_MINION_2_UNSHIELDED)));
		// Ocellus's second phase is fought through its blade
		BOSS_PARTS.put(NpcID.TFA_OCELLUS_P2_SWORD_HITBOX, NpcID.TFA_OCELLUS_P2);
	}

	private SpecialBars()
	{
	}

	/**
	 * @return the colour the game draws this NPC's health bar in, or null for the usual colour
	 */
	static Color color(int npcId)
	{
		return COLORS.get(npcId);
	}

	/**
	 * @return true if this NPC's bar measures something other than hitpoints
	 */
	static boolean isMeter(int npcId)
	{
		return METERS.contains(npcId);
	}

	/**
	 * @return how much damage fills this NPC's charge bar, or null if not known
	 */
	static Integer fullCharge(int npcId)
	{
		return FULL_CHARGE.get(npcId);
	}

	/**
	 * @return true if players fight this NPC through a menu option other than "Attack", such as the Nightmare's totems
	 */
	static boolean isFightable(int npcId)
	{
		return FIGHTABLE.contains(npcId);
	}

	/**
	 * @return true if this NPC's bar is a charge bar, which starts empty and fills as the NPC is hit
	 */
	static boolean isCharge(int npcId)
	{
		return CHARGES.contains(npcId);
	}

	/**
	 * @return the two NPCs this boss bar stands for (its health, then its second bar), or null if it's one NPC
	 */
	static int[] splitBossBar(int bossBarNpcId)
	{
		return SPLIT_BOSS_BARS.get(bossBarNpcId);
	}

	/**
	 * @return the NPCs whose bars this boss bar's second bar goes on, instead of a bar of its own, or null
	 */
	static Set<Integer> sharedSecondBar(int bossBarNpcId)
	{
		return SHARED_SECOND_BARS.get(bossBarNpcId);
	}

	/**
	 * @return the NPC on the boss bar that this NPC is part of, or -1
	 */
	static int bossOf(int npcId)
	{
		return BOSS_PARTS.getOrDefault(npcId, -1);
	}

	/**
	 * @return the part this boss on the boss bar is fought through, or -1
	 */
	static int partOf(int bossId)
	{
		for (Map.Entry<Integer, Integer> entry : BOSS_PARTS.entrySet())
		{
			if (entry.getValue() == bossId)
			{
				return entry.getKey();
			}
		}
		return -1;
	}
}
