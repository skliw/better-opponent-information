package com.betteropponentinfo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;

/**
 * Sidebar panel for creating and editing custom HP groups.
 * <p>
 * Runs on the Swing thread. Every edit goes straight to the {@link GroupStore}, which saves it; structural edits
 * (adding, removing, reordering) rebuild the panel.
 */
class GroupsPanel extends PluginPanel implements GroupStore.Listener
{
	private final GroupStore store;
	private final ColorPickerManager colorPickerManager;
	private final Supplier<String> currentOpponent;

	private final JPanel groupsContainer = new JPanel();
	private final Map<String, GroupCard> cards = new HashMap<>();

	// Remember what is expanded across rebuilds
	private final Set<String> expandedGroups = new HashSet<>();
	private final Set<String> expandedSections = new HashSet<>();

	GroupsPanel(GroupStore store, ColorPickerManager colorPickerManager, Supplier<String> currentOpponent)
	{
		this.store = store;
		this.colorPickerManager = colorPickerManager;
		this.currentOpponent = currentOpponent;

		setLayout(new BorderLayout(0, 6));
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		JPanel header = new JPanel(new BorderLayout(0, 4));
		header.setOpaque(false);
		JLabel title = new JLabel("HP Groups");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		header.add(title, BorderLayout.NORTH);

		JLabel help = new JLabel("<html>Each group is its own frame. Add members in the order their bars should show: an"
			+ " opponent's name, part of a name, any boss, or any other NPC. An exact name beats a rule. Opponents not in"
			+ " a group use the default group (plugin settings). Turn on Preview in the plugin"
			+ " settings to see and drag the frames (hold Alt).</html>");
		help.setFont(FontManager.getRunescapeSmallFont());
		help.setForeground(Color.LIGHT_GRAY);
		header.add(help, BorderLayout.CENTER);

		JPanel addButtons = new JPanel(new java.awt.GridLayout(1, 2, 4, 0));
		addButtons.setOpaque(false);
		JButton add = new JButton("Add group");
		add.addActionListener(e -> addGroup());
		JButton preset = new JButton("Boss + minions");
		preset.setToolTipText("Add two groups: one frame for bosses and one for every other NPC");
		preset.addActionListener(e -> addBossAndMinions());
		addButtons.add(add);
		addButtons.add(preset);
		header.add(addButtons, BorderLayout.SOUTH);
		add(header, BorderLayout.NORTH);

		groupsContainer.setLayout(new BoxLayout(groupsContainer, BoxLayout.Y_AXIS));
		groupsContainer.setOpaque(false);
		add(groupsContainer, BorderLayout.CENTER);

		store.addListener(this);
		rebuild();
	}

	void dispose()
	{
		store.removeListener(this);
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
				// A frame was dragged: just update the size fields, keeping focus and scroll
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
		groupsContainer.removeAll();
		cards.clear();

		List<HpGroup> groups = store.getGroups();
		if (groups.isEmpty())
		{
			JLabel empty = new JLabel("<html>No groups yet. Add one to give an encounter its own frame, for example a"
				+ " boss with its minions under it.</html>");
			empty.setFont(FontManager.getRunescapeSmallFont());
			empty.setForeground(Color.GRAY);
			groupsContainer.add(empty);
		}

		for (int i = 0; i < groups.size(); i++)
		{
			HpGroup group = groups.get(i);
			GroupCard card = new GroupCard(group, i, groups.size());
			cards.put(group.getId(), card);
			groupsContainer.add(card);
			groupsContainer.add(javax.swing.Box.createVerticalStrut(6));
		}

		groupsContainer.revalidate();
		groupsContainer.repaint();
	}

	// Edits

	private void addGroup()
	{
		HpGroup group = GroupStore.newGroup();
		group.setName("Group " + (store.getGroups().size() + 1));
		group.getMembers().add(new GroupMember());
		expandedGroups.add(group.getId());
		store.update(GroupStore.Change.STRUCTURE, this, list -> list.add(group));
		rebuild();
	}

	/**
	 * Preset: a frame for bosses and a frame for every other NPC.
	 */
	private void addBossAndMinions()
	{
		HpGroup bosses = GroupStore.newGroup();
		bosses.setName("Bosses");
		bosses.setMaxBars(1);
		GroupMember boss = new GroupMember();
		boss.setMatch(MemberMatch.ANY_BOSS);
		bosses.getMembers().add(boss);

		HpGroup minions = GroupStore.newGroup();
		minions.setName("Minions");
		minions.setMaxBars(4);
		minions.setUnitHeight(16);
		GroupMember other = new GroupMember();
		other.setMatch(MemberMatch.ANY_OTHER);
		minions.getMembers().add(other);

		expandedGroups.add(bosses.getId());
		expandedGroups.add(minions.getId());
		store.update(GroupStore.Change.STRUCTURE, this, list ->
		{
			list.add(bosses);
			list.add(minions);
		});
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
		String name = currentOpponent.get();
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
	 * A collapsible section with a toggle header; remembers whether it's open by key.
	 */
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

	/**
	 * One group: header with name, enabled, move and delete; then its settings and members.
	 */
	private class GroupCard extends JPanel
	{
		private final String groupId;
		private JSpinner widthSpinner;
		private JSpinner heightSpinner;
		private boolean refreshing;

		GroupCard(HpGroup group, int index, int count)
		{
			this.groupId = group.getId();
			setLayout(new BorderLayout());
			setBackground(PanelComponents.CARD_BACKGROUND);
			setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

			add(header(group, index, count), BorderLayout.NORTH);

			JPanel body = new JPanel();
			body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
			body.setOpaque(false);
			body.add(collapsible("Frame", groupId + ":frame", frameSettings(group)));
			body.add(collapsible("Appearance (all bars)", groupId + ":appearance",
				new OverridesEditor(group.getDefaults(), colorPickerManager,
					change -> edit(groupId, g -> change.accept(g.getDefaults())))));
			body.add(members(group));
			body.setVisible(expandedGroups.contains(groupId));
			add(body, BorderLayout.CENTER);
		}

		private JPanel header(HpGroup group, int index, int count)
		{
			JPanel header = new JPanel(new BorderLayout(4, 0));
			header.setOpaque(false);

			boolean open = expandedGroups.contains(groupId);
			JButton expand = PanelComponents.smallButton(open ? "▼" : "▶", "Show or hide this group's settings", () ->
			{
				if (!expandedGroups.remove(groupId))
				{
					expandedGroups.add(groupId);
				}
				rebuild();
			});

			JTextField name = PanelComponents.textField(group.getName(), text -> edit(groupId, g -> g.setName(text)));
			name.setToolTipText("Group name");

			JCheckBox enabled = new JCheckBox();
			enabled.setOpaque(false);
			enabled.setSelected(group.isEnabled());
			enabled.setToolTipText("Enabled");
			enabled.addActionListener(e -> edit(groupId, g -> g.setEnabled(enabled.isSelected())));

			JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 0));
			buttons.setOpaque(false);
			buttons.add(enabled);
			JButton up = PanelComponents.smallButton("▲", "Move up (earlier groups win when two list the same name)",
				() -> restructure(list -> moveItem(list, index, -1)));
			up.setEnabled(index > 0);
			JButton down = PanelComponents.smallButton("▼", "Move down", () -> restructure(list -> moveItem(list, index, 1)));
			down.setEnabled(index < count - 1);
			buttons.add(up);
			buttons.add(down);
			buttons.add(PanelComponents.smallButton("×", "Delete group", () ->
			{
				int answer = JOptionPane.showConfirmDialog(this, "Delete the group \"" + group.getName() + "\"?",
					"Delete group", JOptionPane.YES_NO_OPTION);
				if (answer == JOptionPane.YES_OPTION)
				{
					restructure(list -> list.removeIf(g -> g.getId().equals(groupId)));
				}
			}));

			header.add(expand, BorderLayout.WEST);
			header.add(name, BorderLayout.CENTER);
			header.add(buttons, BorderLayout.EAST);
			return header;
		}

		private JPanel frameSettings(HpGroup group)
		{
			JPanel panel = PanelComponents.section();
			panel.add(PanelComponents.row("Max bars", PanelComponents.intSpinner(group.getMaxBars(), HpGroup.MIN_MAX_BARS,
				HpGroup.MAX_MAX_BARS, 1, v -> edit(groupId, g -> g.setMaxBars(v))), "Most bars this frame shows at once"));
			panel.add(PanelComponents.row("Sort by", combo(SortMode.values(), group.getSortMode(),
				v -> edit(groupId, g -> g.setSortMode(v))), "Order of several bars for the same member, such as crystals"));
			panel.add(PanelComponents.row("Grow", combo(GrowDirection.values(), group.getGrowDirection(),
				v -> edit(groupId, g -> g.setGrowDirection(v))), "Which way bars are stacked"));
			panel.add(PanelComponents.row("Align", combo(BarAlignment.values(), group.getAlignment(),
				v -> edit(groupId, g -> g.setAlignment(v))), "How bars narrower than the frame line up, unless a bar sets its own anchor"));
			panel.add(PanelComponents.row("Spacing", PanelComponents.intSpinner(group.getSpacing(), 0, 20, 1,
				v -> edit(groupId, g -> g.setSpacing(v))), "Gap between bars, in pixels"));

			widthSpinner = PanelComponents.intSpinner(group.getWidth(), FrameLayout.MIN_BAR_WIDTH, FrameLayout.MAX_BAR_WIDTH, 5, v ->
			{
				if (!refreshing)
				{
					edit(groupId, g -> g.setWidth(v));
				}
			});
			heightSpinner = PanelComponents.intSpinner(group.getUnitHeight(), FrameLayout.MIN_BAR_HEIGHT, FrameLayout.MAX_BAR_HEIGHT, 1, v ->
			{
				if (!refreshing)
				{
					edit(groupId, g -> g.setUnitHeight(v));
				}
			});
			panel.add(PanelComponents.row("Width", widthSpinner, "Frame width. Also changes when you drag the frame."));
			panel.add(PanelComponents.row("Bar height", heightSpinner,
				"Height of a 100% bar. Also changes when you drag the frame."));
			return panel;
		}

		void refreshSize(HpGroup group)
		{
			if (widthSpinner == null)
			{
				return;
			}
			refreshing = true;
			try
			{
				widthSpinner.setValue(group.getWidth());
				heightSpinner.setValue(group.getUnitHeight());
			}
			finally
			{
				refreshing = false;
			}
		}

		private JPanel members(HpGroup group)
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

			List<GroupMember> members = group.getMembers();
			for (int i = 0; i < members.size(); i++)
			{
				panel.add(memberRow(members.get(i), i, members.size()));
			}
			return panel;
		}

		private JPanel memberRow(GroupMember member, int index, int count)
		{
			JPanel wrapper = new JPanel(new BorderLayout());
			wrapper.setOpaque(false);
			wrapper.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));

			JPanel row = new JPanel(new BorderLayout(2, 0));
			row.setOpaque(false);
			JComboBox<MemberMatch> match = combo(MemberMatch.values(), member.getMatch(), v ->
				restructure(list ->
				{
					HpGroup g = findIn(list, groupId);
					if (g != null && index < g.getMembers().size())
					{
						g.getMembers().get(index).setMatch(v);
					}
				}));
			match.setToolTipText("<html>What this member takes: an exact name, names containing some text, the boss on"
				+ " the game's boss bar, or any NPC that isn't a boss</html>");

			JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 0));
			buttons.setOpaque(false);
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
			buttons.add(PanelComponents.smallButton("×", "Remove", () -> restructure(list ->
			{
				HpGroup g = findIn(list, groupId);
				if (g != null && index < g.getMembers().size())
				{
					g.getMembers().remove(index);
				}
			})));

			row.add(match, BorderLayout.CENTER);
			row.add(buttons, BorderLayout.EAST);

			JPanel top = new JPanel(new BorderLayout(0, 1));
			top.setOpaque(false);
			top.add(row, BorderLayout.NORTH);
			if (member.getMatch().isUsesText())
			{
				JTextField name = PanelComponents.textField(member.getName(),
					text -> editMember(groupId, index, m -> m.setName(text)));
				name.setToolTipText(member.getMatch() == MemberMatch.NAME
					? "Opponent name, as shown in game (not case sensitive)"
					: "Text the opponent's name contains (not case sensitive)");
				top.add(name, BorderLayout.CENTER);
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
			settings.add(new OverridesEditor(member.getOverrides(), colorPickerManager,
				change -> editMember(groupId, index, m -> change.accept(m.getOverrides()))));

			wrapper.add(collapsible("Bar settings", groupId + ":member:" + index, settings), BorderLayout.CENTER);
			return wrapper;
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

		private <E> JComboBox<E> combo(E[] values, E selected, Consumer<E> onChange)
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
	}
}
