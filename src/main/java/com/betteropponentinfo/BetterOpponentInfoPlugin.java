package com.betteropponentinfo;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.inject.Inject;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ScriptID;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Better Opponent Information",
	description = "Customizable health bars for the NPCs and bosses you're fighting",
	tags = {"combat", "health", "hitpoints", "hp", "bar", "opponent", "boss", "npc", "pvm", "overlay", "multi", "group"}
)
public class BetterOpponentInfoPlugin extends Plugin implements GroupStore.Listener
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ColorPickerManager colorPickerManager;

	@Inject
	private BetterOpponentInfoConfig config;

	@Inject
	private OpponentTracker tracker;

	@Inject
	private BossBar bossBar;

	@Inject
	private BarDataBuilder barDataBuilder;

	@Inject
	private GroupStore groupStore;

	@Inject
	private OldSchoolBarRenderer renderer;

	private DefaultGroupOverlay defaultGroupOverlay;
	private final Map<String, CustomGroupOverlay> customOverlays = new ConcurrentHashMap<>();

	private GroupsPanel panel;
	private NavigationButton navigationButton;

	// Rebuilt every client tick, read by the overlays on the same thread
	@Getter(AccessLevel.PACKAGE)
	private List<PlacedBar> defaultGroupBars = Collections.emptyList();
	private Map<String, List<PlacedBar>> customGroupBars = Collections.emptyMap();

	// Global appearance, and resolved appearances for custom groups and their members
	@Getter(AccessLevel.PACKAGE)
	private volatile BarAppearance appearance;
	private List<HpGroup> appearanceGroups;
	private BarAppearance appearanceBase;
	private final Map<Object, BarAppearance> appearanceCache = new IdentityHashMap<>();

	private volatile Map<String, float[]> breakpoints = Collections.emptyMap();

	// Only warn once per session that the game's boss bar setting is off
	private boolean warnedGameSetting;

	// Name of the opponent being fought, or last fought, for the panel's "Add current opponent" button
	private volatile String lastOpponentName;

	@Override
	protected void startUp()
	{
		appearance = BarAppearance.from(config);
		loadBreakpoints();

		groupStore.load();
		groupStore.addListener(this);

		defaultGroupOverlay = new DefaultGroupOverlay(this, config, configManager, overlayManager, renderer);
		overlayManager.add(defaultGroupOverlay);
		syncCustomOverlays();

		panel = new GroupsPanel(groupStore, colorPickerManager, () -> lastOpponentName);
		navigationButton = NavigationButton.builder()
			.tooltip("Better Opponent Information")
			.icon(createIcon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigationButton);

		warnedGameSetting = false;
		clientThread.invoke(this::warnIfGameSettingOff);
	}

	@Override
	protected void shutDown()
	{
		groupStore.removeListener(this);
		clientToolbar.removeNavigation(navigationButton);
		navigationButton = null;
		if (panel != null)
		{
			panel.dispose();
			panel = null;
		}

		overlayManager.remove(defaultGroupOverlay);
		defaultGroupOverlay = null;
		for (CustomGroupOverlay overlay : customOverlays.values())
		{
			overlayManager.remove(overlay);
		}
		customOverlays.clear();

		defaultGroupBars = Collections.emptyList();
		customGroupBars = Collections.emptyMap();
		clientThread.invoke(() ->
		{
			tracker.clear();
			bossBar.restore();
		});
	}

	@Provides
	BetterOpponentInfoConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BetterOpponentInfoConfig.class);
	}

	boolean isPreview()
	{
		return config.preview();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!BetterOpponentInfoConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if (GroupStore.CONFIG_KEY.equals(event.getKey()))
		{
			// Only reloads if changed elsewhere, such as switching profiles
			groupStore.load();
			return;
		}

		appearance = BarAppearance.from(config);
		if (BetterOpponentInfoConfig.BREAKPOINTS_KEY.equals(event.getKey()))
		{
			loadBreakpoints();
		}
	}

	@Override
	public void groupsChanged(GroupStore.Change change, Object source)
	{
		if (change == GroupStore.Change.STRUCTURE)
		{
			syncCustomOverlays();
		}
	}

	/**
	 * One overlay per custom group: add frames for new groups, remove frames of deleted ones.
	 */
	private void syncCustomOverlays()
	{
		Set<String> ids = new HashSet<>();
		for (HpGroup group : groupStore.getGroups())
		{
			ids.add(group.getId());
			customOverlays.computeIfAbsent(group.getId(), id ->
			{
				CustomGroupOverlay overlay = new CustomGroupOverlay(id, this, groupStore, overlayManager, renderer);
				overlayManager.add(overlay);
				return overlay;
			});
		}

		customOverlays.entrySet().removeIf(entry ->
		{
			if (ids.contains(entry.getKey()))
			{
				return false;
			}
			entry.getValue().forgetSaved();
			overlayManager.remove(entry.getValue());
			return true;
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case HOPPING:
			case LOGIN_SCREEN:
				tracker.clear();
				defaultGroupBars = Collections.emptyList();
				customGroupBars = Collections.emptyMap();
				break;
			default:
				break;
		}
	}

	// Combat events feed the tracker

	@Subscribe
	public void onInteractingChanged(InteractingChanged event)
	{
		tracker.onInteractingChanged(event.getSource(), event.getTarget());
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		tracker.onAnimationChanged(event.getActor());
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		tracker.onHitsplat(event.getActor(), event.getHitsplat().isMine());
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tracker.onGameTick(config.hideAfter());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		tracker.onDespawn(event.getNpc());
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		tracker.onClientTick();
		List<BarData> bars = barDataBuilder.buildAll();
		bars.stream().min(GroupAssigner.SINGLE_BAR_ORDER).map(BarData::getName)
			.filter(name -> !name.isEmpty()).ifPresent(name -> lastOpponentName = name);
		GroupAssigner.Result result = GroupAssigner.assign(bars, groupStore.getGroups());
		customGroupBars = result.byGroup;
		defaultGroupBars = GroupAssigner.selectDefault(result.unassigned,
			config.multiCombat(), config.trackMode(), config.sortMode(), config.maxBars());
	}

	List<PlacedBar> getCustomGroupBars(String groupId)
	{
		List<PlacedBar> bars = customGroupBars.get(groupId);
		return bars != null ? bars : Collections.emptyList();
	}

	// The game's boss bar is always replaced by ours

	@Subscribe
	public void onScriptPreFired(ScriptPreFired event)
	{
		// Hand the game's update script the bar as the game left it, so it decides what is visible
		if (event.getScriptId() == ScriptID.HP_HUD_UPDATE)
		{
			bossBar.restore();
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() == ScriptID.HP_HUD_UPDATE)
		{
			bossBar.update();
		}
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		bossBar.update();
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.HPBAR_HUD_BOSS_DISABLED)
		{
			warnIfGameSettingOff();
		}
	}

	/**
	 * Without the game's boss bar, boss HP is only approximate, so tell the player once per session.
	 */
	private void warnIfGameSettingOff()
	{
		if (warnedGameSetting || client.getGameState() != GameState.LOGGED_IN || !bossBar.isGameSettingOff())
		{
			return;
		}
		warnedGameSetting = true;
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
			"Better Opponent Information: turn on the boss health bar in the game's settings for exact boss HP."
				+ " The plugin hides the game's bar and shows its own.", null);
	}

	// Appearance

	/**
	 * @return the appearance for a bar in a custom group: its own overrides, then the group's, then global.
	 * Only called from the client thread.
	 */
	BarAppearance getAppearance(HpGroup group, GroupMember member)
	{
		List<HpGroup> groups = groupStore.getGroups();
		BarAppearance base = appearance;
		if (groups != appearanceGroups || base != appearanceBase)
		{
			appearanceCache.clear();
			appearanceGroups = groups;
			appearanceBase = base;
		}

		BarAppearance groupAppearance = appearanceCache.computeIfAbsent(group, g -> base.with(group.getDefaults()));
		if (member == null)
		{
			return groupAppearance;
		}
		return appearanceCache.computeIfAbsent(member, m -> groupAppearance.with(member.getOverrides()));
	}

	// Breakpoints

	/**
	 * @return the bar's own breakpoints if set, else the global list's entry for this name
	 */
	float[] getBreakpoints(String name, BarAppearance barAppearance)
	{
		if (barAppearance.getBreakpoints() != null)
		{
			return barAppearance.getBreakpoints();
		}
		if (name == null)
		{
			return Breakpoints.NONE;
		}
		float[] values = breakpoints.get(Breakpoints.normalizeName(name));
		if (values != null)
		{
			return values;
		}
		if (config.preview() && PreviewBars.PREVIEW_BOSS.equals(name))
		{
			// Sample breakpoints so the gap setting can be previewed
			return PreviewBars.PREVIEW_BREAKPOINTS;
		}
		return Breakpoints.NONE;
	}

	private void loadBreakpoints()
	{
		breakpoints = Breakpoints.parse(config.breakpoints());
	}

	/**
	 * Toolbar icon drawn in code: a small health bar, so no image file is needed.
	 */
	private static BufferedImage createIcon()
	{
		BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try
		{
			g.setColor(Color.BLACK);
			g.fillRect(0, 3, 16, 5);
			g.fillRect(0, 9, 16, 5);
			g.setColor(new Color(0, 160, 60));
			g.fillRect(1, 4, 10, 3);
			g.fillRect(1, 10, 6, 3);
			g.setColor(new Color(150, 20, 20));
			g.fillRect(11, 4, 4, 3);
			g.fillRect(7, 10, 8, 3);
		}
		finally
		{
			g.dispose();
		}
		return image;
	}
}
