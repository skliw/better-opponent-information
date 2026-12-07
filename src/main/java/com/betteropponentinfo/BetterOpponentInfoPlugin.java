package com.betteropponentinfo;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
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
import net.runelite.api.NPC;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.HitsplatID;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.party.WSClient;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Better Opponent Information",
	description = "Customizable health bars for the NPCs, bosses and players you're fighting",
	tags = {"combat", "health", "hitpoints", "hp", "bar", "opponent", "boss", "npc", "pvm", "overlay", "multi", "group", "pvp"}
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
	private TobBossBar tobBossBar;

	@Inject
	private BarDataBuilder barDataBuilder;

	@Inject
	private QueuedDamageTracker queuedDamage;

	@Inject
	private XpMultipliers xpMultipliers;

	@Inject
	private PartyQueuedDamage partyQueuedDamage;

	@Inject
	private WSClient wsClient;

	@Inject
	private GroupStore groupStore;

	@Inject
	private PluginManager pluginManager;

	@Inject
	private SettingsTransfer settingsTransfer;

	@Inject
	private ShapedBarRenderer renderer;

	@Inject
	private Gson gson;

	@Inject
	private GameHealthBars gameHealthBars;

	private DefaultGroupOverlay defaultGroupOverlay;
	private NameplateOverlay nameplateOverlay;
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

	// NPC lists, read from config; replaced (not changed) when edited
	private volatile NpcFilter barAllow = NpcFilter.EMPTY;
	private volatile NpcFilter barDeny = NpcFilter.EMPTY;
	@Getter(AccessLevel.PACKAGE)
	private volatile NpcFilter nameplateAllow = NpcFilter.EMPTY;
	@Getter(AccessLevel.PACKAGE)
	private volatile NpcFilter nameplateDeny = NpcFilter.EMPTY;
	// Changes identity whenever the nameplate lists change, so cached decisions are dropped
	@Getter(AccessLevel.PACKAGE)
	private volatile Object nameplateLists = new Object();

	// HP bars style: the HP bars card's own overrides on top of the global appearance. Groups build on it.
	private volatile BarOverrides barsOverrides = new BarOverrides();
	private BarAppearance barsAppearance;
	private BarAppearance barsAppearanceBase;
	private BarOverrides barsAppearanceOverrides;

	// Nameplate style: its own overrides on top of the nameplate preset and the global appearance
	private volatile BarOverrides nameplateOverrides = new BarOverrides();
	private BarAppearance nameplateAppearance;
	private BarAppearance nameplateAppearanceBase;
	private BarOverrides nameplateAppearanceOverrides;
	// The player's own nameplate: its style on top of the nameplate appearance
	private volatile BarOverrides selfOverrides = new BarOverrides();
	private BarAppearance selfAppearance;
	private BarAppearance selfAppearanceBase;
	private BarOverrides selfAppearanceOverrides;
	// Other players' nameplates: their style on top of the nameplate appearance
	private volatile BarOverrides othersOverrides = new BarOverrides();
	private BarAppearance othersAppearance;
	private BarAppearance othersAppearanceBase;
	private BarOverrides othersAppearanceOverrides;

	// Per-group nameplate appearances, and the groups that have frames; rebuilt when groups change
	private final Map<HpGroup, BarAppearance> groupNameplateAppearances = new IdentityHashMap<>();
	private BarAppearance groupNameplateBase;
	private List<HpGroup> groupNameplateGroups;
	private volatile List<HpGroup> framedGroups = Collections.emptyList();
	private volatile List<HpGroup> framedSource;

	// Group lookup for nameplates, rebuilt when groups change
	private GroupAssigner.Index groupIndex;
	private List<HpGroup> groupIndexGroups;

	// Only warn once per session that the game's boss bar setting is off
	private boolean warnedGameSetting;

	// Name of the opponent being fought, or last fought, for the panel's "Add current opponent" button
	private volatile String lastOpponentName;

	private static final int RECENT_OPPONENTS = 30;
	private static final long RECENT_MATCH_MILLIS = 5 * 60 * 1000;
	// Recently seen opponent names, newest first; replaced (not changed) so the panel can read it from Swing
	private volatile List<String> recentOpponents = Collections.emptyList();
	// Group member ("groupId:index") to when it last matched an opponent
	private final Map<String, Long> memberMatches = new ConcurrentHashMap<>();
	private volatile boolean panelOpen;
	private boolean tippedOpponentInfo;
	// Bars built on the last client tick, for recording names and matches once per game tick
	private List<BarData> lastBuiltBars = Collections.emptyList();

	@Override
	protected void startUp()
	{
		migrateSettings();
		appearance = BarAppearance.from(config);
		loadBreakpoints();
		loadLists();
		loadNameplateStyle();
		partyQueuedDamage.setSharing(config.shareQueuedDamage());

		xpMultipliers.load();
		wsClient.registerMessage(QueuedHitUpdate.class);
		groupStore.load();
		groupStore.addListener(this);

		defaultGroupOverlay = new DefaultGroupOverlay(this, config, configManager, overlayManager, renderer);
		overlayManager.add(defaultGroupOverlay);
		nameplateOverlay = new NameplateOverlay(this, config, client, tracker, bossBar, barDataBuilder, renderer,
			gameHealthBars);
		overlayManager.add(nameplateOverlay);
		clientThread.invoke(this::addSpawnedNpcs);
		clientThread.invoke(this::updateGameHealthBars);
		syncCustomOverlays();
		clientThread.invoke(this::rescanNearby);

		panel = new GroupsPanel(this, groupStore, colorPickerManager, configManager, config, settingsTransfer);
		navigationButton = NavigationButton.builder()
			.tooltip("Better Opponent Information")
			.icon(createIcon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigationButton);

		warnedGameSetting = false;
		clientThread.invoke(this::warnIfGameSettingOff);
		tippedOpponentInfo = false;
		clientThread.invoke(this::tipIfOpponentInfoOn);
	}

	@Override
	protected void shutDown()
	{
		wsClient.unregisterMessage(QueuedHitUpdate.class);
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
		overlayManager.remove(nameplateOverlay);
		NameplateOverlay nameplates = nameplateOverlay;
		nameplateOverlay = null;
		clientThread.invoke(nameplates::clear);
		clientThread.invoke(() -> gameHealthBars.setHidden(false));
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
			tobBossBar.restore();
			queuedDamage.reset();
			partyQueuedDamage.clear();
		});
	}

	@Provides
	BetterOpponentInfoConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BetterOpponentInfoConfig.class);
	}

	boolean isPreview()
	{
		return config.preview() || (panelOpen && config.autoPreview());
	}

	void setPanelOpen(boolean open)
	{
		panelOpen = open;
	}

	/**
	 * The user has moved or resized a frame, so the "hold Alt" hint is no longer needed.
	 */
	void markDragHintSeen()
	{
		if (!config.dragHintSeen())
		{
			configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, "dragHintSeen", true);
		}
	}

	boolean isDragHintSeen()
	{
		return config.dragHintSeen();
	}

	String getLastOpponentName()
	{
		return lastOpponentName;
	}

	/**
	 * @return names of opponents seen recently, newest first, for member name suggestions
	 */
	List<String> getRecentOpponents()
	{
		return recentOpponents;
	}

	/**
	 * @return true if this group member matched an opponent in the last few minutes
	 */
	boolean wasMatchedRecently(String groupId, int memberIndex)
	{
		Long when = memberMatches.get(groupId + ':' + memberIndex);
		return when != null && System.currentTimeMillis() - when < RECENT_MATCH_MILLIS;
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
		loadLists();
		partyQueuedDamage.setSharing(config.shareQueuedDamage());
		clientThread.invoke(this::updateGameHealthBars);
		if (BetterOpponentInfoConfig.NAMEPLATE_STYLE_KEY.equals(event.getKey())
			|| BetterOpponentInfoConfig.BARS_STYLE_KEY.equals(event.getKey())
			|| BetterOpponentInfoConfig.SELF_STYLE_KEY.equals(event.getKey())
			|| BetterOpponentInfoConfig.OTHERS_STYLE_KEY.equals(event.getKey()))
		{
			loadNameplateStyle();
		}
		if (BetterOpponentInfoConfig.BREAKPOINTS_KEY.equals(event.getKey()))
		{
			loadBreakpoints();
		}
		if (panel != null)
		{
			panel.settingChanged(event.getKey());
		}
	}

	@Override
	public void groupsChanged(GroupStore.Change change, Object source)
	{
		if (change == GroupStore.Change.STRUCTURE)
		{
			syncCustomOverlays();
			clientThread.invoke(this::rescanNearby);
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
				queuedDamage.reset();
				partyQueuedDamage.clear();
				defaultGroupBars = Collections.emptyList();
				customGroupBars = Collections.emptyMap();
				if (nameplateOverlay != null)
				{
					nameplateOverlay.clear();
				}
				break;
			case LOGGED_IN:
				updateGameHealthBars();
				tipIfOpponentInfoOn();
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
		queuedDamage.onAnimationChanged(event.getActor());
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		tracker.onHitsplat(event.getActor(), event.getHitsplat().isMine());
		queuedDamage.onHitsplat(event.getActor(), event.getHitsplat().isMine(), event.getHitsplat().getAmount(),
			event.getHitsplat().getHitsplatType() == HitsplatID.HEAL);
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		// Keep opponents for the longest "keep bars" time of any group; each group drops its own older bars
		int keepSeconds = config.keepBarsSeconds();
		for (HpGroup group : groupStore.getGroups())
		{
			keepSeconds = Math.max(keepSeconds, group.getKeepBarsSeconds());
		}
		tracker.onGameTick(GroupAssigner.secondsToTicks(keepSeconds));
		queuedDamage.onGameTick();
		partyQueuedDamage.onGameTick();
		if (config.showPartyTargets())
		{
			trackPartyTargets();
		}
		recordRecent();
	}

	/**
	 * Track the NPCs nearby party members are attacking, so they get bars too. This works whether or not they run this
	 * plugin: it only looks at what their character is interacting with, which the game shows everyone.
	 */
	private void trackPartyTargets()
	{
		Player local = client.getLocalPlayer();
		if (local == null || client.getTopLevelWorldView() == null || !partyQueuedDamage.isInParty())
		{
			return;
		}
		for (Player player : client.getTopLevelWorldView().players())
		{
			if (player != null && player != local && player.getInteracting() instanceof NPC
				&& partyQueuedDamage.isMember(player.getName()))
			{
				tracker.onPartyFighting((NPC) player.getInteracting());
			}
		}
	}

	/**
	 * Remember opponent names for member name suggestions, and which group members matched, for the panel.
	 */
	private void recordRecent()
	{
		List<String> updated = null;
		for (BarData bar : lastBuiltBars)
		{
			String name = bar.getName();
			if (name == null || name.isEmpty())
			{
				continue;
			}
			List<String> current = updated != null ? updated : recentOpponents;
			if (!current.isEmpty() && current.get(0).equals(name) || updated == null && current.contains(name) && lastBuiltBars.size() > 1)
			{
				// Already known; with several bars, don't reshuffle the list every tick
				continue;
			}
			if (updated == null)
			{
				updated = new ArrayList<>(recentOpponents);
			}
			updated.remove(name);
			updated.add(0, name);
			while (updated.size() > RECENT_OPPONENTS)
			{
				updated.remove(updated.size() - 1);
			}
		}
		if (updated != null)
		{
			recentOpponents = Collections.unmodifiableList(updated);
		}

		long now = System.currentTimeMillis();
		for (HpGroup group : groupStore.getGroups())
		{
			for (PlacedBar placed : getCustomGroupBars(group.getId()))
			{
				int index = group.getMembers().indexOf(placed.getMember());
				if (index >= 0)
				{
					memberMatches.put(group.getId() + ':' + index, now);
				}
			}
		}
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		NPC npc = event.getNpc();
		if (nameplateOverlay != null)
		{
			nameplateOverlay.add(npc);
		}
		if (GroupAssigner.showsNearby(framedGroups(), BarDataBuilder.displayName(npc)))
		{
			tracker.setNearby(npc, true);
		}
	}

	/**
	 * Re-check which nearby NPCs groups want shown while nearby, after groups change. Runs once per change, not per
	 * tick.
	 */
	private void rescanNearby()
	{
		if (client.getTopLevelWorldView() == null)
		{
			return;
		}
		List<HpGroup> groups = framedGroups();
		for (NPC npc : client.getTopLevelWorldView().npcs())
		{
			tracker.setNearby(npc, GroupAssigner.showsNearby(groups, BarDataBuilder.displayName(npc)));
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		tracker.onDespawn(event.getNpc());
		if (nameplateOverlay != null)
		{
			nameplateOverlay.remove(event.getNpc());
		}
		queuedDamage.onDespawn(event.getNpc());
		partyQueuedDamage.onDespawn(event.getNpc());
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned event)
	{
		tracker.onDespawn(event.getPlayer());
		queuedDamage.onDespawn(event.getPlayer());
	}

	@Subscribe
	public void onQueuedHitUpdate(QueuedHitUpdate update)
	{
		// Party messages can arrive off the client thread
		clientThread.invokeLater(() ->
		{
			if (partyQueuedDamage.onUpdate(update) && config.showPartyTargets() && client.getTopLevelWorldView() != null)
			{
				tracker.onPartyFighting(client.getTopLevelWorldView().npcs().byIndex(update.getNpcIndex()));
			}
		});
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		queuedDamage.onStatChanged(event.getSkill(), event.getXp());
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		tracker.onClientTick();
		List<BarData> bars = barDataBuilder.buildAll();
		dropDeadBars(bars);
		lastBuiltBars = bars;
		bars.stream().min(GroupAssigner.SINGLE_BAR_ORDER).map(BarData::getName)
			.filter(name -> !name.isEmpty()).ifPresent(name -> lastOpponentName = name);
		int tick = tracker.getTickCount();
		GroupAssigner.Result result = GroupAssigner.assign(bars, framedGroups(), tick);
		customGroupBars = result.byGroup;
		int keepSeconds = config.keepBarsSeconds();
		result.unassigned.removeIf(bar -> !GroupAssigner.isRecent(bar, keepSeconds, tick));
		NpcFilter allow = barAllow;
		NpcFilter deny = barDeny;
		if (!allow.isEmpty() || !deny.isEmpty())
		{
			result.unassigned.removeIf(bar -> !NpcFilter.allows(allow, deny, bar.getName(), bar.getNpcId()));
		}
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
			updateBossBar();
		}
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		updateBossBar();
	}

	/**
	 * Hide the game's boss bar only while our bars are on and set to replace it; otherwise hand it back.
	 */
	private void updateBossBar()
	{
		if (config.showBars() && config.replaceBossBar())
		{
			bossBar.update();
			// The Theatre of Blood has its own boss bar; ours replaces it for as long as it shows a boss's health
			tobBossBar.update(tobBossBar.isPercentShowing());
		}
		else
		{
			bossBar.restore();
			tobBossBar.restore();
		}
	}

	boolean isBarsEnabled()
	{
		return config.showBars();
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
		if (warnedGameSetting || client.getGameState() != GameState.LOGGED_IN || !config.showBars() || !bossBar.isGameSettingOff())
		{
			return;
		}
		warnedGameSetting = true;
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
			"Better Opponent Information: turn on the boss health bar in the game's settings for exact boss HP."
				+ " The plugin hides the game's bar and shows its own.", null);
	}

	/**
	 * Opponent Information draws its own overlay, so tell the player once per session that both are on.
	 */
	private void tipIfOpponentInfoOn()
	{
		if (tippedOpponentInfo || client.getGameState() != GameState.LOGGED_IN || !config.showBars())
		{
			return;
		}
		for (Plugin plugin : pluginManager.getPlugins())
		{
			if ("OpponentInfoPlugin".equals(plugin.getClass().getSimpleName()) && pluginManager.isPluginEnabled(plugin))
			{
				tippedOpponentInfo = true;
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
					"Better Opponent Information: Opponent Information is also on, so you may see two health bars."
						+ " Turn it off in the plugin list if you only want ours.", null);
				return;
			}
		}
	}

	/**
	 * Settings from older versions: "Hide after" was in ticks, "Keep bars" is in seconds.
	 */
	private void migrateSettings()
	{
		migratePartyColors();
		String ticks = configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, BetterOpponentInfoConfig.OLD_HIDE_AFTER_KEY);
		if (ticks == null)
		{
			return;
		}
		Integer seconds = GlobalSettings.secondsFromTicks(ticks);
		if (seconds != null)
		{
			configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, BetterOpponentInfoConfig.KEEP_BARS_KEY, seconds);
		}
		configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, BetterOpponentInfoConfig.OLD_HIDE_AFTER_KEY);
	}

	/**
	 * Settings from older versions: party colours had a mode (Per member / One color) plus a colour. Now a party colour
	 * that is set means one colour, and none means a colour per member.
	 */
	private void migratePartyColors()
	{
		String mode = configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, BetterOpponentInfoConfig.OLD_PARTY_COLORS_KEY);
		if (mode == null)
		{
			return;
		}
		String color = configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, "partyColor");
		if ("ONE_COLOR".equals(mode))
		{
			if (color == null)
			{
				// The old default colour
				configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, "partyColor", PartyColors.PALETTE[0]);
			}
		}
		else if (color != null)
		{
			configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, "partyColor");
		}
		configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, BetterOpponentInfoConfig.OLD_PARTY_COLORS_KEY);
	}

	// Appearance

	/**
	 * @return the appearance for a bar in a custom group: its own overrides, then the group's, then the HP bars card's.
	 * Only called from the client thread.
	 */
	BarAppearance getAppearance(HpGroup group, GroupMember member)
	{
		List<HpGroup> groups = groupStore.getGroups();
		BarAppearance base = getBarsAppearance();
		if (groups != appearanceGroups || base != appearanceBase)
		{
			appearanceCache.clear();
			appearanceGroups = groups;
			appearanceBase = base;
		}

		BarAppearance groupAppearance = appearanceCache.computeIfAbsent(group, g -> base.with(group.getDefaults()).toBuilder()
			.showQueued(group.isShowQueuedDamage())
			.showParty(group.isShowPartyDamage())
			.build());
		if (member == null)
		{
			return groupAppearance;
		}
		return appearanceCache.computeIfAbsent(member, m -> groupAppearance.with(member.getOverrides()));
	}

	// Nameplates and NPC lists

	/**
	 * How nameplates look before the player styles them: small, with HP above the bar and the engaged marker before
	 * it. Global settings fill in everything else.
	 */
	static final BarOverrides NAMEPLATE_PRESET = new BarOverrides();

	static
	{
		NAMEPLATE_PRESET.setNamePosition(TextPosition.HIDDEN);
		NAMEPLATE_PRESET.setLevelPosition(TextPosition.HIDDEN);
		NAMEPLATE_PRESET.setMarkerPosition(TextPosition.ABOVE_CENTER);
		NAMEPLATE_PRESET.setHpPosition(TextPosition.ABOVE_CENTER);
		NAMEPLATE_PRESET.setHpFormat(HpDisplay.PERCENTAGE);
		NAMEPLATE_PRESET.setNameSize(12);
		NAMEPLATE_PRESET.setHpSize(12);
		NAMEPLATE_PRESET.setBorderWidth(1);
	}

	private String loadedBarAllow;
	private String loadedBarDeny;
	private String loadedNameplateAllow;
	private String loadedNameplateDeny;

	/**
	 * Read the NPC lists, re-parsing only those that changed.
	 */
	private void loadLists()
	{
		String text = config.barAllowList();
		if (!text.equals(loadedBarAllow))
		{
			loadedBarAllow = text;
			barAllow = NpcFilter.parse(text);
		}
		text = config.barDenyList();
		if (!text.equals(loadedBarDeny))
		{
			loadedBarDeny = text;
			barDeny = NpcFilter.parse(text);
		}
		boolean changed = false;
		text = config.nameplateAllowList();
		if (!text.equals(loadedNameplateAllow))
		{
			loadedNameplateAllow = text;
			nameplateAllow = NpcFilter.parse(text);
			changed = true;
		}
		text = config.nameplateDenyList();
		if (!text.equals(loadedNameplateDeny))
		{
			loadedNameplateDeny = text;
			nameplateDeny = NpcFilter.parse(text);
			changed = true;
		}
		if (changed)
		{
			nameplateLists = new Object();
		}
	}

	private void loadNameplateStyle()
	{
		nameplateOverrides = parseNameplateStyle(gson, config.nameplateStyle());
		selfOverrides = parseNameplateStyle(gson, config.nameplateSelfStyle());
		othersOverrides = parseNameplateStyle(gson, config.nameplateOthersStyle());
		barsOverrides = parseNameplateStyle(gson, config.barsStyle());
	}

	/**
	 * @return the nameplate style saved as JSON, or no overrides if there is none or it can't be read
	 */
	static BarOverrides parseNameplateStyle(Gson gson, String json)
	{
		if (json == null || json.trim().isEmpty())
		{
			return new BarOverrides();
		}
		try
		{
			BarOverrides parsed = gson.fromJson(json, BarOverrides.class);
			return parsed != null ? parsed : new BarOverrides();
		}
		catch (JsonParseException e)
		{
			log.debug("Could not read the nameplate style", e);
			return new BarOverrides();
		}
	}

	/**
	 * @return a copy of the HP bars card's style, for the panel to edit
	 */
	BarOverrides getBarsOverrides()
	{
		return barsOverrides.copy();
	}

	/**
	 * Save the HP bars card's style; no overrides clears it.
	 */
	void saveBarsStyle(BarOverrides style)
	{
		saveStyle(BetterOpponentInfoConfig.BARS_STYLE_KEY, style);
	}

	/**
	 * @return the appearance of bars in the HP bars card: global settings, then the card's own style. Groups start
	 * from this too.
	 */
	BarAppearance getBarsAppearance()
	{
		BarAppearance base = appearance;
		BarOverrides overrides = barsOverrides;
		if (base != barsAppearanceBase || overrides != barsAppearanceOverrides)
		{
			barsAppearanceBase = base;
			barsAppearanceOverrides = overrides;
			barsAppearance = base.with(overrides);
		}
		return barsAppearance;
	}

	/**
	 * @return a copy of the player's nameplate style, for the panel to edit
	 */
	BarOverrides getNameplateOverrides()
	{
		return nameplateOverrides.copy();
	}

	/**
	 * Save the nameplate style; no overrides clears it.
	 */
	void saveNameplateStyle(BarOverrides style)
	{
		saveStyle(BetterOpponentInfoConfig.NAMEPLATE_STYLE_KEY, style);
	}

	/**
	 * @return a copy of the style of the player's own nameplate, for the panel to edit
	 */
	BarOverrides getSelfNameplateOverrides()
	{
		return selfOverrides.copy();
	}

	/**
	 * Save the style of the player's own nameplate; no overrides clears it.
	 */
	void saveSelfNameplateStyle(BarOverrides style)
	{
		saveStyle(BetterOpponentInfoConfig.SELF_STYLE_KEY, style);
	}

	private void saveStyle(String key, BarOverrides style)
	{
		if (style.isEmpty())
		{
			configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, key);
		}
		else
		{
			configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, key, gson.toJson(style));
		}
	}

	/**
	 * @return the appearance of the player's own nameplate: the nameplate appearance, then its own style
	 */
	BarAppearance getSelfNameplateAppearance()
	{
		BarAppearance base = getNameplateAppearance();
		BarOverrides overrides = selfOverrides;
		if (base != selfAppearanceBase || overrides != selfAppearanceOverrides)
		{
			selfAppearanceBase = base;
			selfAppearanceOverrides = overrides;
			selfAppearance = base.with(overrides);
		}
		return selfAppearance;
	}

	/**
	 * @return a copy of the style of other players' nameplates, for the panel to edit
	 */
	BarOverrides getOthersNameplateOverrides()
	{
		return othersOverrides.copy();
	}

	/**
	 * Save the style of other players' nameplates; no overrides clears it.
	 */
	void saveOthersNameplateStyle(BarOverrides style)
	{
		saveStyle(BetterOpponentInfoConfig.OTHERS_STYLE_KEY, style);
	}

	/**
	 * @return the appearance of other players' nameplates: the nameplate appearance, then their own style. Their combat
	 * level is never shown.
	 */
	BarAppearance getOthersNameplateAppearance()
	{
		BarAppearance base = getNameplateAppearance();
		BarOverrides overrides = othersOverrides;
		if (base != othersAppearanceBase || overrides != othersAppearanceOverrides)
		{
			othersAppearanceBase = base;
			othersAppearanceOverrides = overrides;
			othersAppearance = base.with(overrides).toBuilder().levelPosition(TextPosition.HIDDEN).build();
		}
		return othersAppearance;
	}

	/**
	 * @return true if this player is in the player's RuneLite party
	 */
	boolean isPartyMember(String name)
	{
		return partyQueuedDamage.isMember(name);
	}

	/**
	 * @return true if player nameplates are on and would show over the player or anyone else
	 */
	boolean playerNameplatesActive()
	{
		return config.playerNameplates() && (config.nameplateSelf() || config.nameplateOthers() != OtherPlayersMode.OFF);
	}

	/**
	 * @return the nameplate appearance: global settings, then the nameplate preset, then the player's nameplate style
	 */
	BarAppearance getNameplateAppearance()
	{
		BarAppearance base = appearance;
		BarOverrides overrides = nameplateOverrides;
		if (base != nameplateAppearanceBase || overrides != nameplateAppearanceOverrides)
		{
			nameplateAppearanceBase = base;
			nameplateAppearanceOverrides = overrides;
			nameplateAppearance = base.with(NAMEPLATE_PRESET).with(overrides);
		}
		return nameplateAppearance;
	}

	/**
	 * @return a lookup of which group takes an NPC, rebuilt when groups change. Client thread only.
	 */
	GroupAssigner.Index getGroupIndex()
	{
		List<HpGroup> groups = groupStore.getGroups();
		if (groups != groupIndexGroups)
		{
			groupIndexGroups = groups;
			groupIndex = GroupAssigner.index(groups);
		}
		return groupIndex;
	}

	/**
	 * Nameplates track NPCs from spawn events; pick up the ones already there when the plugin starts.
	 */
	private void addSpawnedNpcs()
	{
		if (nameplateOverlay == null || client.getTopLevelWorldView() == null)
		{
			return;
		}
		for (NPC npc : client.getTopLevelWorldView().npcs())
		{
			nameplateOverlay.addExisting(npc);
		}
	}

	/**
	 * Hide the game's overhead health bars while NPC or player nameplates are on and the player asked for it.
	 * With only player nameplates on, the overlay draws copies of the game's bars over everyone else. Client thread only.
	 */
	private void updateGameHealthBars()
	{
		gameHealthBars.setHidden(config.hideGameHpBars() && (config.nameplates() || playerNameplatesActive()));
	}

	/**
	 * @return the nameplate appearance for an NPC in this group (null for none): the group's nameplate style on top
	 * of the NPC nameplates card's
	 */
	BarAppearance getNameplateAppearance(HpGroup group)
	{
		BarAppearance base = getNameplateAppearance();
		if (group == null || group.getNameplateStyle().isEmpty())
		{
			return base;
		}
		List<HpGroup> groups = groupStore.getGroups();
		if (base != groupNameplateBase || groups != groupNameplateGroups)
		{
			groupNameplateAppearances.clear();
			groupNameplateBase = base;
			groupNameplateGroups = groups;
		}
		return groupNameplateAppearances.computeIfAbsent(group, g -> base.with(g.getNameplateStyle()));
	}

	/**
	 * Leave out bars of dead opponents that their frame hides at once, or has finished fading.
	 */
	private void dropDeadBars(List<BarData> bars)
	{
		long now = System.currentTimeMillis();
		GroupAssigner.Index index = null;
		for (java.util.Iterator<BarData> it = bars.iterator(); it.hasNext(); )
		{
			BarData bar = it.next();
			if (bar.getDiedAt() == 0)
			{
				continue;
			}
			if (index == null)
			{
				index = GroupAssigner.index(framedGroups());
			}
			HpGroup group = index.findGroup(bar);
			DeathMode mode = group != null ? group.getDeath() : config.barDeath();
			int fade = group != null ? group.getFadeMs() : config.barFadeMs();
			if (mode == DeathMode.HIDE || mode == DeathMode.FADE && now - bar.getDiedAt() >= fade)
			{
				it.remove();
			}
		}
	}

	/**
	 * @return groups that have a frame. Groups with Show frame off only style nameplates, so their opponents' bars stay
	 * in the Default group.
	 */
	private List<HpGroup> framedGroups()
	{
		List<HpGroup> groups = groupStore.getGroups();
		if (groups != framedSource)
		{
			List<HpGroup> framed = new ArrayList<>();
			for (HpGroup group : groups)
			{
				if (group.isShowFrame())
				{
					framed.add(group);
				}
			}
			framedGroups = Collections.unmodifiableList(framed);
			framedSource = groups;
		}
		return framedGroups;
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
		if (isPreview() && PreviewBars.PREVIEW_BOSS.equals(name))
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
