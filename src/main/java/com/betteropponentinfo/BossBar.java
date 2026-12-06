/*
 * Hiding the game's boss bar is adapted from Better Boss Health Bar.
 * Copyright (c) 2026, thedevchimp. BSD 2-Clause License, see LICENSE.
 */
package com.betteropponentinfo;

import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

/**
 * Reads the game's boss health bar, and hides it so the plugin can draw its own.
 * Accessed only from the client thread.
 */
@Singleton
class BossBar
{
	private final Client client;

	// Size of the game's bar before it was collapsed, to restore it later
	private boolean collapsed;
	private int originalWidth;
	private int originalHeight;

	private int cachedNameId = -1;
	private String cachedName = "";

	@Inject
	BossBar(Client client)
	{
		this.client = client;
	}

	/**
	 * @return true while the game is showing its boss bar with valid hitpoints
	 */
	boolean isShowing()
	{
		Widget hp = client.getWidget(InterfaceID.HpbarHud.HP);
		return hp != null && !hp.isHidden() && getMaxHp() > 0;
	}

	int getNpcId()
	{
		return client.getVarpValue(VarPlayerID.HPBAR_HUD_NPC);
	}

	int getCurrentHp()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_HP);
	}

	int getMaxHp()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_BASEHP);
	}

	/**
	 * @return true while the game shows a second bar under the boss's HP, such as a charge bar
	 */
	boolean isExtraBarShowing()
	{
		Widget extra = client.getWidget(InterfaceID.HpbarHud.HP_BAR_EXTRA);
		return extra != null && !extra.isHidden() && getExtraMax() > 0;
	}

	int getExtraCurrent()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_EXTRA_CURRENT);
	}

	int getExtraMax()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_EXTRA_BASE);
	}

	/**
	 * @return the composition of the NPC on the boss bar, or null
	 */
	NPCComposition getComposition()
	{
		int id = getNpcId();
		return id > 0 ? client.getNpcDefinition(id) : null;
	}

	/**
	 * @return the name text the game shows on its boss bar, or an empty string
	 */
	String getNameText()
	{
		Widget name = client.getWidget(InterfaceID.HpbarHud.CREATURE_NAME);
		return name != null && name.getText() != null ? name.getText() : "";
	}

	/**
	 * @return true if this NPC is the one on the game's boss bar. Matches by name as well as ID, because some bosses
	 * (such as Tekton) change ID with each phase while the boss bar keeps an older one.
	 */
	boolean isBoss(NPC npc)
	{
		if (!isShowing())
		{
			return false;
		}
		int id = getNpcId();
		if (id <= 0)
		{
			return false;
		}
		if (npc.getId() == id)
		{
			return true;
		}
		NPCComposition composition = npc.getComposition();
		if (composition != null && composition.getId() == id)
		{
			return true;
		}
		String bossName = getBossName(id);
		return !bossName.isEmpty() && bossName.equalsIgnoreCase(BarDataBuilder.displayName(npc));
	}

	private String getBossName(int id)
	{
		if (id != cachedNameId)
		{
			cachedNameId = id;
			NPCComposition composition = client.getNpcDefinition(id);
			cachedName = composition != null ? BarDataBuilder.displayName(composition) : "";
		}
		return cachedName;
	}

	/**
	 * @return true if the player has turned off the boss health bar in the game's settings. Exact boss HP is only
	 * available with it on.
	 */
	boolean isGameSettingOff()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_BOSS_DISABLED) == 1;
	}

	/**
	 * Hide the game's bar while it is showing, and hand it back otherwise. Called every frame and after the game's
	 * bar update script, since game scripts can resize the bar at any time.
	 */
	void update()
	{
		if (isShowing())
		{
			collapse();
		}
		else
		{
			restore();
		}
	}

	private void collapse()
	{
		Widget hp = client.getWidget(InterfaceID.HpbarHud.HP);
		if (hp == null || (collapsed && hp.getOriginalWidth() == 0 && hp.getOriginalHeight() == 0))
		{
			return;
		}

		if (!collapsed)
		{
			originalWidth = hp.getOriginalWidth();
			originalHeight = hp.getOriginalHeight();
		}

		hp.setOriginalWidth(0);
		hp.setOriginalHeight(0);
		hp.revalidate();
		collapsed = true;
	}

	/**
	 * Give the game's bar back exactly as the game left it.
	 */
	void restore()
	{
		if (!collapsed)
		{
			return;
		}

		Widget hp = client.getWidget(InterfaceID.HpbarHud.HP);
		if (hp != null)
		{
			hp.setOriginalWidth(originalWidth);
			hp.setOriginalHeight(originalHeight);
			hp.revalidate();
		}
		collapsed = false;
	}
}
