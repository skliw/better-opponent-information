package com.opponenthealthbars;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * The default group's frame. Its settings are stored in the plugin config and edited in the sidebar.
 */
class DefaultGroupOverlay extends HpGroupOverlay
{
	// Key for the frame's saved position and size; never change it without migrating
	static final String OVERLAY_NAME = "opponenthealthbars.group.default";

	private final OpponentHealthBarsConfig config;
	private final ConfigManager configManager;

	DefaultGroupOverlay(OpponentHealthBarsPlugin plugin, OpponentHealthBarsConfig config, ConfigManager configManager,
		OverlayManager overlayManager, BarRenderer renderer)
	{
		super(OVERLAY_NAME, plugin, overlayManager, renderer);
		this.config = config;
		this.configManager = configManager;
	}

	@Override
	String frameLabel()
	{
		return "HP bars";
	}

	@Override
	boolean isActive()
	{
		return true;
	}

	@Override
	int configuredWidth()
	{
		return config.barWidth();
	}

	@Override
	int configuredUnitHeight()
	{
		return config.barHeight();
	}

	@Override
	void saveSize(int width, int unitHeight)
	{
		if (width != config.barWidth())
		{
			configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, OpponentHealthBarsConfig.BAR_WIDTH_KEY, width);
		}
		if (unitHeight != config.barHeight())
		{
			configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, OpponentHealthBarsConfig.BAR_HEIGHT_KEY, unitHeight);
		}
	}

	@Override
	DeathMode deathMode()
	{
		return config.barDeath();
	}

	@Override
	int fadeMs()
	{
		return config.barFadeMs();
	}

	@Override
	boolean growToFit()
	{
		return config.growToFit();
	}

	@Override
	boolean shrinkText()
	{
		return config.shrinkText();
	}

	@Override
	int spacing()
	{
		return config.barSpacing();
	}

	@Override
	GrowDirection growDirection()
	{
		return config.growDirection();
	}

	@Override
	BarAlignment alignment()
	{
		return BarAlignment.CENTER;
	}

	@Override
	BarLayout layout()
	{
		return config.layout();
	}

	@Override
	List<FrameLayout.SlotSpec> reservedSlots(Graphics2D graphics)
	{
		int slots = config.multiCombat() ? config.maxBars() : 1;
		FrameLayout.SlotSpec spec = slotSpec(graphics, null, plugin.getBarsAppearance());
		return Collections.nCopies(slots, spec);
	}

	@Override
	List<PlacedBar> bars(boolean preview)
	{
		if (!preview)
		{
			return plugin.getDefaultGroupBars();
		}
		int count = config.multiCombat() ? config.maxBars() : 1;
		List<PlacedBar> bars = new ArrayList<>(count);
		for (int i = 0; i < count; i++)
		{
			bars.add(new PlacedBar(PreviewBars.sample(i, null), null, 0));
		}
		return bars;
	}

	@Override
	BarAppearance appearance(PlacedBar bar)
	{
		return plugin.getBarsAppearance();
	}
}
