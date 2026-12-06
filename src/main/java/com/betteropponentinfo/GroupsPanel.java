package com.betteropponentinfo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;

/**
 * The plugin's sidebar: the one place for everything visual. From the top: Preview and sharing, Features, Shared style,
 * HP bars, NPC nameplates, Player nameplates, then groups.
 * <p>
 * Runs on the Swing thread. Group edits go straight to the {@link GroupStore}; global and default group edits go to
 * the config. Structural edits (adding, removing, reordering, themes, resets) rebuild the panel.
 */
class GroupsPanel extends PluginPanel implements GroupStore.Listener
{
	private static final String GLOBAL_ID = "global";
	private static final String DEFAULT_ID = "default";
	private static final String NAMEPLATE_ID = "nameplates";
	private static final String SELF_ID = "selfNameplate";
	private static final String FEATURES_ID = "features";
	// Width of grey notes inside a card, and of notes between cards, in pixels
	private static final int NOTE_WIDTH = PluginPanel.PANEL_WIDTH - 45;
	private static final int OUTER_NOTE_WIDTH = PluginPanel.PANEL_WIDTH - 30;
	private static final Color MATCHED = new Color(80, 220, 100);

	/** Config keys shown in the sidebar: a change from elsewhere (profile switch, import) rebuilds it. */
	private static final Set<String> PANEL_KEYS = new HashSet<>(Arrays.asList("multiCombat", "trackMode", "sortMode",
		"maxBars", "layout", "growDirection", "barSpacing", BetterOpponentInfoConfig.BREAKPOINTS_KEY, "textShadow",
		"breakpointGap", "autoPreview", "partyQueuedDamage", "showPartyTargets", "queuedDamage", BetterOpponentInfoConfig.KEEP_BARS_KEY, "showPlayers",
		"showBars", "replaceBossBar", "shareQueuedDamage",
		"lookupPlayerHp", BetterOpponentInfoConfig.BAR_ALLOW_KEY, BetterOpponentInfoConfig.BAR_DENY_KEY,
		"nameplates", "nameplateShowFor", BetterOpponentInfoConfig.NAMEPLATE_ALLOW_KEY, BetterOpponentInfoConfig.NAMEPLATE_DENY_KEY,
		"nameplateHideFull", "nameplateDeath", "nameplateFadeMs", "nameplateSelf", "hideGameHpBars", "nameplateAnchor", "nameplateOffset", "nameplateWidth", "nameplateHeight",
		"nameplateStack", "nameplateClearIcons", "nameplateAutoSize", "nameplateHover", "keepMyGameHpBar", "keepPlayersGameHpBars", "keepNpcGameHpBars", "growToFit", "shrinkText", "barDeath", "barFadeMs", BetterOpponentInfoConfig.NAMEPLATE_STYLE_KEY, BetterOpponentInfoConfig.BARS_STYLE_KEY,
		BetterOpponentInfoConfig.SELF_STYLE_KEY, "nameplateSelfShow", "nameplateSelfOwnSize", "nameplateSelfAnchor", "nameplateSelfOffset",
		"nameplateSelfWidth", "nameplateSelfHeight", "nameplateSelfAutoSize", "playerNameplates", "nameplateOthers",
		BetterOpponentInfoConfig.OTHERS_STYLE_KEY));

	static
	{
		PANEL_KEYS.addAll(GlobalSettings.keys());
	}

	private final BetterOpponentInfoPlugin plugin;
	private final GroupStore store;
	private final ColorPickerManager colorPickerManager;
	private final ConfigManager configManager;
	private final BetterOpponentInfoConfig config;
	private final SettingsTransfer transfer;

	private final JPanel cardsContainer = new JPanel();
	private final Map<String, GroupCard> cards = new HashMap<>();
	private final JCheckBox previewBox = new JCheckBox("Preview");
	private final JLabel previewNote = new JLabel();
	private JSpinner defaultWidth;
	private JSpinner defaultHeight;

	// Remember what is expanded across rebuilds
	private final Set<String> expandedCards = new HashSet<>();
	private final Set<String> expandedSections = new HashSet<>();

	// "Matched recently" ticks, refreshed while the panel is open
	private final List<Runnable> matchRefreshers = new ArrayList<>();
	private final Timer matchTimer = new Timer(2000, e -> matchRefreshers.forEach(Runnable::run));

	// True while this panel writes config, so it doesn't rebuild itself for its own edits
	private volatile boolean selfEditing;
	private boolean refreshing;

	GroupsPanel(BetterOpponentInfoPlugin plugin, GroupStore store, ColorPickerManager colorPickerManager,
		ConfigManager configManager, BetterOpponentInfoConfig config, SettingsTransfer transfer)
	{
		this.plugin = plugin;
		this.store = store;
		this.colorPickerManager = colorPickerManager;
		this.configManager = configManager;
		this.config = config;
		this.transfer = transfer;

		setLayout(new BorderLayout(0, 6));
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		add(header(), BorderLayout.NORTH);

		cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
		cardsContainer.setOpaque(false);
		add(cardsContainer, BorderLayout.CENTER);

		store.addListener(this);
		rebuild();
	}

	void dispose()
	{
		store.removeListener(this);
		matchTimer.stop();
	}

	@Override
	public void onActivate()
	{
		plugin.setPanelOpen(true);
		refreshPreview();
		matchRefreshers.forEach(Runnable::run);
		matchTimer.start();
	}

	@Override
	public void onDeactivate()
	{
		plugin.setPanelOpen(false);
		matchTimer.stop();
	}

	// Header

	private JPanel header()
	{
		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setOpaque(false);

		JLabel title = new JLabel("Better Opponent Information");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		title.setAlignmentX(LEFT_ALIGNMENT);
		header.add(title);

		JPanel previewRow = new JPanel(new BorderLayout(4, 0));
		previewRow.setOpaque(false);
		previewRow.setAlignmentX(LEFT_ALIGNMENT);
		previewBox.setOpaque(false);
		previewBox.setToolTipText("Show sample bars in every frame so you can place and style them outside combat");
		previewBox.addActionListener(e ->
		{
			if (!refreshing)
			{
				setConfig("preview", previewBox.isSelected());
				refreshPreview();
			}
		});
		previewNote.setFont(FontManager.getRunescapeSmallFont());
		previewNote.setForeground(Color.GRAY);
		previewRow.add(previewBox, BorderLayout.WEST);
		previewRow.add(previewNote, BorderLayout.CENTER);
		header.add(previewRow);

		JLabel help = new JLabel("<html><div style='width:" + OUTER_NOTE_WIDTH + "px'>Opponents not in a group use the HP"
			+ " bars card. Hold Alt and drag a frame to move or resize it.</div></html>");
		help.setFont(FontManager.getRunescapeSmallFont());
		help.setForeground(Color.LIGHT_GRAY);
		help.setAlignmentX(LEFT_ALIGNMENT);
		header.add(help);
		header.add(Box.createVerticalStrut(4));

		JPanel share = new JPanel(new GridLayout(1, 3, 3, 0));
		share.setOpaque(false);
		share.setAlignmentX(LEFT_ALIGNMENT);
		share.add(PanelComponents.smallButton("Export", "Copy all your settings and groups to the clipboard, to share"
			+ " or keep", this::exportSettings));
		share.add(PanelComponents.smallButton("Import", "Replace your settings and groups with ones copied from Export",
			this::importSettings));
		share.add(PanelComponents.smallButton("Edit JSON", "Edit all settings and groups as text", this::editJson));
		header.add(share);
		header.add(Box.createVerticalStrut(4));

		JButton add = new JButton("Add group");
		add.setToolTipText("A group is its own frame, for an encounter such as a boss and its minions");
		add.addActionListener(e -> addGroup());
		add.setAlignmentX(LEFT_ALIGNMENT);
		JPanel addRow = new JPanel(new BorderLayout());
		addRow.setOpaque(false);
		addRow.setAlignmentX(LEFT_ALIGNMENT);
		addRow.add(add, BorderLayout.CENTER);
		header.add(addRow);

		refreshPreview();
		return header;
	}

	private void refreshPreview()
	{
		refreshing = true;
		try
		{
			previewBox.setSelected(config.preview());
		}
		finally
		{
			refreshing = false;
		}
		previewNote.setText(!config.preview() && config.autoPreview() ? "on while this panel is open" : "");
	}

	// Config changes from elsewhere

	/**
	 * Called by the plugin when one of its settings changes, from any thread.
	 */
	void settingChanged(String key)
	{
		if (selfEditing)
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			if ("preview".equals(key) || "autoPreview".equals(key))
			{
				refreshPreview();
			}
			if (BetterOpponentInfoConfig.BAR_WIDTH_KEY.equals(key) || BetterOpponentInfoConfig.BAR_HEIGHT_KEY.equals(key))
			{
				// The default frame was dragged: just update the size fields, keeping focus and scroll
				refreshDefaultSize();
			}
			else if (PANEL_KEYS.contains(key))
			{
				rebuild();
			}
		});
	}

	private void setConfig(String key, Object value)
	{
		selfEditing = true;
		try
		{
			configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, key, value);
		}
		finally
		{
			selfEditing = false;
		}
	}

	@Override
	public void groupsChanged(GroupStore.Change change, Object source)
	{
		if (source == this)
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			if (change == GroupStore.Change.SIZE)
			{
				for (HpGroup group : store.getGroups())
				{
					GroupCard card = cards.get(group.getId());
					if (card != null)
					{
						card.refreshSize(group);
					}
				}
			}
			else
			{
				rebuild();
			}
		});
	}

	private void rebuild()
	{
		cardsContainer.removeAll();
		cards.clear();
		matchRefreshers.clear();

		cardsContainer.add(featuresCard());
		cardsContainer.add(Box.createVerticalStrut(6));
		cardsContainer.add(globalCard());
		cardsContainer.add(Box.createVerticalStrut(6));
		cardsContainer.add(defaultGroupCard());
		cardsContainer.add(Box.createVerticalStrut(6));
		cardsContainer.add(nameplateCard());
		cardsContainer.add(Box.createVerticalStrut(6));
		cardsContainer.add(selfNameplateCard());
		cardsContainer.add(Box.createVerticalStrut(6));
		cardsContainer.add(groupsHeading());

		List<HpGroup> groups = store.getGroups();
		if (groups.isEmpty())
		{
			JPanel empty = new JPanel(new BorderLayout());
			empty.setOpaque(false);
			empty.setAlignmentX(CENTER_ALIGNMENT);
			empty.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
			empty.add(wrappedNote("No groups yet. Add one to give an encounter its own HP bar frame, for example a boss"
				+ " with its minions under it, or its own nameplate style."), BorderLayout.CENTER);
			empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, empty.getPreferredSize().height));
			cardsContainer.add(empty);
		}

		for (int i = 0; i < groups.size(); i++)
		{
			HpGroup group = groups.get(i);
			GroupCard card = new GroupCard(group, i, groups.size());
			cards.put(group.getId(), card);
			cardsContainer.add(card);
			cardsContainer.add(Box.createVerticalStrut(6));
		}

		cardsContainer.revalidate();
		cardsContainer.repaint();
	}

	/**
	 * The heading above the groups, saying what a group is.
	 */
	private JComponent groupsHeading()
	{
		// Lined up with the cards (same alignment, same inset), with its text wrapped to the panel's width
		JPanel heading = new JPanel(new BorderLayout(0, 2));
		heading.setOpaque(false);
		heading.setAlignmentX(CENTER_ALIGNMENT);
		heading.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 4));
		heading.add(PanelComponents.heading("Groups"), BorderLayout.NORTH);
		heading.add(wrappedNote("Special rules and styles for chosen NPCs, for HP bars, nameplates or both. The first"
			+ " group an NPC matches takes it."), BorderLayout.CENTER);
		heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading.getPreferredSize().height));
		return heading;
	}

	/**
	 * Grey text that wraps to the width of the sidebar, for text outside a card.
	 */
	private static JLabel wrappedNote(String text)
	{
		JLabel note = new JLabel("<html><div style='width:" + OUTER_NOTE_WIDTH + "px'>" + text
			+ "</div></html>");
		note.setFont(FontManager.getRunescapeSmallFont());
		note.setForeground(Color.GRAY);
		return note;
	}

	// Card chrome shared by all cards

	/**
	 * A card with an expand button, a title, a one-line summary while collapsed, and optional header buttons.
	 */
	private JPanel card(String id, JComponent title, String summary, JComponent buttons, java.util.function.Supplier<JComponent> body)
	{
		JPanel card = new JPanel(new BorderLayout());
		card.setBackground(PanelComponents.CARD_BACKGROUND);
		card.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

		boolean open = expandedCards.contains(id);
		JPanel header = new JPanel(new BorderLayout(4, 0));
		header.setOpaque(false);
		JButton expand = PanelComponents.smallButton(open ? "▼" : "▶", open ? "Hide settings" : "Show settings", () ->
		{
			if (!expandedCards.remove(id))
			{
				expandedCards.add(id);
			}
			rebuild();
		});
		header.add(expand, BorderLayout.WEST);

		// Each part gets its own line so none is cut off: title, then any buttons, then the summary while collapsed
		JPanel titleBlock = new JPanel();
		titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
		titleBlock.setOpaque(false);
		title.setAlignmentX(LEFT_ALIGNMENT);
		titleBlock.add(title);
		if (buttons != null)
		{
			buttons.setAlignmentX(LEFT_ALIGNMENT);
			buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, buttons.getPreferredSize().height));
			titleBlock.add(buttons);
		}
		if (!open && summary != null)
		{
			JLabel summaryLabel = new JLabel(summary);
			summaryLabel.setFont(FontManager.getRunescapeSmallFont());
			summaryLabel.setForeground(Color.GRAY);
			summaryLabel.setAlignmentX(LEFT_ALIGNMENT);
			titleBlock.add(summaryLabel);
		}
		header.add(titleBlock, BorderLayout.CENTER);
		card.add(header, BorderLayout.NORTH);

		if (open)
		{
			JComponent content = body.get();
			PanelComponents.alignLeft(content);
			card.add(content, BorderLayout.CENTER);
		}
		return card;
	}

	private static JLabel cardTitle(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(Color.WHITE);
		return label;
	}

		// Features: turn parts of the plugin on and off

	private JPanel featuresCard()
	{
		List<String> on = new ArrayList<>();
		if (config.showBars())
		{
			on.add(config.replaceBossBar() ? "Bars + boss bar" : "Bars");
		}
		if (config.nameplates())
		{
			on.add("NPC nameplates");
		}
		if (config.playerNameplates() && plugin.playerNameplatesActive())
		{
			on.add("Player nameplates");
		}
		if (config.shareQueuedDamage())
		{
			on.add("Party sharing");
		}
		String summary = on.isEmpty() ? "Everything off" : String.join(" · ", on);
		return card(FEATURES_ID, cardTitle("Features"), summary, null, () ->
		{
			JPanel body = PanelComponents.section();
			body.add(smallNote("Use only the parts you want. Also in RuneLite's settings for this plugin."));
			body.add(checkRow("Health bars", config.showBars(), v -> setConfig("showBars", v),
				"<html>The HP bar overlay: the HP bars card and groups' frames.<br>Turn off to keep Opponent Information,"
				+ " or to use only nameplates or party sharing.</html>"));
			body.add(checkRow("Replace the game's boss bar", config.replaceBossBar(), v -> setConfig("replaceBossBar", v),
				"<html>Hide the game's boss health bar while health bars are on; the boss gets one of our bars instead.<br>"
				+ "Turn off to keep the game's bar.</html>"));
			body.add(checkRow("NPC nameplates", config.nameplates(), v -> setConfig("nameplates", v),
				"Bars over NPCs in the game world, set up in the NPC nameplates card"));
			body.add(checkRow("Player nameplates", config.playerNameplates(), v -> setConfig("playerNameplates", v),
				"Bars over you and, if you choose, other players, set up in the Player nameplates card. Works with NPC"
				+ " nameplates off."));
			body.add(checkRow("Share queued damage with party", config.shareQueuedDamage(),
				v -> setConfig("shareQueuedDamage", v), "<html>Send your queued damage to your RuneLite party, so members"
				+ " running this plugin see it.<br>Works with every other part turned off.</html>"));
			return body;
		});
	}

	private JPanel globalCard()
	{
		BarAppearance current = BarAppearance.from(config);
		String summary = current.getShape() + " · " + current.getColorMode();
		return card(GLOBAL_ID, cardTitle("Shared style"), summary, null, () ->
		{
			JPanel body = new JPanel();
			body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
			body.setOpaque(false);

			body.add(smallNote("The starting look for everything. The HP bars, NPC nameplates and Player nameplates cards each have their own Style that changes it, and groups build on those."));

			body.add(new OverridesEditor(GlobalSettings.read(configManager), GlobalSettings.factoryAppearance(),
				GLOBAL_ID, expandedSections, colorPickerManager,
				change -> editGlobal(change, false),
				change -> editGlobal(change, true),
				false).inheritsFrom("the built-in defaults"));
			return body;
		});
	}

	private void editGlobal(Consumer<BarOverrides> change, boolean refresh)
	{
		BarOverrides before = GlobalSettings.read(configManager);
		BarOverrides after = before.copy();
		change.accept(after);
		selfEditing = true;
		try
		{
			GlobalSettings.write(configManager, before, after);
		}
		finally
		{
			selfEditing = false;
		}
		if (refresh)
		{
			rebuild();
		}
	}

	// HP bars (the default group)

	private JPanel defaultGroupCard()
	{
		String summary = !config.showBars() ? "Off"
			: (config.multiCombat() ? "Up to " + config.maxBars() + " bars" : "One bar") + " · " + config.layout();
		return card(DEFAULT_ID, cardTitle("HP bars"), summary, null, () ->
		{
			JPanel body = PanelComponents.section();
			body.add(smallNote("The HP bar overlay for every opponent that isn't in a group with its own frame."));

			body.add(checkRow("Multi Opponent Information", config.multiCombat(), v -> setConfig("multiCombat", v),
				"One bar per opponent, for multi-combat. Off shows only the current opponent, like Opponent Information."));
			body.add(PanelComponents.row("Show bars for", combo(TrackMode.values(), config.trackMode(),
				v -> setConfig("trackMode", v)), "Which opponents get a bar"));
			body.add(PanelComponents.row("Sort by", combo(SortMode.values(), config.sortMode(),
				v -> setConfig("sortMode", v)), "Order of bars when there are several"));
			body.add(PanelComponents.row("Max bars", PanelComponents.intSpinner(config.maxBars(), 2, 10, 1,
				v -> setConfig("maxBars", v)), "Most bars at once when Multi Opponent Information is on"));
			body.add(PanelComponents.row("Layout", combo(BarLayout.values(), config.layout(),
				v -> setConfig("layout", v)), LAYOUT_TIP));
			body.add(PanelComponents.row("New bars", combo(GrowDirection.values(), config.growDirection(),
				v -> setConfig("growDirection", v)), "Where new bars are added: below (or right of) the first bar, or above"
				+ " (or left of) it"));
			body.add(PanelComponents.row("Spacing", PanelComponents.intSpinner(config.barSpacing(), 0, 20, 1,
				v -> setConfig("barSpacing", v)), "Gap between bars, in pixels"));
			body.add(PanelComponents.row("Keep bars for (s)", PanelComponents.intSpinner(config.keepBarsSeconds(),
				HpGroup.MIN_KEEP_BARS_SECONDS, HpGroup.MAX_KEEP_BARS_SECONDS, 1, v -> setConfig(BetterOpponentInfoConfig.KEEP_BARS_KEY, v)),
				KEEP_TIP));
			body.add(PanelComponents.row("When an opponent dies", combo(DeathMode.values(), config.barDeath(),
				v -> setConfig("barDeath", v)), DEATH_TIP));
			body.add(PanelComponents.row("Fade time (ms)", PanelComponents.intSpinner(config.barFadeMs(), HpGroup.MIN_FADE_MS,
				HpGroup.MAX_FADE_MS, 100, v -> setConfig("barFadeMs", v)), "How long the fade takes, when set to Fade out"));
			body.add(checkRow("Queued damage", config.queuedDamage(), v -> setConfig("queuedDamage", v), QUEUED_TIP));
			body.add(checkRow("Party queued damage", config.partyQueuedDamage(), v -> setConfig("partyQueuedDamage", v),
				PARTY_TIP));
			body.add(checkRow("Show what my party is fighting", config.showPartyTargets(),
				v -> setConfig("showPartyTargets", v), PARTY_TARGETS_TIP));

			defaultWidth = PanelComponents.intSpinner(config.barWidth(), FrameLayout.MIN_BAR_WIDTH,
				FrameLayout.MAX_BAR_WIDTH, 5, v ->
				{
					if (!refreshing)
					{
						setConfig(BetterOpponentInfoConfig.BAR_WIDTH_KEY, v);
					}
				});
			defaultHeight = PanelComponents.intSpinner(config.barHeight(), FrameLayout.MIN_BAR_HEIGHT,
				FrameLayout.MAX_BAR_HEIGHT, 1, v ->
				{
					if (!refreshing)
					{
						setConfig(BetterOpponentInfoConfig.BAR_HEIGHT_KEY, v);
					}
				});
			body.add(PanelComponents.row("Width", defaultWidth, "Frame width in pixels. Also changes when you drag the"
				+ " frame."));
			body.add(PanelComponents.row("Normal bar height", defaultHeight, "Height of a bar in pixels. Also changes when"
				+ " you drag the frame."));
			body.add(checkRow("Grow to fit text", config.growToFit(), v -> setConfig("growToFit", v), GROW_TIP));
			body.add(checkRow("Shrink text to fit", config.shrinkText(), v -> setConfig("shrinkText", v), SHRINK_TIP));

			body.add(PanelComponents.heading("Players (PvP)"));
			body.add(checkRow("Show players", config.showPlayers(), v -> setConfig("showPlayers", v), "<html>Bars for"
				+ " players you fight where the game lets you attack players (Wilderness, PvP worlds, LMS and so on). Applies"
				+ " to groups too.</html>"));
			body.add(checkRow("Look up player HP", config.lookupPlayerHp(), v -> setConfig("lookupPlayerHp", v), "<html>Look"
				+ " up your opponent's Hitpoints level on the hiscores so their HP shows as numbers, not just a percentage."
				+ " Only players you fight are looked up.</html>"));

			body.add(PanelComponents.heading("Which opponents"));
			body.add(smallNote("Only for opponents not in a group. " + NpcFilter.HELP + "."));
			body.add(listArea("Only show bars for", BetterOpponentInfoConfig.BAR_ALLOW_KEY, config.barAllowList(),
				"Leave empty to show bars for every opponent"));
			body.add(listArea("Never show bars for", BetterOpponentInfoConfig.BAR_DENY_KEY, config.barDenyList(),
				"These never get a bar from the HP bars card, even if they match the list above"));

			body.add(PanelComponents.heading("Breakpoints list"));
			body.add(smallNote("One opponent per line, for example<br>Vasa Nistirio: 75, 50, 25<br>Used by every bar that"
				+ " doesn't set its own breakpoints."));
			JTextArea breakpoints = new JTextArea(config.breakpoints(), 4, 20);
			breakpoints.setLineWrap(false);
			breakpoints.getDocument().addDocumentListener(new DocumentListener()
			{
				@Override
				public void insertUpdate(DocumentEvent e)
				{
					setConfig(BetterOpponentInfoConfig.BREAKPOINTS_KEY, breakpoints.getText());
				}

				@Override
				public void removeUpdate(DocumentEvent e)
				{
					setConfig(BetterOpponentInfoConfig.BREAKPOINTS_KEY, breakpoints.getText());
				}

				@Override
				public void changedUpdate(DocumentEvent e)
				{
				}
			});
			JScrollPane scroll = new JScrollPane(breakpoints);
			scroll.setAlignmentX(LEFT_ALIGNMENT);
			body.add(scroll);
			body.add(PanelComponents.row("Breakpoint gap", PanelComponents.intSpinner(config.breakpointGap(), 0, 10, 1,
				v -> setConfig("breakpointGap", v)), "Width of the gap drawn at each breakpoint, in pixels. Groups and bars can"
				+ " change it in their Breakpoints section."));

			body.add(collapsible(styleTitle("Style", plugin.getBarsOverrides()), DEFAULT_ID + ":style",
				new OverridesEditor(plugin.getBarsOverrides(), BarAppearance.from(config), DEFAULT_ID, expandedSections,
					colorPickerManager,
					change -> editBarsStyle(change, false),
					change -> editBarsStyle(change, true),
					true).inheritsFrom("Shared style")));
			return body;
		});
	}

	// NPC nameplates

	private JPanel nameplateCard()
	{
		String summary = config.nameplates() ? config.nameplateShowFor().toString() : "Off";
		return card(NAMEPLATE_ID, cardTitle("NPC nameplates"), summary, null, () ->
		{
			JPanel body = PanelComponents.section();
			body.add(smallNote("Bars over NPCs, where the game draws its own HP bar. A group can"
				+ " always or never show them, and give them its own style."));
			body.add(checkRow("Show nameplates", config.nameplates(), v -> setConfig("nameplates", v),
				"Draw a bar over NPCs in the game world. Nameplates over players are in the Player nameplates card."));
			body.add(PanelComponents.row("Show on", combo(NameplateTarget.values(), config.nameplateShowFor(),
				v -> setConfig("nameplateShowFor", v)), "<html>My target only: the NPC you're attacking.<br>Fighting me: NPCs you've attacked or that have"
				+ " attacked you, not ones still walking over.<br>Fighting or coming for me: also NPCs on their way to attack"
				+ " you.<br>NPCs that have been hit: any NPC the game has shown a health bar for.<br>All attackable NPCs: every"
				+ " NPC with an Attack option.</html>"));
			body.add(smallNote(NpcFilter.HELP + "."));
			body.add(listArea("Only show for", BetterOpponentInfoConfig.NAMEPLATE_ALLOW_KEY, config.nameplateAllowList(),
				"Leave empty for every NPC that Show on picks"));
			body.add(listArea("Never show for", BetterOpponentInfoConfig.NAMEPLATE_DENY_KEY, config.nameplateDenyList(),
				"These never get a nameplate, unless their group is set to Always"));
			body.add(checkRow("Hide at full HP", config.nameplateHideFull(), v -> setConfig("nameplateHideFull", v),
				"Only show nameplates on NPCs that have taken damage"));
			body.add(checkRow("Also show on hover", config.nameplateHover(), v -> setConfig("nameplateHover", v),
				"<html>Also show the nameplate of the attackable NPC under your mouse, even at full HP.<br>A group set to"
				+ " Never, and the lists above, still apply.</html>"));
			body.add(PanelComponents.row("When an NPC dies", combo(DeathMode.values(), config.nameplateDeath(),
				v -> setConfig("nameplateDeath", v)), "Fade the nameplate out, remove it at once, or keep it at 0% until the NPC"
				+ " disappears"));
			body.add(PanelComponents.row("Fade time (ms)", PanelComponents.intSpinner(config.nameplateFadeMs(), 100, 5000, 100,
				v -> setConfig("nameplateFadeMs", v)), "How long the fade takes, when set to Fade out"));

			body.add(PanelComponents.heading("Position"));
			body.add(PanelComponents.row("Anchor", combo(NameplateAnchor.values(), config.nameplateAnchor(),
				v -> setConfig("nameplateAnchor", v)), "<html>Game's HP bar: over the game's own health bar (a wide enough"
				+ " nameplate covers it).<br>Above head, Middle of body or Feet: on the NPC itself.</html>"));
			body.add(PanelComponents.row("Offset (px)", PanelComponents.intSpinner(config.nameplateOffset(), -100, 100, 1,
				v -> setConfig("nameplateOffset", v)), "Move nameplates up (positive) or down (negative) from the anchor"));
			body.add(PanelComponents.row("Width", PanelComponents.intSpinner(config.nameplateWidth(), 20, 200, 5,
				v -> setConfig("nameplateWidth", v)), "Nameplate width in pixels"));
			body.add(PanelComponents.row("Height", PanelComponents.intSpinner(config.nameplateHeight(), 2, 30, 1,
				v -> setConfig("nameplateHeight", v)), "Nameplate bar height in pixels"));
			body.add(checkRow("Auto size", config.nameplateAutoSize(), v -> setConfig("nameplateAutoSize", v),
				"<html>Make a nameplate wider or taller when the text inside it wouldn't fit, so nothing is cut or hidden.<br>"
				+ "Width and Height become the smallest size.</html>"));
			body.add(checkRow("Stack on shared tiles", config.nameplateStack(), v -> setConfig("nameplateStack", v),
				"When NPCs stand on the same tile, put their nameplates above each other instead of on top"));
			body.add(checkRow("Keep clear of overhead icons", config.nameplateClearIcons(),
				v -> setConfig("nameplateClearIcons", v),
				"<html>Move a nameplate up or down, whichever is less, when it would cover a protection prayer<br>or skull icon. Applies to NPC and player nameplates.</html>"));

			body.add(PanelComponents.heading("Game HP bars"));
			body.add(checkRow("Hide the game's HP bars", config.hideGameHpBars(), v -> setConfig("hideGameHpBars", v),
				"<html>Hide the game's own overhead health bars while NPC or player nameplates are on.<br>The game can"
				+ " only hide them all at once, so anyone without a nameplate can get a copy of the game's bar instead.<br>Other plugins that restyle health bars (Interface Styles, resource packs)"
				+ " may clash.</html>"));
			body.add(checkRow("Keep game HP bars on other NPCs", config.keepNpcGameHpBars(),
				v -> setConfig("keepNpcGameHpBars", v),
				"<html>NPCs that don't get a nameplate, such as ones other players are fighting,<br>still show a copy of"
				+ " the game's HP bar while the game's bars are hidden.</html>"));
			body.add(smallNote("Game HP bars over you and other players are set in the Player nameplates card. With NPC"
				+ " nameplates off, NPCs keep a copy of the game's bar."));

			body.add(smallNote("Nameplates start from Shared style with a few built-in changes: name and level hidden, HP as a"
				+ " percentage above the bar, text size 12, border 1. Shape and colours follow Shared style."));
			body.add(collapsible(styleTitle("Style", plugin.getNameplateOverrides()), NAMEPLATE_ID + ":style",
				new OverridesEditor(plugin.getNameplateOverrides(),
					BarAppearance.from(config).with(BetterOpponentInfoPlugin.NAMEPLATE_PRESET),
					NAMEPLATE_ID, expandedSections, colorPickerManager,
					change -> editNameplateStyle(change, false),
					change -> editNameplateStyle(change, true),
					true).inheritsFrom("Shared style and the nameplate defaults")));
			return body;
		});
	}

	// Player nameplates: you, and other players

	private JPanel selfNameplateCard()
	{
		List<String> parts = new ArrayList<>();
		if (config.nameplateSelf())
		{
			parts.add("Me: " + config.nameplateSelfShow());
		}
		if (config.nameplateOthers() != OtherPlayersMode.OFF)
		{
			parts.add("Others: " + config.nameplateOthers());
		}
		String summary = !config.playerNameplates() ? "Off" : parts.isEmpty() ? "Nothing chosen" : String.join(" · ", parts);
		return card(SELF_ID, cardTitle("Player nameplates"), summary, null, () ->
		{
			JPanel body = PanelComponents.section();
			body.add(smallNote("Nameplates over you and, if you choose, other players. Separate from NPC nameplates."));
			body.add(checkRow("Show player nameplates", config.playerNameplates(), v -> setConfig("playerNameplates", v),
				"Turn all player nameplates on or off. Also in Features."));

			body.add(PanelComponents.heading("Me"));
			body.add(checkRow("Show on me", config.nameplateSelf(), v -> setConfig("nameplateSelf", v),
				"A nameplate over your own character, with your exact hitpoints"));
			body.add(PanelComponents.row("Show", combo(SelfNameplateMode.values(), config.nameplateSelfShow(),
				v -> setConfig("nameplateSelfShow", v)), "<html>Always: all the time.<br>In combat: while the game would show"
				+ " your own HP bar, which it does for a while after you're hit.<br>Below full HP: until you heal up.</html>"));
			body.add(checkRow("Keep my game HP bar", config.keepMyGameHpBar(), v -> setConfig("keepMyGameHpBar", v),
				"<html>When Show on me is off and the game's HP bars are hidden, still show the game's bar over you, the same"
				+ " way the game does.</html>"));
			body.add(smallNote("While a player nameplate is on, the game's HP bars are hidden (Hide the game's HP bars, in NPC"
				+ " nameplates). Anyone without a nameplate keeps a copy of the game's bar."));

			body.add(PanelComponents.heading("Other players"));
			body.add(PanelComponents.row("Show for", combo(OtherPlayersMode.values(), config.nameplateOthers(),
				v -> setConfig("nameplateOthers", v)), "<html>Party members: players in your RuneLite party.<br>All players:"
				+ " everyone, except where players can be attacked (Wilderness, PvP worlds, LMS and so on), where only party"
				+ " members get one.</html>"));
			body.add(smallNote("Shown while the game shows their HP bar, as a percentage. Their combat level is never"
				+ " shown. Where players can be attacked, only party members get a nameplate."));
			body.add(checkRow("Keep other players' game HP bars", config.keepPlayersGameHpBars(),
				v -> setConfig("keepPlayersGameHpBars", v),
				"<html>While the game's HP bars are hidden, still show the game's bar over players without a nameplate (on by"
				+ " default).<br>Turn off to hide their bars too.</html>"));
			body.add(collapsible(styleTitle("Style for other players", plugin.getOthersNameplateOverrides()),
				SELF_ID + ":othersstyle",
				new OverridesEditor(plugin.getOthersNameplateOverrides(),
					BarAppearance.from(config).with(BetterOpponentInfoPlugin.NAMEPLATE_PRESET).with(plugin.getNameplateOverrides()),
					NAMEPLATE_ID + ":othersstyle", expandedSections, colorPickerManager,
					change -> editOthersStyle(change, false),
					change -> editOthersStyle(change, true),
					true).inheritsFrom("the NPC nameplates style")));

			body.add(PanelComponents.heading("Position and size"));
			body.add(checkRow("Own position and size", config.nameplateSelfOwnSize(), v -> setConfig("nameplateSelfOwnSize", v),
				"<html>On: player nameplates (yours and others') use the settings below.<br>Off: they use the NPC nameplates"
				+ " card's anchor, offset and size.</html>"));
			body.add(PanelComponents.row("Anchor", combo(NameplateAnchor.values(), config.nameplateSelfAnchor(),
				v -> setConfig("nameplateSelfAnchor", v)), "<html>Where on the player, when Own position and size is on.<br>"
				+ "Game's HP bar: where the game draws the HP bar. Above head, Middle of body or Feet: on the character.</html>"));
			body.add(PanelComponents.row("Offset (px)", PanelComponents.intSpinner(config.nameplateSelfOffset(), -100, 100, 1,
				v -> setConfig("nameplateSelfOffset", v)), "Move player nameplates up (positive) or down (negative) from the"
				+ " anchor"));
			body.add(PanelComponents.row("Width", PanelComponents.intSpinner(config.nameplateSelfWidth(), 20, 200, 5,
				v -> setConfig("nameplateSelfWidth", v)), "Player nameplate width in pixels"));
			body.add(PanelComponents.row("Height", PanelComponents.intSpinner(config.nameplateSelfHeight(), 2, 30, 1,
				v -> setConfig("nameplateSelfHeight", v)), "Player nameplate bar height in pixels"));
			body.add(checkRow("Auto size", config.nameplateSelfAutoSize(), v -> setConfig("nameplateSelfAutoSize", v),
				"Make player nameplates wider or taller when their text wouldn't fit. Width and Height become the smallest"
					+ " size."));
			body.add(smallNote("These apply when Own position and size is on, to yours and other players'."));
			body.add(checkRow("Keep clear of overhead icons", config.nameplateClearIcons(),
				v -> setConfig("nameplateClearIcons", v),
				"<html>Move a nameplate up or down, whichever is less, when it would cover a protection prayer<br>or skull icon. Applies to NPC and player nameplates.</html>"));

			body.add(collapsible(styleTitle("Style for me", plugin.getSelfNameplateOverrides()), SELF_ID + ":style",
				new OverridesEditor(plugin.getSelfNameplateOverrides(),
					BarAppearance.from(config).with(BetterOpponentInfoPlugin.NAMEPLATE_PRESET).with(plugin.getNameplateOverrides()),
					NAMEPLATE_ID + ":selfstyle", expandedSections, colorPickerManager,
					change -> editSelfStyle(change, false),
					change -> editSelfStyle(change, true),
					true).inheritsFrom("the NPC nameplates style")));
			body.add(smallNote("Both styles start from the NPC nameplates style (which starts from Shared style)."));
			return body;
		});
	}

	private void editOthersStyle(Consumer<BarOverrides> change, boolean refresh)
	{
		BarOverrides after = plugin.getOthersNameplateOverrides();
		change.accept(after);
		selfEditing = true;
		try
		{
			plugin.saveOthersNameplateStyle(after);
		}
		finally
		{
			selfEditing = false;
		}
		if (refresh)
		{
			rebuild();
		}
	}

	private void editSelfStyle(Consumer<BarOverrides> change, boolean refresh)
	{
		BarOverrides after = plugin.getSelfNameplateOverrides();
		change.accept(after);
		selfEditing = true;
		try
		{
			plugin.saveSelfNameplateStyle(after);
		}
		finally
		{
			selfEditing = false;
		}
		if (refresh)
		{
			rebuild();
		}
	}

	private void editBarsStyle(Consumer<BarOverrides> change, boolean refresh)
	{
		BarOverrides after = plugin.getBarsOverrides();
		change.accept(after);
		selfEditing = true;
		try
		{
			plugin.saveBarsStyle(after);
		}
		finally
		{
			selfEditing = false;
		}
		if (refresh)
		{
			rebuild();
		}
	}

	private void editNameplateStyle(Consumer<BarOverrides> change, boolean refresh)
	{
		BarOverrides after = plugin.getNameplateOverrides();
		change.accept(after);
		selfEditing = true;
		try
		{
			plugin.saveNameplateStyle(after);
		}
		finally
		{
			selfEditing = false;
		}
		if (refresh)
		{
			rebuild();
		}
	}

	private static JLabel smallNote(String text)
	{
		// A set width, so the text wraps to the card and the label is as tall as the wrapped text
		JLabel note = new JLabel("<html><div style='width:" + NOTE_WIDTH + "px'>" + text + "</div></html>");
		note.setFont(FontManager.getRunescapeSmallFont());
		note.setForeground(Color.GRAY);
		note.setAlignmentX(LEFT_ALIGNMENT);
		return note;
	}

	/**
	 * A labelled box for an NPC list, saved as you type, with any entries that can't be read listed under it.
	 */
	private JPanel listArea(String label, String key, String value, String tooltip)
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		panel.setAlignmentX(LEFT_ALIGNMENT);

		JLabel title = new JLabel(label);
		title.setToolTipText(tooltip);
		title.setAlignmentX(LEFT_ALIGNMENT);
		panel.add(title);

		JTextArea area = new JTextArea(value, 3, 20);
		area.setToolTipText(tooltip);
		JScrollPane scroll = new JScrollPane(area);
		scroll.setAlignmentX(LEFT_ALIGNMENT);
		panel.add(scroll);

		JLabel problems = new JLabel();
		problems.setFont(FontManager.getRunescapeSmallFont());
		problems.setForeground(new Color(255, 120, 100));
		problems.setAlignmentX(LEFT_ALIGNMENT);
		panel.add(problems);

		Runnable changed = () ->
		{
			List<String> found = NpcFilter.parse(area.getText()).getProblems();
			problems.setText(found.isEmpty() ? "" : "<html>" + String.join("<br>", found) + "</html>");
			problems.setVisible(!found.isEmpty());
		};
		changed.run();
		area.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				setConfig(key, area.getText());
				changed.run();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				setConfig(key, area.getText());
				changed.run();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
			}
		});
		return panel;
	}

	private void refreshDefaultSize()
	{
		if (defaultWidth == null || !defaultWidth.isShowing())
		{
			return;
		}
		refreshing = true;
		try
		{
			defaultWidth.setValue(config.barWidth());
			defaultHeight.setValue(config.barHeight());
		}
		finally
		{
			refreshing = false;
		}
	}

	private static final String KEEP_TIP = "How long a bar stays after you stop fighting, in seconds. Opponents shown"
		+ " before fighting stay while nearby.";
	private static final String DEATH_TIP = "<html>Fade out: the bar fades away. Hide at once: it goes as soon as the"
		+ " opponent dies. Keep at 0%: it stays, empty, until the Keep bars time ends.</html>";
	private static final String GROW_TIP = "<html>When a name or HP doesn't fit, the frame grows wider or its bars taller"
		+ " until it does, then goes back to its set size. The frame can change size as opponents come and go.</html>";
	private static final String SHRINK_TIP = "<html>When text doesn't fit, make it smaller (down to the smallest size) before"
		+ " shortening it with \"...\" or hiding it.</html>";
	private static final String QUEUED_TIP = "<html>Show the damage your attack is about to do before the hitsplat"
		+ " lands, worked out from your XP drop. Single-target attacks only:<br>in multi-combat, area attacks (burst and barrage, chinchompas, scythe on small NPCs and so on) show none. Its colour is under Style > Colours.</html>";
	private static final String PARTY_TARGETS_TIP = "<html>Give a bar to NPCs that RuneLite party members near you are"
		+ " attacking, once the game shows their health.<br>Works whether or not they run this plugin. Needs RuneLite's Party"
		+ " plugin. Only NPCs, never players.</html>";
	private static final String PARTY_TIP = "<html>Show queued damage from party members who also run this plugin, on"
		+ " your world.<br>"
		+ "Members without the plugin can't share it: only their own client knows what is still on its way.<br>Needs RuneLite's Party plugin. Colours are under Style > Colours.</html>";

	private static JPanel checkRow(String label, boolean value, Consumer<Boolean> onChange, String tooltip)
	{
		return PanelComponents.checkRow(label, value, onChange, tooltip);
	}

	private static final String LAYOUT_TIP = "<html>Horizontal stacks bars. Vertical stands them side by side,"
		+ " filling from the bottom: Width is then their length and Normal bar height their thickness.</html>";

	// Sharing

	private void exportSettings()
	{
		String json = transfer.export();
		Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(json), null);
		JOptionPane.showMessageDialog(this, "Your settings and groups are copied to the clipboard.\nPaste them anywhere"
			+ " to share or keep them; anyone can load them with Import.", "Exported", JOptionPane.INFORMATION_MESSAGE);
	}

	private void importSettings()
	{
		String text;
		try
		{
			text = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
		}
		catch (Exception e)
		{
			text = null;
		}
		try
		{
			SettingsTransfer.Parsed parsed = transfer.parse(text);
			int answer = JOptionPane.showConfirmDialog(this, "Replace your styles, HP bars, nameplates and groups"
					+ " with the copied settings (" + parsed.groups.size() + " group"
					+ (parsed.groups.size() == 1 ? "" : "s") + ")?\nTip: Export first if you want to keep your current"
					+ " setup.", "Import settings", JOptionPane.OK_CANCEL_OPTION);
			if (answer == JOptionPane.OK_OPTION)
			{
				applyImport(parsed);
			}
		}
		catch (SettingsTransfer.ImportException e)
		{
			JOptionPane.showMessageDialog(this, e.getMessage(), "Can't import", JOptionPane.WARNING_MESSAGE);
		}
	}

	private void editJson()
	{
		JTextArea area = new JTextArea(transfer.export(), 28, 60);
		area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		area.setTabSize(2);
		JScrollPane scroll = new JScrollPane(area);
		scroll.setPreferredSize(new Dimension(560, 480));
		String help = "Edit and press Apply. Colours are \"#AARRGGBB\". Settings you remove go back to their defaults.";
		while (true)
		{
			Object[] message = {help, scroll};
			int answer = JOptionPane.showOptionDialog(this, message, "Edit settings as JSON", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE, null, new Object[]{"Apply", "Cancel"}, "Apply");
			if (answer != 0)
			{
				return;
			}
			try
			{
				applyImport(transfer.parse(area.getText()));
				return;
			}
			catch (SettingsTransfer.ImportException e)
			{
				JOptionPane.showMessageDialog(this, e.getMessage(), "Can't apply", JOptionPane.WARNING_MESSAGE);
			}
		}
	}

	private void applyImport(SettingsTransfer.Parsed parsed)
	{
		selfEditing = true;
		try
		{
			transfer.apply(parsed, this);
		}
		finally
		{
			selfEditing = false;
		}
		rebuild();
		refreshPreview();
	}

	// Group edits

	private void addGroup()
	{
		HpGroup group = GroupStore.newGroup();
		group.setName("Group " + (store.getGroups().size() + 1));
		group.getMembers().add(new GroupMember());
		expandedCards.add(group.getId());
		store.update(GroupStore.Change.STRUCTURE, this, list -> list.add(group));
		rebuild();
	}

	private void addMember(String groupId, GroupMember member)
	{
		restructure(list ->
		{
			HpGroup g = findIn(list, groupId);
			if (g != null)
			{
				g.getMembers().add(member);
			}
		});
	}

	/** Adds the opponent being fought, or last fought, by name. */
	private void addCurrentOpponent(String groupId)
	{
		String name = plugin.getLastOpponentName();
		if (name == null || name.isEmpty())
		{
			JOptionPane.showMessageDialog(this, "Attack something first, then press this to add it by name.",
				"No opponent yet", JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		GroupMember member = new GroupMember();
		member.setName(name);
		addMember(groupId, member);
	}

	/** An edit that doesn't change the panel's structure, so no rebuild. */
	private void edit(String groupId, Consumer<HpGroup> change)
	{
		store.updateGroup(groupId, GroupStore.Change.STRUCTURE, this, change);
	}

	/** An edit that adds, removes or reorders things, so the panel is rebuilt. */
	private void restructure(Consumer<List<HpGroup>> change)
	{
		store.update(GroupStore.Change.STRUCTURE, this, change);
		rebuild();
	}

	private void editMember(String groupId, int index, Consumer<GroupMember> change)
	{
		edit(groupId, g ->
		{
			if (index < g.getMembers().size())
			{
				change.accept(g.getMembers().get(index));
			}
		});
	}

	private void restructureMember(String groupId, int index, Consumer<GroupMember> change)
	{
		restructure(list ->
		{
			HpGroup g = findIn(list, groupId);
			if (g != null && index < g.getMembers().size())
			{
				change.accept(g.getMembers().get(index));
			}
		});
	}

	private static <T> void moveItem(List<T> list, int index, int delta)
	{
		int target = index + delta;
		if (index >= 0 && index < list.size() && target >= 0 && target < list.size())
		{
			list.add(target, list.remove(index));
		}
	}

	private static HpGroup findIn(List<HpGroup> list, String id)
	{
		for (HpGroup group : list)
		{
			if (group.getId().equals(id))
			{
				return group;
			}
		}
		return null;
	}

	/**
	 * @return true if removing this member would lose settings the user made
	 */
	static boolean hasCustomSettings(GroupMember member)
	{
		return !member.getOverrides().isEmpty() || member.getWidthPercent() != GroupMember.MAX_WIDTH_PERCENT
			|| member.getHeightWeight() != 1 || member.getAnchor() != null || member.isShowNearby();
	}

	static String groupSummary(HpGroup group)
	{
		int members = group.getMembers().size();
		StringBuilder s = new StringBuilder();
		s.append(members).append(members == 1 ? " member" : " members");
		s.append(" · ").append(group.getLayout());
		if (group.getDefaults().getShape() != null)
		{
			s.append(" · ").append(group.getDefaults().getShape());
		}
		if (!group.isShowFrame())
		{
			s.append(" · nameplates only");
		}
		if (!group.isEnabled())
		{
			s.append(" · off");
		}
		return s.toString();
	}

	/**
	 * A collapsible section with a toggle header; remembers whether it's open by key.
	 */
	/**
	 * @return a style section's title, with how many settings it sets itself
	 */
	private static String styleTitle(String title, BarOverrides overrides)
	{
		int set = overrides.setCount();
		return set == 0 ? title : title + " (" + set + " set here)";
	}

	private JPanel collapsible(String title, String key, JComponent body)
	{
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setOpaque(false);

		boolean open = expandedSections.contains(key);
		JButton toggle = new JButton((open ? "▼ " : "▶ ") + title);
		toggle.setHorizontalAlignment(JButton.LEFT);
		toggle.setFocusPainted(false);
		toggle.setBorder(BorderFactory.createEmptyBorder(3, 2, 3, 2));
		toggle.setContentAreaFilled(false);
		toggle.setForeground(Color.WHITE);
		body.setVisible(open);
		toggle.addActionListener(e ->
		{
			boolean nowOpen = !body.isVisible();
			body.setVisible(nowOpen);
			toggle.setText((nowOpen ? "▼ " : "▶ ") + title);
			if (nowOpen)
			{
				expandedSections.add(key);
			}
			else
			{
				expandedSections.remove(key);
			}
			revalidate();
		});

		wrapper.add(toggle, BorderLayout.NORTH);
		wrapper.add(body, BorderLayout.CENTER);
		return wrapper;
	}

	private static <E> JComboBox<E> combo(E[] values, E selected, Consumer<E> onChange)
	{
		JComboBox<E> combo = new JComboBox<>(values);
		combo.setSelectedItem(selected);
		combo.setPreferredSize(new Dimension(110, 20));
		combo.addActionListener(e ->
		{
			@SuppressWarnings("unchecked")
			E value = (E) combo.getSelectedItem();
			onChange.accept(value);
		});
		return combo;
	}

	/**
	 * One custom group: header with name, enabled, move, duplicate and delete; then its settings and members.
	 */
	private class GroupCard extends JPanel
	{
		private final String groupId;
		private JSpinner widthSpinner;
		private JSpinner heightSpinner;
		private boolean refreshingSize;

		GroupCard(HpGroup group, int index, int count)
		{
			this.groupId = group.getId();
			setLayout(new BorderLayout());
			setOpaque(false);

			JTextField name = PanelComponents.textField(group.getName(), text -> edit(groupId, g -> g.setName(text)));
			name.setToolTipText("Group name, also shown on its frame in Preview");
			name.setMaximumSize(new Dimension(Integer.MAX_VALUE, name.getPreferredSize().height));

			add(card(groupId, name, groupSummary(group), headerButtons(group, index, count), () -> body(group)),
				BorderLayout.CENTER);
		}

		private JComponent body(HpGroup group)
		{
			BarAppearance global = BarAppearance.from(config).with(plugin.getBarsOverrides());
			JPanel body = new JPanel();
			body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
			body.setOpaque(false);
			body.add(collapsible("Frame", groupId + ":frame", frameSettings(group)));
			body.add(collapsible(styleTitle("Style for all bars in this group", group.getDefaults()), groupId + ":appearance",
				new OverridesEditor(group.getDefaults(), global, groupId + ":style", expandedSections, colorPickerManager,
					change -> edit(groupId, g -> change.accept(g.getDefaults())),
					change -> restructure(list ->
					{
						HpGroup g = findIn(list, groupId);
						if (g != null)
						{
							change.accept(g.getDefaults());
						}
					}), true).inheritsFrom("the HP bars style")));
			body.add(collapsible(styleTitle("Nameplate style for this group", group.getNameplateStyle()), groupId + ":nameplate",
				new OverridesEditor(group.getNameplateStyle(), plugin.getNameplateAppearance(null), groupId + ":np",
					expandedSections, colorPickerManager,
					change -> edit(groupId, g -> change.accept(g.getNameplateStyle())),
					change -> restructure(list ->
					{
						HpGroup g = findIn(list, groupId);
						if (g != null)
						{
							change.accept(g.getNameplateStyle());
						}
					}), true).inheritsFrom("the NPC nameplates style")));
			body.add(members(group, global.with(group.getDefaults())));
			return body;
		}

		private JPanel headerButtons(HpGroup group, int index, int count)
		{
			JCheckBox enabled = new JCheckBox("On");
			enabled.setOpaque(false);
			enabled.setFont(FontManager.getRunescapeSmallFont());
			enabled.setSelected(group.isEnabled());
			enabled.setToolTipText("On: this group's frame is used. Off: its opponents use the HP bars card.");
			enabled.addActionListener(e -> edit(groupId, g -> g.setEnabled(enabled.isSelected())));

			JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 0));
			buttons.setOpaque(false);
			buttons.add(enabled);
			JButton up = PanelComponents.smallButton("▲", "Move up (earlier groups win when two list the same name)",
				() -> restructure(list -> moveItem(list, index, -1)));
			up.setEnabled(index > 0);
			JButton down = PanelComponents.smallButton("▼", "Move down", () -> restructure(list -> moveItem(list, index, 1)));
			down.setEnabled(index < count - 1);
			buttons.add(up);
			buttons.add(down);
			buttons.add(PanelComponents.smallButton("⧉", "Duplicate this group", () ->
				restructure(list ->
				{
					HpGroup source = findIn(list, groupId);
					if (source != null)
					{
						HpGroup copy = store.duplicate(source);
						copy.setName(source.getName() + " (copy)");
						list.add(list.indexOf(source) + 1, copy);
						expandedCards.add(copy.getId());
					}
				})));
			buttons.add(PanelComponents.smallButton("×", "Delete group", () ->
			{
				int answer = JOptionPane.showConfirmDialog(this, "Delete the group \"" + group.getName() + "\"?",
					"Delete group", JOptionPane.YES_NO_OPTION);
				if (answer == JOptionPane.YES_OPTION)
				{
					restructure(list -> list.removeIf(g -> g.getId().equals(groupId)));
				}
			}));
			return buttons;
		}

		private JPanel frameSettings(HpGroup group)
		{
			JPanel panel = PanelComponents.section();
			panel.add(PanelComponents.row("Max bars", PanelComponents.intSpinner(group.getMaxBars(), HpGroup.MIN_MAX_BARS,
				HpGroup.MAX_MAX_BARS, 1, v -> edit(groupId, g -> g.setMaxBars(v))), "Most bars this frame shows at once"));
			panel.add(PanelComponents.row("Sort by", combo(SortMode.values(), group.getSortMode(),
				v -> edit(groupId, g -> g.setSortMode(v))), "Order of several bars for the same member, such as crystals"));
			panel.add(PanelComponents.row("Layout", combo(BarLayout.values(), group.getLayout(),
				v -> edit(groupId, g -> g.setLayout(v))), LAYOUT_TIP));
			panel.add(PanelComponents.row("New bars", combo(GrowDirection.values(), group.getGrowDirection(),
				v -> edit(groupId, g -> g.setGrowDirection(v))), "Where each next bar goes: below (or right of) the one"
				+ " before, or above (or left of) it"));
			panel.add(PanelComponents.row("Align", combo(BarAlignment.values(), group.getAlignment(),
				v -> edit(groupId, g -> g.setAlignment(v))), "How bars narrower than the frame line up, unless a bar sets"
				+ " its own anchor"));
			panel.add(PanelComponents.row("Spacing", PanelComponents.intSpinner(group.getSpacing(), 0, 20, 1,
				v -> edit(groupId, g -> g.setSpacing(v))), "Gap between bars, in pixels"));
			panel.add(PanelComponents.row("Keep bars for (s)", PanelComponents.intSpinner(group.getKeepBarsSeconds(),
				HpGroup.MIN_KEEP_BARS_SECONDS, HpGroup.MAX_KEEP_BARS_SECONDS, 1, v -> edit(groupId, g -> g.setKeepBarsSeconds(v))),
				KEEP_TIP));
			panel.add(PanelComponents.row("When an opponent dies", combo(DeathMode.values(), group.getDeath(),
				v -> edit(groupId, g -> g.setDeath(v))), DEATH_TIP));
			panel.add(PanelComponents.row("Fade time (ms)", PanelComponents.intSpinner(group.getFadeMs(), HpGroup.MIN_FADE_MS,
				HpGroup.MAX_FADE_MS, 100, v -> edit(groupId, g -> g.setFadeMs(v))), "How long the fade takes, when set to Fade out"));
			panel.add(checkRow("Queued damage", group.isShowQueuedDamage(),
				v -> edit(groupId, g -> g.setShowQueuedDamage(v)), QUEUED_TIP));
			panel.add(checkRow("Party queued damage", group.isShowPartyDamage(),
				v -> edit(groupId, g -> g.setShowPartyDamage(v)), PARTY_TIP));
			panel.add(checkRow("Show frame", group.isShowFrame(), v -> restructure(list ->
			{
				HpGroup g = findIn(list, groupId);
				if (g != null)
				{
					g.setShowFrame(v);
				}
			}), "<html>Off makes a group that only styles nameplates: its opponents keep their bars in the HP bars card.</html>"));
			panel.add(PanelComponents.row("Nameplates", combo(GroupNameplates.values(), group.getNameplates(),
				v -> edit(groupId, g -> g.setNameplates(v))), "<html>Bars over this group's NPCs in the game world. Default follows"
				+ " the NPC nameplates card; Always shows them even if the card is set to other NPCs or its lists leave these out;"
				+ " Never hides them. Needs nameplates turned on.</html>"));

			widthSpinner = PanelComponents.intSpinner(group.getWidth(), FrameLayout.MIN_BAR_WIDTH, FrameLayout.MAX_BAR_WIDTH, 5, v ->
			{
				if (!refreshingSize)
				{
					edit(groupId, g -> g.setWidth(v));
				}
			});
			heightSpinner = PanelComponents.intSpinner(group.getUnitHeight(), FrameLayout.MIN_BAR_HEIGHT, FrameLayout.MAX_BAR_HEIGHT, 1, v ->
			{
				if (!refreshingSize)
				{
					edit(groupId, g -> g.setUnitHeight(v));
				}
			});
			panel.add(PanelComponents.row("Width", widthSpinner, "Frame width in pixels. Also changes when you drag the"
				+ " frame."));
			panel.add(PanelComponents.row("Normal bar height", heightSpinner,
				"Height of a 100% bar in pixels. Also changes when you drag the frame."));
			panel.add(checkRow("Grow to fit text", group.isGrowToFit(), v -> edit(groupId, g -> g.setGrowToFit(v)), GROW_TIP));
			panel.add(checkRow("Shrink text to fit", group.isShrinkText(), v -> edit(groupId, g -> g.setShrinkText(v)),
				SHRINK_TIP));
			return panel;
		}

		void refreshSize(HpGroup group)
		{
			if (widthSpinner == null)
			{
				return;
			}
			refreshingSize = true;
			try
			{
				widthSpinner.setValue(group.getWidth());
				heightSpinner.setValue(group.getUnitHeight());
			}
			finally
			{
				refreshingSize = false;
			}
		}

		private JPanel members(HpGroup group, BarAppearance groupAppearance)
		{
			JPanel panel = new JPanel();
			panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
			panel.setOpaque(false);

			JPanel title = new JPanel(new BorderLayout());
			title.setOpaque(false);
			title.add(PanelComponents.heading("Members"), BorderLayout.WEST);
			JPanel addButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 0));
			addButtons.setOpaque(false);
			addButtons.add(PanelComponents.smallButton("+ Current", "Add the opponent you are fighting (or last fought)",
				() -> addCurrentOpponent(groupId)));
			addButtons.add(PanelComponents.smallButton("+ Add", "Add a member", () -> addMember(groupId, new GroupMember())));
			title.add(addButtons, BorderLayout.EAST);
			panel.add(title);

			panel.add(smallNote("In the order their bars show. An exact name beats a rule; ✓ means it matched in the"
				+ " last few minutes."));

			List<GroupMember> members = group.getMembers();
			for (int i = 0; i < members.size(); i++)
			{
				panel.add(memberRow(members.get(i), i, members.size(), groupAppearance));
			}
			return panel;
		}

		private JPanel memberRow(GroupMember member, int index, int count, BarAppearance groupAppearance)
		{
			JPanel wrapper = new JPanel(new BorderLayout());
			wrapper.setOpaque(false);
			wrapper.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));

			JPanel row = new JPanel(new BorderLayout(2, 0));
			row.setOpaque(false);
			JComboBox<MemberMatch> match = combo(MemberMatch.values(), member.getMatch(),
				v -> restructureMember(groupId, index, m -> m.setMatch(v)));
			match.setToolTipText("<html>What this member takes: an exact name, names containing some text, the boss on"
				+ " the game's boss bar, any NPC that isn't a boss, or any player you fight in PvP</html>");

			JLabel matched = new JLabel("✓");
			matched.setForeground(MATCHED);
			matched.setToolTipText("Matched an opponent in the last few minutes");
			Runnable refreshMatched = () -> matched.setVisible(plugin.wasMatchedRecently(groupId, index));
			refreshMatched.run();
			matchRefreshers.add(refreshMatched);

			JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 0));
			buttons.setOpaque(false);
			buttons.add(matched);
			JButton up = PanelComponents.smallButton("▲", "Move up", () -> restructure(list ->
			{
				HpGroup g = findIn(list, groupId);
				if (g != null)
				{
					moveItem(g.getMembers(), index, -1);
				}
			}));
			up.setEnabled(index > 0);
			JButton down = PanelComponents.smallButton("▼", "Move down", () -> restructure(list ->
			{
				HpGroup g = findIn(list, groupId);
				if (g != null)
				{
					moveItem(g.getMembers(), index, 1);
				}
			}));
			down.setEnabled(index < count - 1);
			buttons.add(up);
			buttons.add(down);
			buttons.add(PanelComponents.smallButton("×", "Remove", () ->
			{
				if (hasCustomSettings(member))
				{
					String label = member.label().isEmpty() ? "this member" : "\"" + member.label() + "\"";
					int answer = JOptionPane.showConfirmDialog(this, "Remove " + label + "? Its bar settings will be lost.",
						"Remove member", JOptionPane.YES_NO_OPTION);
					if (answer != JOptionPane.YES_OPTION)
					{
						return;
					}
				}
				restructure(list ->
				{
					HpGroup g = findIn(list, groupId);
					if (g != null && index < g.getMembers().size())
					{
						g.getMembers().remove(index);
					}
				});
			}));

			row.add(match, BorderLayout.CENTER);
			row.add(buttons, BorderLayout.EAST);

			JPanel top = new JPanel(new BorderLayout(0, 1));
			top.setOpaque(false);
			top.add(row, BorderLayout.NORTH);
			if (member.getMatch().isUsesText())
			{
				top.add(nameBox(member, index), BorderLayout.CENTER);
			}
			wrapper.add(top, BorderLayout.NORTH);

			JPanel settings = PanelComponents.section();
			settings.add(PanelComponents.row("Width %", PanelComponents.intSpinner(member.getWidthPercent(),
				GroupMember.MIN_WIDTH_PERCENT, GroupMember.MAX_WIDTH_PERCENT, 5,
				v -> editMember(groupId, index, m -> m.setWidthPercent(v))), "Bar width as a share of the frame"));
			settings.add(PanelComponents.row("Height %", PanelComponents.intSpinner(
				(int) Math.round(member.getHeightWeight() * 100), (int) (GroupMember.MIN_HEIGHT_WEIGHT * 100),
				(int) (GroupMember.MAX_HEIGHT_WEIGHT * 100), 25, v -> editMember(groupId, index, m -> m.setHeightWeight(v / 100.0))),
				"Bar height compared with a normal bar: 100% is normal, 200% twice as tall"));
			settings.add(PanelComponents.row("Anchor", anchorCombo(member.getAnchor(),
				v -> editMember(groupId, index, m -> m.setAnchor(v))), "Where this bar sits when it is narrower than the frame"));
			if (member.getMatch().isUsesText())
			{
				settings.add(checkRow("Show before fighting", member.isShowNearby(),
					v -> editMember(groupId, index, m -> m.setShowNearby(v)), "<html>Show a bar as soon as this"
					+ " opponent is nearby, without fighting it. It shows full health until someone damages it.</html>"));
			}
			settings.add(new OverridesEditor(member.getOverrides(), groupAppearance, groupId + ":member:" + index,
				expandedSections, colorPickerManager,
				change -> editMember(groupId, index, m -> change.accept(m.getOverrides())),
				change -> restructureMember(groupId, index, m -> change.accept(m.getOverrides())), true).inheritsFrom("this group's style"));

			String title = "Bar settings" + (member.getOverrides().isEmpty() ? "" : " (styled)");
			wrapper.add(collapsible(title, groupId + ":member:" + index, settings), BorderLayout.CENTER);
			return wrapper;
		}

		/**
		 * An editable name box that suggests opponents seen recently, so names are spelled as the game spells them.
		 */
		private JComboBox<String> nameBox(GroupMember member, int index)
		{
			JComboBox<String> box = new JComboBox<>();
			box.setEditable(true);
			box.setSelectedItem(member.getName());
			box.setToolTipText(member.getMatch() == MemberMatch.NAME
				? "Opponent name, as shown in game (not case sensitive). The list has opponents seen recently."
				: "Text the opponent's name contains (not case sensitive)");
			JTextField editor = (JTextField) box.getEditor().getEditorComponent();
			boolean[] filling = {false};
			editor.getDocument().addDocumentListener(new DocumentListener()
			{
				private void changed()
				{
					if (!filling[0])
					{
						String text = editor.getText();
						editMember(groupId, index, m -> m.setName(text));
					}
				}

				@Override
				public void insertUpdate(DocumentEvent e)
				{
					changed();
				}

				@Override
				public void removeUpdate(DocumentEvent e)
				{
					changed();
				}

				@Override
				public void changedUpdate(DocumentEvent e)
				{
				}
			});
			box.addPopupMenuListener(new PopupMenuListener()
			{
				@Override
				public void popupMenuWillBecomeVisible(PopupMenuEvent e)
				{
					// Fill the list with the latest names without touching what's typed
					filling[0] = true;
					try
					{
						String text = editor.getText();
						box.removeAllItems();
						for (String name : plugin.getRecentOpponents())
						{
							box.addItem(name);
						}
						if (box.getItemCount() == 0)
						{
							box.setToolTipText("Fight something and its name will be suggested here");
						}
						editor.setText(text);
					}
					finally
					{
						filling[0] = false;
					}
				}

				@Override
				public void popupMenuWillBecomeInvisible(PopupMenuEvent e)
				{
				}

				@Override
				public void popupMenuCanceled(PopupMenuEvent e)
				{
				}
			});
			return box;
		}

		private JComboBox<String> anchorCombo(BarAlignment selected, Consumer<BarAlignment> onChange)
		{
			BarAlignment[] values = BarAlignment.values();
			String[] labels = new String[values.length + 1];
			labels[0] = "Group default";
			for (int i = 0; i < values.length; i++)
			{
				labels[i + 1] = values[i].toString();
			}
			JComboBox<String> combo = new JComboBox<>(labels);
			combo.setSelectedIndex(selected == null ? 0 : selected.ordinal() + 1);
			combo.setPreferredSize(new Dimension(110, 20));
			combo.addActionListener(e ->
			{
				int i = combo.getSelectedIndex();
				onChange.accept(i <= 0 ? null : values[i - 1]);
			});
			return combo;
		}
	}
}
