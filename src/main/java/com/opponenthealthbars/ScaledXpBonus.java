/*
 * Copyright (c) 2021, l2-
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.opponenthealthbars;

import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

/**
 * Bonus XP for NPCs whose stats, and so whose bonus XP, scale with the raid: the Chambers of Xeric, the Theatre of
 * Blood, the Tombs of Amascut, the Fractured Archive, and the Doom of Mokhaiotl.
 * Also the max hitpoints of Tombs of Amascut and Fractured Archive NPCs, which follow published formulas, and the
 * bonus XP for hitting players.
 * <p>
 * Ported from the Customizable XP Drops plugin by l2- (BSD-2). Its credits: De0, Bogi153, craigobaker, Ogkek,
 * Machtigeman and In Africa for the Chambers of Xeric formulas; Koekepan for the Tombs of Amascut formulas.
 * Client thread only.
 */
@Singleton
class ScaledXpBonus
{
	/** An NPC's combat stats: what bonus XP is worked out from. */
	static final class Stats
	{
		final int hp;
		final int att;
		final int str;
		final int def;
		final int mage;
		final int range;
		final int offAtt;
		final int offStr;
		final int stab;
		final int slash;
		final int crush;

		Stats(int hp, int att, int str, int def, int mage, int range, int offAtt, int offStr, int stab, int slash,
			int crush)
		{
			this.hp = hp;
			this.att = att;
			this.str = str;
			this.def = def;
			this.mage = mage;
			this.range = range;
			this.offAtt = offAtt;
			this.offStr = offStr;
			this.stab = stab;
			this.slash = slash;
			this.crush = crush;
		}

		Stats withHp(int newHp)
		{
			return new Stats(newHp, att, str, def, mage, range, offAtt, offStr, stab, slash, crush);
		}
	}

	private static final int MAX_HP_FOR_MODIFIER = 2000;

	/**
	 * @return the game's bonus XP multiplier for an NPC with these stats
	 */
	static double modifierFromStats(Stats s)
	{
		int hp = Math.min(s.hp, MAX_HP_FOR_MODIFIER);
		double averageLevel = Math.floor((hp + s.att + s.str + s.def) / 4.0);
		double averageDefBonus = Math.floor((s.stab + s.slash + s.crush) / 3.0);
		return 1.0 + 0.025 * Math.floor(39 * (averageLevel * (averageDefBonus + s.offStr + s.offAtt)) / 200_000);
	}

	/**
	 * @return the bonus XP multiplier for hitting a player of this combat level
	 */
	static double playerModifier(int combatLevel)
	{
		return Math.min(1.125, 1 + Math.floor(combatLevel / 20.0) / 40.0);
	}

	// ---- Theatre of Blood: bonus XP by party size (3 or fewer, 4, 5) ----

	private static final Map<Integer, double[]> TOB = new HashMap<>();

	private static void tob(double[] byParty, int... ids)
	{
		for (int id : ids)
		{
			TOB.put(id, byParty);
		}
	}

	static
	{
		// Entry mode
		tob(new double[]{1.075}, NpcID.TOB_BLOAT_STORY);
		tob(new double[]{1.025}, NpcID.NYLOCAS_BOSS_MELEE_STORY, NpcID.NYLOCAS_BOSS_MAGIC_STORY,
			NpcID.NYLOCAS_BOSS_RANGED_STORY);
		tob(new double[]{1.045}, NpcID.TOB_SOTETSEG_COMBAT_STORY);
		tob(new double[]{1.05}, NpcID.VERZIK_PHASE1_STORY, NpcID.VERZIK_PHASE1_TO2_TRANSITION_STORY);
		tob(new double[]{1.025}, NpcID.VERZIK_PHASE2_STORY, NpcID.VERZIK_PHASE2_TO3_TRANSITION_STORY);
		tob(new double[]{1.125}, NpcID.VERZIK_PHASE3_STORY, NpcID.VERZIK_DEATH_BAT_STORY);
		// Normal mode
		tob(new double[]{1.7, 1.775, 1.85}, NpcID.TOB_BLOAT);
		tob(new double[]{1.175, 1.2, 1.2}, NpcID.NYLOCAS_BOSS_MELEE, NpcID.NYLOCAS_BOSS_MAGIC, NpcID.NYLOCAS_BOSS_RANGED);
		tob(new double[]{1.375}, NpcID.TOB_SOTETSEG_COMBAT);
		tob(new double[]{1.05}, NpcID.VERZIK_PHASE1, NpcID.VERZIK_PHASE1_TO2_TRANSITION);
		tob(new double[]{1.3}, NpcID.VERZIK_PHASE2, NpcID.VERZIK_PHASE2_TO3_TRANSITION);
		tob(new double[]{1.575}, NpcID.VERZIK_PHASE3, NpcID.VERZIK_DEATH_BAT);
		// Hard mode
		tob(new double[]{1.8, 1.85, 1.85}, NpcID.TOB_BLOAT_HARD);
		tob(new double[]{1.175, 1.2, 1.2}, NpcID.NYLOCAS_BOSS_MELEE_HARD, NpcID.NYLOCAS_BOSS_MAGIC_HARD,
			NpcID.NYLOCAS_BOSS_RANGED_HARD);
		tob(new double[]{1.4}, NpcID.TOB_SOTETSEG_COMBAT_HARD);
		tob(new double[]{1.05}, NpcID.VERZIK_PHASE1_HARD, NpcID.VERZIK_PHASE1_TO2_TRANSITION_HARD);
		tob(new double[]{1.3}, NpcID.VERZIK_PHASE2_HARD, NpcID.VERZIK_PHASE2_TO3_TRANSITION_HARD);
		tob(new double[]{1.575}, NpcID.VERZIK_PHASE3_HARD, NpcID.VERZIK_DEATH_BAT_HARD);
	}

	static double tobModifier(int npcId, int partySize)
	{
		double[] byParty = TOB.get(npcId);
		return byParty[Math.min(Math.max(partySize - 3, 0), byParty.length - 1)];
	}

	// ---- Chambers of Xeric: stats scale with the party, assuming every member is max combat ----

	/** How a Chambers of Xeric NPC's stats scale. */
	static class CoxNpc
	{
		final Stats stats;

		CoxNpc(Stats stats)
		{
			this.stats = stats;
		}

		double cmHp()
		{
			return 1.5;
		}

		double cmDefence()
		{
			return 1.5;
		}

		double cmMagic()
		{
			return 1.5;
		}

		double hpScaling(int scaledPartySize, int playersInRaid)
		{
			return 1.0 + Math.floor(scaledPartySize / 2.0);
		}

		double offensiveScaling(int partySize)
		{
			return (Math.floor(Math.sqrt(partySize - 1.0)) * 7.0 + (partySize - 1.0) + 100.0) / 100.0;
		}

		double defensiveScaling(int partySize)
		{
			return (Math.floor(Math.sqrt(partySize - 1.0)) + Math.floor((partySize - 1) * 7.0 / 10.0) + 100.0) / 100.0;
		}

		double modifier(boolean cm, int scaledPartySize, int playersInRaid)
		{
			double hpScale = hpScaling(scaledPartySize, playersInRaid);
			double off = offensiveScaling(scaledPartySize);
			double def = defensiveScaling(scaledPartySize);
			double cmOff = cm ? 1.5 : 1;
			Stats s = stats;
			Stats scaled = new Stats(
				(int) (hpScale * s.hp * (cm ? cmHp() : 1)),
				s.att == 1 ? 1 : (int) (off * s.att * cmOff),
				s.str == 1 ? 1 : (int) (off * s.str * cmOff),
				(int) (def * s.def * (cm ? cmDefence() : 1)),
				s.mage == 1 ? 1 : (int) (off * s.mage * (cm ? cmMagic() : 1)),
				s.range == 1 ? 1 : (int) (off * s.range * cmOff),
				s.offAtt, s.offStr, s.stab, s.slash, s.crush);
			return modifierFromStats(scaled);
		}
	}

	/** Chambers of Xeric stats, in the order hp, att, str, mage, range, def, then the bonuses. */
	private static Stats cox(int hp, int att, int str, int mage, int range, int def, int offAtt, int offStr, int stab,
		int slash, int crush)
	{
		return new Stats(hp, att, str, def, mage, range, offAtt, offStr, stab, slash, crush);
	}

	private static final Map<Integer, CoxNpc> COX = new HashMap<>();

	private static void cox(CoxNpc npc, int... ids)
	{
		for (int id : ids)
		{
			COX.put(id, npc);
		}
	}

	static
	{
		CoxNpc tekton = new CoxNpc(cox(300, 390, 390, 205, 1, 205, 64, 20, 155, 165, 105))
		{
			@Override
			double cmMagic()
			{
				return 1.2;
			}
		};
		CoxNpc tektonEnraged = new CoxNpc(cox(300, 390, 390, 205, 1, 205, 64, 30, 280, 290, 180))
		{
			@Override
			double cmMagic()
			{
				return 1.2;
			}
		};
		cox(tekton, NpcID.RAIDS_TEKTON_WALKING_STANDARD, NpcID.RAIDS_TEKTON_FIGHTING_STANDARD);
		cox(tektonEnraged, NpcID.RAIDS_TEKTON_WALKING_ENRAGED, NpcID.RAIDS_TEKTON_FIGHTING_ENRAGED);
		cox(new CoxNpc(cox(140, 1, 1, 390, 390, 160, 0, 0, 70, 70, 110)),
			NpcID.RAIDS_ICEDEMON_NONCOMBAT, NpcID.RAIDS_ICEDEMON_COMBAT);
		cox(new CoxNpc(cox(190, 130, 130, 130, 130, 210, 58, 52, 102, 160, 150)),
			NpcID.RAIDS_LIZARDSHAMAN_A, NpcID.RAIDS_LIZARDSHAMAN_B);
		cox(new CoxNpc(cox(180, 150, 150, 150, 150, 160, 0, 0, 315, 340, 400)), NpcID.RAIDS_VANGUARD_MAGIC);
		cox(new CoxNpc(cox(180, 150, 150, 150, 150, 160, 20, 10, 150, 150, 150)), NpcID.RAIDS_VANGUARD_MELEE);
		cox(new CoxNpc(cox(180, 150, 150, 150, 150, 160, 0, 0, 55, 60, 100)), NpcID.RAIDS_VANGUARD_RANGED);
		cox(new CoxNpc(cox(200, 150, 150, 88, 150, 88, 0, -8, 0, 0, 0)),
			NpcID.RAIDS_VESPULA_FLYING, NpcID.RAIDS_VESPULA_ENRAGED, NpcID.RAIDS_VESPULA_WALKING);
		cox(new CoxNpc(cox(250, 1, 1, 176, 1, 176, 0, 0, 0, 0, 0))
		{
			@Override
			double offensiveScaling(int partySize)
			{
				return defensiveScaling(partySize);
			}
		}, NpcID.RAIDS_VESPULA_PORTAL);
		cox(new CoxNpc(cox(1, 140, 140, 1, 1, 100, 0, 20, 80, 180, -10))
		{
			// Guardian HP follows the party's average mining level; board-scaling accounts count as 0 mining
			@Override
			double hpScaling(int scaledPartySize, int playersInRaid)
			{
				int guardianHp = 250 - 99 + 99 * playersInRaid / scaledPartySize;
				return (1.0 + Math.floor(scaledPartySize / 2.0)) * guardianHp;
			}
		}, NpcID.RAIDS_STONEGUARDIANS_LEFT, NpcID.RAIDS_STONEGUARDIANS_RIGHT, NpcID.RAIDS_STONEGUARDIANS_LEFT_DEAD,
			NpcID.RAIDS_STONEGUARDIANS_RIGHT_DEAD);
		cox(new CoxNpc(cox(300, 1, 1, 230, 230, 175, 0, 0, 170, 190, 50)),
			NpcID.RAIDS_VASANISTIRIO_WALKING, NpcID.RAIDS_VASANISTIRIO_HEALING);
		cox(new CoxNpc(cox(120, 1, 1, 100, 1, 100, 0, 0, -5, 180, 180))
		{
			@Override
			double cmHp()
			{
				return 1.0;
			}

			@Override
			double cmDefence()
			{
				return 1.0;
			}
		}, NpcID.RAIDS_VASANISTIRIO_CRYSTAL);
		cox(new CoxNpc(cox(160, 140, 140, 140, 1, 187, 85, 50, 155, 155, 115)),
			NpcID.RAIDS_SKELETONMYSTIC_A, NpcID.RAIDS_SKELETONMYSTIC_B, NpcID.RAIDS_SKELETONMYSTIC_C);
		cox(new CoxNpc(cox(250, 150, 150, 1, 150, 138, 71, 48, -5, 72, 50)), NpcID.RAIDS_DOGODILE_JUNIOR);
		cox(new CoxNpc(cox(250, 250, 250, 250, 250, 220, 88, 55, -5, 82, 60)), NpcID.RAIDS_DOGODILE);
		cox(new CoxNpc(cox(120, 1, 1, 155, 210, 155, 0, 0, 0, 0, 0)), NpcID.RAIDS_TIGHTROPE_RANGER);
		cox(new CoxNpc(cox(120, 1, 1, 210, 1, 155, 0, 0, 0, 0, 0)), NpcID.RAIDS_TIGHTROPE_MAGE);
		// The Great Olm, head and hands, gives no bonus XP, whatever its stats suggest
		CoxNpc olm = new CoxNpc(cox(800, 250, 250, 250, 250, 150, 0, 0, 200, 200, 200))
		{
			@Override
			double modifier(boolean cm, int scaledPartySize, int playersInRaid)
			{
				return 1.0;
			}
		};
		cox(olm, NpcID.OLM_HEAD_SPAWNING, NpcID.OLM_HEAD, NpcID.OLM_HAND_LEFT_SPAWNING, NpcID.OLM_HAND_LEFT,
			NpcID.OLM_HAND_RIGHT_SPAWNING, NpcID.OLM_HAND_RIGHT);
		// Scavenger beasts really give so little bonus XP that most hits give no Hitpoints XP at all
		cox(new CoxNpc(cox(30, 120, 120, 1, 1, 45, 0, 0, 0, 0, 0))
		{
			@Override
			double hpScaling(int scaledPartySize, int playersInRaid)
			{
				return 1.0;
			}
		}, NpcID.RAIDS_SCAVENGER_BEAST_A, NpcID.RAIDS_SCAVENGER_BEAST_B);
	}

	// ---- Tombs of Amascut: HP scales with the party, raid level and path level ----

	private static final double[] TOA_TEAM = {1.0, 1.9, 2.8, 3.4, 4.0, 4.6, 5.2, 5.8};
	private static final double[] TOA_ROOM = {1.0, 1.08, 1.13, 1.18, 1.23, 1.28, 1.33};

	/** How a Tombs of Amascut NPC's HP is worked out. */
	enum ToaHp
	{
		/** Akkha, Ba-Ba, Kephri, Zebak */
		CORE_BOSS,
		/** Apmeken's baboons */
		PUZZLE,
		/** Kephri's scarabs */
		SCARAB,
		/** Wardens, shadows and the obelisk: not affected by path level */
		INVARIANT_5,
		INVARIANT_10;

		int hp(double base, int raidLevel, int team, int path)
		{
			double rl = 1 + raidLevel * 0.004;
			switch (this)
			{
				case CORE_BOSS:
					return (int) (Math.round(base * rl * TOA_ROOM[path] * TOA_TEAM[team]) * 10.0);
				case PUZZLE:
					return (int) Math.floor(base * rl * TOA_TEAM[team]);
				case SCARAB:
					return (int) Math.floor(base * rl * TOA_ROOM[path] * TOA_TEAM[team]);
				case INVARIANT_5:
					return (int) (Math.round(base * rl * TOA_TEAM[team]) * 5.0);
				default:
					return (int) (Math.round(base * rl * TOA_TEAM[team]) * 10.0);
			}
		}
	}

	static final class ToaNpc
	{
		final ToaHp kind;
		final double baseHp;
		final Stats stats;

		ToaNpc(ToaHp kind, double baseHp, Stats stats)
		{
			this.kind = kind;
			this.baseHp = baseHp;
			this.stats = stats;
		}

		int hp(int raidLevel, int partySize, int pathLevel)
		{
			int team = Math.max(0, Math.min(TOA_TEAM.length - 1, partySize - 1));
			int path = Math.max(0, Math.min(TOA_ROOM.length - 1, pathLevel));
			return kind.hp(baseHp, raidLevel, team, path);
		}

		double modifier(int raidLevel, int partySize, int pathLevel)
		{
			return Math.max(1.0, modifierFromStats(stats.withHp(hp(raidLevel, partySize, pathLevel))));
		}
	}

	private static final Map<Integer, ToaNpc> TOA = new HashMap<>();

	/** Stats in the order att, str, def, mage, range, then the bonuses. */
	private static void toa(ToaHp kind, double baseHp, int att, int str, int def, int mage, int range, int offAtt,
		int offStr, int stab, int slash, int crush, int... ids)
	{
		ToaNpc npc = new ToaNpc(kind, baseHp, new Stats(0, att, str, def, mage, range, offAtt, offStr, stab, slash, crush));
		for (int id : ids)
		{
			TOA.put(id, npc);
		}
	}

	static
	{
		toa(ToaHp.CORE_BOSS, 40, 100, 140, 80, 100, 100, 115, 30, 60, 120, 120, NpcID.AKKHA_SPAWN, NpcID.AKKHA_MELEE,
			NpcID.AKKHA_RANGE, NpcID.AKKHA_MAGE, NpcID.AKKHA_ENRAGE_SPAWN, NpcID.AKKHA_ENRAGE_INITIAL, NpcID.AKKHA_ENRAGE,
			NpcID.AKKHA_ENRAGE_DUMMY);
		toa(ToaHp.CORE_BOSS, 38, 150, 160, 80, 100, 0, 0, 26, 80, 160, 240, NpcID.TOA_BABA, NpcID.TOA_BABA_COFFIN,
			NpcID.TOA_BABA_DIGGING);
		toa(ToaHp.PUZZLE, 4, 40, 40, 12, 40, 40, 20, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_MELEE_1);
		toa(ToaHp.PUZZLE, 6.9, 60, 60, 20, 60, 40, 25, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_MELEE_2);
		toa(ToaHp.PUZZLE, 4, 40, 40, 12, 40, 40, 20, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_MAGIC_1);
		toa(ToaHp.PUZZLE, 6, 40, 40, 12, 40, 40, 20, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_MAGIC_2);
		toa(ToaHp.PUZZLE, 16, 60, 60, 20, 60, 60, 25, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_SHAMAN);
		toa(ToaHp.PUZZLE, 10, 60, 60, 20, 60, 60, 25, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_CURSED);
		toa(ToaHp.PUZZLE, 8, 60, 60, 20, 60, 60, 25, 0, 900, 900, 900, NpcID.TOA_PATH_APMEKEN_BABOON_ZOMBIE);
		toa(ToaHp.CORE_BOSS, 15, 0, 0, 80, 125, 0, 0, 0, 60, 300, 100, NpcID.TOA_KEPHRI_BOSS_SHIELDED,
			NpcID.TOA_KEPHRI_BOSS_WEAK, NpcID.TOA_KEPHRI_BOSS_ENRAGE, NpcID.TOA_KEPHRI_BOSS_DEAD);
		toa(ToaHp.SCARAB, 40, 75, 80, 80, 100, 95, 0, 55, 15, 250, 30, NpcID.TOA_KEPHRI_GUARDIAN_MAGE);
		toa(ToaHp.SCARAB, 40, 75, 80, 80, 100, 95, 100, 55, 15, 250, 30, NpcID.TOA_KEPHRI_GUARDIAN_MELEE);
		toa(ToaHp.SCARAB, 40, 1, 80, 80, 100, 95, 0, 55, 15, 250, 30, NpcID.TOA_KEPHRI_GUARDIAN_RANGED);
		toa(ToaHp.CORE_BOSS, 58, 250, 140, 70, 100, 120, 160, 100, 160, 160, 260, NpcID.TOA_ZEBAK,
			NpcID.TOA_ZEBAK_ENRAGED, NpcID.TOA_ZEBAK_DEAD);
		toa(ToaHp.INVARIANT_5, 28, 300, 150, 100, 190, 190, 0, 25, 70, 70, 70, NpcID.TOA_WARDEN_TUMEKEN_PHASE2_MAGE,
			NpcID.TOA_WARDEN_TUMEKEN_PHASE2_RANGE, NpcID.TOA_WARDEN_TUMEKEN_PHASE2_EXPOSED);
		toa(ToaHp.INVARIANT_10, 88, 150, 150, 150, 150, 150, 0, 40, 40, 40, 20, NpcID.TOA_WARDEN_TUMEKEN_PHASE3,
			NpcID.TOA_WARDEN_TUMEKEN_PHASE3_CHARGING);
		toa(ToaHp.INVARIANT_5, 28, 300, 150, 100, 190, 190, 0, 10, 70, 70, 70, NpcID.TOA_WARDEN_ELIDINIS_PHASE2_MAGE,
			NpcID.TOA_WARDEN_ELIDINIS_PHASE2_RANGE, NpcID.TOA_WARDEN_ELIDINIS_PHASE2_EXPOSED);
		toa(ToaHp.INVARIANT_10, 88, 150, 150, 150, 150, 150, 0, 40, 40, 40, 20, NpcID.TOA_WARDEN_ELIDINIS_PHASE3,
			NpcID.TOA_WARDEN_ELIDINIS_PHASE3_CHARGING);
		toa(ToaHp.INVARIANT_5, 14, 100, 140, 30, 100, 100, 115, 30, 60, 120, 120, NpcID.AKKHA_SHADOW,
			NpcID.AKKHA_SHADOW_ENRAGE, NpcID.AKKHA_SHADOW_ENRAGE_DUMMY);
		toa(ToaHp.INVARIANT_10, 26, 200, 150, 100, 100, 100, 0, 0, 70, 70, 70, NpcID.TOA_WARDENS_P1_OBELISK_NPC_INACTIVE,
			NpcID.TOA_WARDENS_P1_OBELISK_NPC, NpcID.TOA_WARDENS_P2_OBELISK_NPC);
	}

	// ---- The Fractured Archive: HP scales with the party ----

	private static final double[] TFA_PARTY = {1, 1, 1.45, 1.87, 2.29, 2.71, 3.13, 3.55};
	private static final Map<Integer, Stats> TFA = new HashMap<>();

	/** Stats in the order hp, att, str, def, mage, range, then the bonuses; hp is the solo HP. */
	private static void tfa(int hp, int att, int str, int def, int mage, int range, int offAtt, int offStr, int stab,
		int slash, int crush, int... ids)
	{
		Stats stats = new Stats(hp, att, str, def, mage, range, offAtt, offStr, stab, slash, crush);
		for (int id : ids)
		{
			TFA.put(id, stats);
		}
	}

	static
	{
		// Both Archive guardian forms give the bonus XP of the flying form's stats
		tfa(550, 250, 240, 260, 250, 280, 0, 0, 120, 110, 20, NpcID.TFA_GUARDIAN, NpcID.TFA_GUARDIAN_UNSHIELDED);
		tfa(1650, 200, 200, 300, 90, 200, 100, 40, 140, 130, 10, NpcID.TFA_BORK);
		tfa(650, 1, 220, 1, 185, 185, 0, 0, 220, 170, 160, NpcID.TFA_SMORK);
		tfa(2450, 250, 170, 225, 220, 350, 450, 30, 60, 105, 20, NpcID.TFA_XARTH);
		tfa(62, 50, 100, 40, 1, 100, 0, 0, 100, 100, 100, NpcID.TFA_XARTH_CORPSE);
		tfa(600, 1, 100, 1, 260, 290, 0, 1, 50, 50, 50, NpcID.TFA_DAGONHAI_LEADER, NpcID.TFA_DAGONHAI_LEADER_UNSHIELDED,
			NpcID.TFA_DAGONHAI_MINION_1, NpcID.TFA_DAGONHAI_MINION_1_UNSHIELDED, NpcID.TFA_DAGONHAI_MINION_2,
			NpcID.TFA_DAGONHAI_MINION_2_UNSHIELDED);
		tfa(2100, 280, 125, 285, 250, 220, 185, 35, 15, 20, 5, NpcID.TFA_JELLY_BOSS);
		tfa(1900, 1, 195, 1, 200, 350, 0, 1, 20, 110, 15, NpcID.TFA_MOIA);
		tfa(3000, 250, 200, 150, 80, 200, 275, 80, 150, 90, 35, NpcID.TFA_EZEKIEL);
		tfa(2500, 1, 1, 215, 350, 250, 1, 1, 150, 95, 60, NpcID.TFA_OCELLUS_P1);
		tfa(5250, 325, 250, 250, 300, 300, -64, 10, 150, 100, 30, NpcID.TFA_OCELLUS_P2,
			NpcID.TFA_OCELLUS_P2_SWORD_HITBOX);
		tfa(5250, 325, 250, 250, 300, 300, 150, 10, 150, 100, 30, NpcID.TFA_OCELLUS_P3);
	}

	/**
	 * @return a Chambers of Xeric NPC's bonus XP multiplier, or null if it isn't one
	 */
	static Double coxModifier(int npcId, boolean cm, int scaledPartySize, int playersInRaid)
	{
		CoxNpc cox = COX.get(npcId);
		return cox != null ? cox.modifier(cm, scaledPartySize, playersInRaid) : null;
	}

	/**
	 * @return a Tombs of Amascut NPC's max HP, or null if it isn't one that scales
	 */
	static Integer toaHp(int npcId, int raidLevel, int partySize, int pathLevel)
	{
		ToaNpc toa = TOA.get(npcId);
		return toa != null ? toa.hp(raidLevel, partySize, pathLevel) : null;
	}

	static int tfaHp(int soloHp, int partySize)
	{
		double modifier = TFA_PARTY[Math.max(0, Math.min(partySize - 1, TFA_PARTY.length - 1))];
		return (int) (Math.round(modifier * soloHp * 0.1) * 10);
	}

	// ---- The Doom of Mokhaiotl: bonus XP follows its max HP on the game's boss bar ----

	private static final int DOOM_BASE_HP = 525;
	private static final Stats DOOM = new Stats(DOOM_BASE_HP, 300, 190, 90, 275, 110, 210, 45, 300, 300, 60);

	private static boolean isDoom(int npcId)
	{
		return npcId == NpcID.DOM_BOSS || npcId == NpcID.DOM_BOSS_SHIELDED || npcId == NpcID.DOM_BOSS_BURROWED;
	}

	private static final int[] TOA_SLOTS = {
		VarbitID.TOA_CLIENT_P1, VarbitID.TOA_CLIENT_P2, VarbitID.TOA_CLIENT_P3, VarbitID.TOA_CLIENT_P4,
		VarbitID.TOA_CLIENT_P5, VarbitID.TOA_CLIENT_P6, VarbitID.TOA_CLIENT_P7,
	};
	private static final int[] TFA_SLOTS = {
		VarbitID.TFA_CLIENT_P1, VarbitID.TFA_CLIENT_P2, VarbitID.TFA_CLIENT_P3, VarbitID.TFA_CLIENT_P4,
		VarbitID.TFA_CLIENT_P5, VarbitID.TFA_CLIENT_P6, VarbitID.TFA_CLIENT_P7,
	};
	// The Theatre of Blood party list's names, one varc string per member
	private static final int TOB_NAMES_FIRST = 330;
	private static final int TOB_NAMES_LAST = 334;

	private final Client client;
	// The Tombs of Amascut path level is only on screen in some rooms, so the last one seen is kept
	private int lastToaPathLevel;
	private int lastDoomHp = DOOM_BASE_HP;

	@Inject
	ScaledXpBonus(Client client)
	{
		this.client = client;
	}

	/**
	 * @return true if this NPC's bonus XP depends on the raid, so it is worked out here
	 */
	static boolean covers(int npcId)
	{
		return TOB.containsKey(npcId) || COX.containsKey(npcId) || TOA.containsKey(npcId) || TFA.containsKey(npcId)
			|| isDoom(npcId);
	}

	/**
	 * @return this NPC's bonus XP multiplier for the raid as it is now, or null if it doesn't scale
	 */
	Double modifier(NPC npc)
	{
		int id = npc.getId();
		if (TOB.containsKey(id))
		{
			return tobModifier(id, tobPartySize());
		}
		CoxNpc cox = COX.get(id);
		if (cox != null)
		{
			int scaled = Math.max(1, client.getVarbitValue(VarbitID.RAIDS_CLIENT_PARTYSIZE_SCALED));
			int players = Math.max(1, client.getVarbitValue(VarbitID.RAIDS_CLIENT_PARTYSIZE));
			boolean cm = client.getVarbitValue(VarbitID.RAIDS_CHALLENGE_MODE) > 0;
			return cox.modifier(cm, scaled, players);
		}
		ToaNpc toa = TOA.get(id);
		if (toa != null)
		{
			return toa.modifier(toaRaidLevel(), partySize(TOA_SLOTS), toaPathLevel());
		}
		Stats tfa = TFA.get(id);
		if (tfa != null)
		{
			return modifierFromStats(tfa.withHp(tfaHp(tfa.hp, partySize(TFA_SLOTS))));
		}
		if (isDoom(id))
		{
			int maxHp = client.getVarbitValue(VarbitID.HPBAR_HUD_BASEHP);
			if (maxHp >= DOOM_BASE_HP)
			{
				lastDoomHp = maxHp;
			}
			return modifierFromStats(DOOM.withHp(lastDoomHp));
		}
		return null;
	}

	/**
	 * @return the NPC's max hitpoints, for raids where they follow a known formula (Tombs of Amascut and the
	 * Fractured Archive), or null otherwise
	 */
	Integer maxHp(NPC npc)
	{
		ToaNpc toa = TOA.get(npc.getId());
		if (toa != null)
		{
			return toa.hp(toaRaidLevel(), partySize(TOA_SLOTS), toaPathLevel());
		}
		Stats tfa = TFA.get(npc.getId());
		if (tfa != null)
		{
			return tfaHp(tfa.hp, partySize(TFA_SLOTS));
		}
		return null;
	}

	/**
	 * @return true for NPCs whose max HP {@link #maxHp} works out
	 */
	static boolean knowsMaxHp(int npcId)
	{
		return TOA.containsKey(npcId) || TFA.containsKey(npcId);
	}

	/** The local player plus every other filled party slot. */
	private int partySize(int[] otherSlots)
	{
		int size = 1;
		for (int slot : otherSlots)
		{
			if (client.getVarbitValue(slot) != 0)
			{
				size++;
			}
		}
		return size;
	}

	private int tobPartySize()
	{
		int count = 0;
		for (int i = TOB_NAMES_FIRST; i <= TOB_NAMES_LAST; i++)
		{
			String name = client.getVarcStrValue(i);
			if (name != null && !Text.removeTags(name).replace(' ', ' ').trim().isEmpty())
			{
				count++;
			}
		}
		return count;
	}

	private int toaRaidLevel()
	{
		return client.getVarbitValue(VarbitID.TOA_CLIENT_RAID_LEVEL);
	}

	private int toaPathLevel()
	{
		Widget level = client.getWidget(InterfaceID.ToaHud.PATHS_LEVEL);
		if (level != null && !level.isHidden())
		{
			try
			{
				lastToaPathLevel = Integer.parseInt(Text.sanitize(level.getText()).trim());
			}
			catch (NumberFormatException ignored)
			{
				// Keep the last level seen
			}
		}
		return lastToaPathLevel;
	}
}
