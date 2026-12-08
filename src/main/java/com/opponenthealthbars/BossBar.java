/*
 * Hiding the game's boss bar is adapted from Better Boss Health Bar.
 * Copyright (c) 2026, thedevchimp. BSD 2-Clause License, see LICENSE.
 */
package com.opponenthealthbars;

import java.awt.Color;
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

	@Inject
	BossBar(Client client)
	{
		this.client = client;
	}

	/**
	 * @return true while the game is showing its boss bar with something to show: hitpoints, or a second bar alone
	 * (some phases have no HP to take, only a bar to charge). Never once the bar stands for no NPC: the game leaves it up
	 * empty after the player leaves some fights, such as the Nightmare and the Fractured Archive.
	 */
	boolean isShowing()
	{
		Widget hp = client.getWidget(InterfaceID.HpbarHud.HP);
		return hp != null && !hp.isHidden() && getNpcId() >= 0 && (getMaxHp() > 0 || isExtraBarShowing());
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
	 * @return true while the game shows a second bar under the boss's HP, such as a charge bar. The game's own scripts
	 * show it whenever this varp is set.
	 */
	boolean isExtraBarShowing()
	{
		return client.getVarpValue(VarPlayerID.HPBAR_HUD_SHOW_EXTRA_BAR) == 1 && getExtraMax() > 0;
	}

	int getExtraCurrent()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_EXTRA_CURRENT);
	}

	int getExtraMax()
	{
		return client.getVarbitValue(VarbitID.HPBAR_HUD_EXTRA_BASE);
	}

	// The colours the game's interface gives its bars; the server changes them for things like shields
	// The usual colours: the game starts with 00cc00 and sets 00c800 in many fights
	static final int GAME_HEALTH_COLOR = 0x00cc00;
	static final int GAME_HEALTH_COLOR_FIGHT = 0x00c800;
	static final int GAME_EXTRA_COLOR = 0x009ccc;

	/**
	 * @return the colour the game is drawing the boss's health in, or null while it's the usual green. Shields, for
	 * example, turn it blue.
	 */
	Color getSpecialHealthColor()
	{
		Color color = specialColor(InterfaceID.HpbarHud.HEALTH_BAR_REMAINING, GAME_HEALTH_COLOR);
		return color != null && color.getRGB() == (0xff000000 | GAME_HEALTH_COLOR_FIGHT) ? null : color;
	}

	/**
	 * @return the colour the game is drawing the second bar in, or null while it's the usual one
	 */
	Color getSpecialExtraColor()
	{
		return specialColor(InterfaceID.HpbarHud.HEALTH_BAR_REMAINING_EXTRA, GAME_EXTRA_COLOR);
	}

	private Color specialColor(int component, int usual)
	{
		Widget widget = client.getWidget(component);
		if (widget == null)
		{
			return null;
		}
		int rgb = widget.getTextColor() & 0xffffff;
		return rgb == usual ? null : new Color(rgb);
	}

	/**
	 * @return the dividers the game draws across the boss's health, such as phase thresholds, as ascending fractions
	 * of the bar; empty if there are none. Placed the way the game's own script places them.
	 */
	float[] getMarkers()
	{
		int max = getMaxHp();
		if (max <= 0)
		{
			return Breakpoints.NONE;
		}
		float[] markers = new float[2];
		int count = 0;
		for (int hp : new int[]{client.getVarbitValue(VarbitID.HPBAR_HUD_HP_1), client.getVarbitValue(VarbitID.HPBAR_HUD_HP_2)})
		{
			if (hp > 1 && hp <= max)
			{
				markers[count++] = (hp - 1) / (float) max;
			}
		}
		float[] result = Arrays.copyOf(markers, count);
		Arrays.sort(result);
		return result;
	}

	// What the game's boss bar last showed, for debug logging when it changes
	private String lastState = "";

	/**
	 * Log what the game's boss bar shows whenever it changes, at debug level, to help work out unusual bosses.
	 */
	void logChanges()
	{
		if (!log.isDebugEnabled())
		{
			return;
		}
		Widget hp = client.getWidget(InterfaceID.HpbarHud.HP);
		String state = "name=" + getNameText() + " shown=" + (hp != null && !hp.isHidden())
			+ " npc=" + getNpcId()
			+ " hp=" + getCurrentHp() + "/" + getMaxHp()
			+ " extra=" + client.getVarpValue(VarPlayerID.HPBAR_HUD_SHOW_EXTRA_BAR) + ":" + getExtraCurrent() + "/" + getExtraMax()
			+ " colours=" + colorText(InterfaceID.HpbarHud.HEALTH_BAR_REMAINING) + "," + colorText(InterfaceID.HpbarHud.HEALTH_BAR_REMAINING_EXTRA)
			+ " dividers=" + client.getVarbitValue(VarbitID.HPBAR_HUD_HP_1) + "," + client.getVarbitValue(VarbitID.HPBAR_HUD_HP_2)
			+ " thresholds=" + client.getVarbitValue(VarbitID.HPBAR_HUD_LOWER_THRESHOLD) + "," + client.getVarbitValue(VarbitID.HPBAR_HUD_UPPER_THRESHOLD)
			+ " gameText=" + widgetText(InterfaceID.HpbarHud.HP_BAR_TEXT) + " gameFill=" + widgetWidth(InterfaceID.HpbarHud.HEALTH_BAR_REMAINING)
			+ "/" + widgetWidth(InterfaceID.HpbarHud.HEALTH_BAR_BACK);
		if (!state.equals(lastState))
		{
			lastState = state;
			log.debug("Boss bar: {}", state);
		}
	}

	private String widgetText(int component)
	{
		Widget widget = client.getWidget(component);
		return widget != null ? String.valueOf(widget.getText()) : "none";
	}

	private int widgetWidth(int component)
	{
		Widget widget = client.getWidget(component);
		return widget != null ? widget.getWidth() : -1;
	}

	private String colorText(int component)
	{
		Widget widget = client.getWidget(component);
		return widget == null ? "none" : String.format("%06x", widget.getTextColor() & 0xffffff);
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
		if (SpecialBars.bossOf(npc.getId()) == id)
		{
			// Part of the boss, such as the blade Ocellus is fought through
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
	 * @return true if the game has left its bar up for no NPC, such as Ocellus at 0/1 after leaving the Archive. Handing
	 * that back would show the stale bar, so it stays hidden too.
	 */
	private boolean isLeftOver()
	{
		Widget hp = client.getWidget(InterfaceID.HpbarHud.HP);
		return hp != null && !hp.isHidden() && getNpcId() < 0;
	}

	/**
	 * Hide the game's bar while it is showing, and hand it back otherwise. Called every frame and after the game's
	 * bar update script, since game scripts can resize the bar at any time.
	 */
	void update()
	{
		if (isShowing() || isLeftOver())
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
