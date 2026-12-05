/*
 * Hiding the game's boss bar is adapted from Better Boss Health Bar.
 * Copyright (c) 2026, thedevchimp. BSD 2-Clause License, see LICENSE.
 */
package com.betteropponentinfo;

import java.util.Arrays;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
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
	private int[] loggedValues;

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
	 * Temporary: logs the game's boss bar values whenever they change, so in-game testing can show what the extra
	 * bar, threshold and split HP values hold. Remove once they are understood.
	 */
	void logValuesForTesting()
	{
		int[] values = {
			getNpcId(),
			getCurrentHp(),
			getMaxHp(),
			getExtraCurrent(),
			getExtraMax(),
			client.getVarpValue(VarPlayerID.HPBAR_HUD_SHOW_EXTRA_BAR),
			client.getVarbitValue(VarbitID.HPBAR_HUD_LOWER_THRESHOLD),
			client.getVarbitValue(VarbitID.HPBAR_HUD_UPPER_THRESHOLD),
			client.getVarbitValue(VarbitID.HPBAR_HUD_HP_1),
			client.getVarbitValue(VarbitID.HPBAR_HUD_HP_2),
			client.getVarbitValue(VarbitID.HPBAR_HUD_BOSS),
			isShowing() ? 1 : 0,
			isExtraBarShowing() ? 1 : 0
		};
		if (Arrays.equals(values, loggedValues))
		{
			return;
		}
		loggedValues = values;
		log.debug("Boss bar values: npc={} hp={}/{} extra={}/{} showExtraVarp={} lowerThreshold={} upperThreshold={}"
				+ " hp1={} hp2={} bossFlag={} showing={} extraShowing={}",
			values[0], values[1], values[2], values[3], values[4], values[5], values[6], values[7], values[8], values[9],
			values[10], values[11], values[12]);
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
		logValuesForTesting();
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
