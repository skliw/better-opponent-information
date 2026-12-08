package com.opponenthealthbars;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.party.WSClient;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Opponent Health Bars",
	description = "Customizable health bars for the NPCs, bosses and players you're fighting",
	tags = {"combat", "health", "hitpoints", "hp", "bar", "opponent", "boss", "npc", "pvm", "overlay", "multi", "pvp"}
)
public class OpponentHealthBarsPlugin extends Plugin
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
	private OpponentHealthBarsConfig config;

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
	private PluginManager pluginManager;

	@Inject
	private ShapedBarRenderer renderer;

	@Inject
	private Gson gson;

	@Inject
	private MaxHpEstimator estimator;

	@Inject
	private ChargeTracker chargeTracker;

	@Inject
	private NpcHitpoints npcHitpoints;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ColorPickerManager colorPickerManager;

	private StylePanel stylePanel;
	private NavigationButton navigationButton;

	// Whether the side panel is showing, so Preview can point to it when it is not
	@Getter(AccessLevel.PACKAGE)
	private volatile boolean stylePanelOpen;

	private HealthBarsOverlay overlay;

	// Rebuilt every client tick, read by the overlay on the same thread
	@Getter(AccessLevel.PACKAGE)
	private List<BarData> bars = Collections.emptyList();

	@Getter(AccessLevel.PACKAGE)
	private volatile BarAppearance appearance;

	private volatile Map<String, float[]> breakpoints = Collections.emptyMap();

	// NPC lists, read from config; replaced (not changed) when edited
	private volatile NpcFilter barAllow = NpcFilter.EMPTY;
	private volatile NpcFilter barDeny = NpcFilter.EMPTY;
	private String loadedBarAllow;
	private String loadedBarDeny;

	// Only tell the player once per session
	private boolean warnedGameSetting;
	private boolean tippedOpponentInfo;

	// Setup problems, shown in Preview; set on the client thread, read by the overlay
	private volatile boolean bossSettingOff;
	private volatile boolean opponentInfoOn;

	@Override
	protected void startUp()
	{
		LegacySettings.migrate(configManager, gson);
		appearance = BarAppearance.from(config);
		loadBreakpoints();
		loadLists();
		partyQueuedDamage.setSharing(config.shareQueuedDamage());

		xpMultipliers.load();
		wsClient.registerMessage(QueuedHitUpdate.class);

		overlay = new HealthBarsOverlay(this, config, configManager, overlayManager, renderer);
		overlayManager.add(overlay);

		stylePanel = new StylePanel(config, configManager, colorPickerManager, open -> stylePanelOpen = open);
		navigationButton = NavigationButton.builder()
			.tooltip("Opponent Health Bars")
			.icon(createIcon())
			.priority(7)
			.panel(stylePanel)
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
		overlayManager.remove(overlay);
		overlay = null;
		clientToolbar.removeNavigation(navigationButton);
		navigationButton = null;
		stylePanel = null;
		stylePanelOpen = false;

		bars = Collections.emptyList();
		clientThread.invoke(() ->
		{
			tracker.clear();
			bossBar.restore();
			estimator.clear();
			chargeTracker.clear();
			tobBossBar.restore();
			queuedDamage.reset();
			partyQueuedDamage.clear();
		});
	}

	@Provides
	OpponentHealthBarsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(OpponentHealthBarsConfig.class);
	}

	/**
	 * The user has moved or resized the frame, so the "hold Alt" hint is no longer needed.
	 */
	void markDragHintSeen()
	{
		if (!config.dragHintSeen())
		{
			configManager.setConfiguration(OpponentHealthBarsConfig.GROUP, "dragHintSeen", true);
		}
	}

	boolean isDragHintSeen()
	{
		return config.dragHintSeen();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!OpponentHealthBarsConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if (stylePanel != null)
		{
			stylePanel.settingChanged(event.getKey());
		}
		appearance = BarAppearance.from(config);
		loadLists();
		partyQueuedDamage.setSharing(config.shareQueuedDamage());
		if (OpponentHealthBarsConfig.BREAKPOINTS_KEY.equals(event.getKey()))
		{
			loadBreakpoints();
		}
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
				bars = Collections.emptyList();
				estimator.clear();
				chargeTracker.clear();
				break;
			case LOGGED_IN:
				warnIfGameSettingOff();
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
		if (event.getActor() instanceof NPC)
		{
			chargeTracker.onHitsplat((NPC) event.getActor(), event.getHitsplat().getAmount(),
				event.getHitsplat().getHitsplatType());
		}
		if (event.getActor() instanceof NPC && event.getHitsplat().getAmount() > 0)
		{
			NPC npc = (NPC) event.getActor();
			if (!SpecialBars.isMeter(npc.getId()) && npcHitpoints.maxHp(npc) == null)
			{
				estimator.onHitsplat(npc, event.getHitsplat().getAmount(),
					event.getHitsplat().getHitsplatType() == HitsplatID.HEAL);
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tracker.onGameTick(BarSelector.secondsToTicks(config.keepBarsSeconds()));
		estimator.onGameTick();
		chargeTracker.onGameTick(tracker.getOpponents());
		queuedDamage.onGameTick();
		partyQueuedDamage.onGameTick();
		if (config.showPartyTargets())
		{
			trackPartyTargets();
		}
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

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		tracker.onDespawn(event.getNpc());
		estimator.onDespawn(event.getNpc());
		chargeTracker.onDespawn(event.getNpc());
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
		bossBar.logChanges();
		List<BarData> built = barDataBuilder.buildAll();
		dropDeadBars(built);
		int tick = tracker.getTickCount();
		int keepSeconds = config.keepBarsSeconds();
		NpcFilter allow = barAllow;
		NpcFilter deny = barDeny;
		built.removeIf(bar -> !BarSelector.isRecent(bar, keepSeconds, tick)
			|| !NpcFilter.allows(allow, deny, bar.getName(), bar.getNpcId()));
		bars = BarSelector.select(built, config.multiCombat(), config.trackMode(), config.sortMode(), config.maxBars());
	}

	/**
	 * Leave out bars of dead opponents that are hidden at once, or have finished fading.
	 */
	private void dropDeadBars(List<BarData> bars)
	{
		long now = System.currentTimeMillis();
		DeathMode mode = config.barDeath();
		int fade = config.barFadeMs();
		for (Iterator<BarData> it = bars.iterator(); it.hasNext(); )
		{
			BarData bar = it.next();
			if (bar.getDiedAt() != 0 && (mode == DeathMode.HIDE || mode == DeathMode.FADE && now - bar.getDiedAt() >= fade))
			{
				it.remove();
			}
		}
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
		if (config.replaceBossBar())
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
		bossSettingOff = client.getGameState() == GameState.LOGGED_IN && bossBar.isGameSettingOff();
		if (warnedGameSetting || !bossSettingOff)
		{
			return;
		}
		warnedGameSetting = true;
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
			"Opponent Health Bars: turn on the boss health bar in the game's settings for exact boss HP."
				+ " The plugin hides the game's bar and shows its own.", null);
	}

	/**
	 * Opponent Information draws its own overlay, so tell the player once per session that both are on.
	 */
	private void tipIfOpponentInfoOn()
	{
		opponentInfoOn = isOpponentInfoOn();
		if (tippedOpponentInfo || !opponentInfoOn || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		tippedOpponentInfo = true;
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
			"Opponent Health Bars: Opponent Information is also on, so you may see two health bars."
				+ " Turn it off in the plugin list if you only want ours.", null);
	}

	private boolean isOpponentInfoOn()
	{
		for (Plugin plugin : pluginManager.getPlugins())
		{
			if ("OpponentInfoPlugin".equals(plugin.getClass().getSimpleName()) && pluginManager.isPluginEnabled(plugin))
			{
				return true;
			}
		}
		return false;
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		if ("OpponentInfoPlugin".equals(event.getPlugin().getClass().getSimpleName()))
		{
			opponentInfoOn = event.isLoaded();
		}
	}

	/**
	 * Setup problems to show beside the bars in Preview, kept up to date as they change.
	 */
	List<String> getSetupWarnings()
	{
		List<String> warnings = new ArrayList<>(2);
		if (bossSettingOff)
		{
			warnings.add("The game's boss health bar is off, so boss HP is approximate");
		}
		if (opponentInfoOn)
		{
			warnings.add("Opponent Information is also on, so you may see two bars");
		}
		return warnings;
	}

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
	}

	// Breakpoints

	/**
	 * @return the breakpoints for this bar: its NPC ID's line if there is one, else its name's, else the
	 * game's own dividers
	 */
	float[] getBreakpoints(BarData bar)
	{
		float[] values = Breakpoints.find(breakpoints, bar.getNpcId(), bar.getName());
		if (values.length == 0)
		{
			// The game's own dividers on the boss bar, if it draws any
			values = bar.getGameMarkers();
		}
		return values;
	}

	private void loadBreakpoints()
	{
		breakpoints = Breakpoints.parse(config.breakpoints());
	}

	/**
	 * Sidebar icon drawn in code: two small health bars, so no image file is needed.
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
