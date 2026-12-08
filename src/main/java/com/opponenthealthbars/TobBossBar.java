package com.opponenthealthbars;

import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

/**
 * The Theatre of Blood shows its bosses' health in its own HUD, not the game's usual boss bar. While the plugin
 * replaces the game's boss bar, this hides that one too, for as long as it shows a boss's health (wave progress is
 * left alone), and gives it back otherwise. It also finds the room's boss, for its HP. Client thread only.
 */
@Singleton
class TobBossBar
{
	// TOB_CLIENT_WAVEPROGRESS_TYPE while the HUD shows the boss's health; other values show room progress
	private static final int PROGRESS_BOSS_HEALTH = 1;
	// The HUD's other percentage display, drawn in red; also hidden, but not read for HP
	private static final int PROGRESS_RED_PERCENT = 3;
	// TOB_CLIENT_PARTYSTATUS once the player is inside the raid. The progress varbits keep their last values after
	// leaving, so this says whether they still mean anything.
	private static final int PARTY_INSIDE = 2;

	private final Client client;
	private boolean hidden;
	private NPC boss;
	private int bossTick = -1;

	@Inject
	TobBossBar(Client client)
	{
		this.client = client;
	}

	/**
	 * @return true while the player is in the Theatre of Blood and its HUD is showing a boss's health
	 */
	boolean isLive()
	{
		return client.getVarbitValue(VarbitID.TOB_CLIENT_WAVEPROGRESS_TYPE) == PROGRESS_BOSS_HEALTH
			&& client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS) >= PARTY_INSIDE;
	}

	/**
	 * @return true while the HUD's bar shows a percentage (a boss's health), not room progress such as Nylocas waves
	 */
	boolean isPercentShowing()
	{
		int type = client.getVarbitValue(VarbitID.TOB_CLIENT_WAVEPROGRESS_TYPE);
		return (type == PROGRESS_BOSS_HEALTH || type == PROGRESS_RED_PERCENT)
			&& client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS) >= PARTY_INSIDE;
	}

	/**
	 * The HUD's bar doesn't say which NPC it belongs to, so this is the strongest attackable NPC around: the room's
	 * boss. Looked up once per game tick.
	 *
	 * @return the room's boss, or null if the HUD isn't showing a boss's health
	 */
	NPC getBoss()
	{
		if (!isLive() || client.getTopLevelWorldView() == null)
		{
			boss = null;
			return null;
		}
		int tick = client.getTickCount();
		if (tick != bossTick)
		{
			bossTick = tick;
			boss = null;
			for (NPC npc : client.getTopLevelWorldView().npcs())
			{
				if (npc == null || npc.isDead() || !OpponentTracker.isAttackable(npc))
				{
					continue;
				}
				if (boss == null || npc.getCombatLevel() > boss.getCombatLevel()
					|| npc.getCombatLevel() == boss.getCombatLevel() && size(npc) > size(boss))
				{
					boss = npc;
				}
			}
		}
		return boss;
	}

	private static int size(NPC npc)
	{
		NPCComposition composition = npc.getTransformedComposition();
		return composition != null ? composition.getSize() : 1;
	}

	/**
	 * Hide the HUD's boss bar, or give it back. Called every frame, since the game's scripts can show it again.
	 */
	void update(boolean hide)
	{
		if (!hide)
		{
			restore();
			return;
		}
		Widget bar = client.getWidget(InterfaceID.TobHud.PROGRESS_CONTAINER);
		if (bar == null)
		{
			hidden = false;
			return;
		}
		if (!bar.isHidden())
		{
			bar.setHidden(true);
		}
		hidden = true;
	}

	/**
	 * Give the bar back, but only while the game would be showing it: anything the game hid itself stays hidden.
	 */
	void restore()
	{
		if (!hidden)
		{
			return;
		}
		hidden = false;
		Widget bar = client.getWidget(InterfaceID.TobHud.PROGRESS_CONTAINER);
		if (bar != null && isPercentShowing())
		{
			bar.setHidden(false);
		}
	}
}
