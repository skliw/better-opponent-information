package com.opponenthealthbars;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;

/**
 * Edits a {@link BarOverrides}, in collapsible sections. Every setting can be left at Default, which shows the value
 * it inherits from the level above. Changed settings are marked and can be reset one by one or all at once.
 */
class OverridesEditor extends JPanel
{
	static final Color CHANGED = new Color(255, 200, 0);

	private static final String STYLE = "Style";
	private static final String COLOURS = "Colours";
	private static final String TEXT = "Text";
	private static final String BREAKPOINTS = "Breakpoints";

	/** A combo box choice; null value means Default. */
	private static final class Choice
	{
		final Object value;
		final String text;

		Choice(Object value, String text)
		{
			this.value = value;
			this.text = text;
		}

		@Override
		public String toString()
		{
			return text;
		}
	}

	/** One setting's row, for markers and resets. */
	private static final class Row
	{
		final String baseLabel;
		final JLabel label;
		final JButton reset;
		final Function<BarOverrides, Object> get;

		Row(String baseLabel, JLabel label, JButton reset, Function<BarOverrides, Object> get)
		{
			this.baseLabel = baseLabel;
			this.label = label;
			this.reset = reset;
			this.get = get;
		}
	}

	private static final class Section
	{
		final String title;
		final JButton toggle;
		final JPanel body;
		final List<Row> rows = new ArrayList<>();
		TextPositionPicker picker;

		Section(String title, JButton toggle, JPanel body)
		{
			this.title = title;
			this.toggle = toggle;
			this.body = body;
		}
	}

	private final BarOverrides local;
	private final BarAppearance inherited;
	private final ColorPickerManager colorPickerManager;
	private final Consumer<Consumer<BarOverrides>> apply;
	private final Consumer<Consumer<BarOverrides>> applyAndRefresh;
	// False in the global card: there's no level above, so dropdowns list only real values
	private final Map<String, Section> sections = new LinkedHashMap<>();
	private final JButton resetAll;
	// How many settings are set here, and what the rest follows
	private final JLabel summary = new JLabel();
	// Room for the summary beside the Reset all button
	private static final int SUMMARY_WIDTH = PluginPanel.PANEL_WIDTH - 110;
	private String above = "the level above";
	// Set while a reset puts a control back, so the control's listener doesn't save again
	private boolean updating;

	/**
	 * @param current the stored overrides (not changed; a copy is kept)
	 * @param inherited what every setting gets when left at Default
	 * @param sectionKey prefix for remembering which sections are open
	 * @param openSections shared set of open section keys, kept across rebuilds
	 * @param apply runs a change against the stored overrides and saves it
	 * @param applyAndRefresh like apply, for changes to many settings at once; the panel is rebuilt to show them
	 * @param withBreakpoints show the per-bar breakpoints section
	 */
	OverridesEditor(BarOverrides current, BarAppearance inherited, String sectionKey, Set<String> openSections,
		ColorPickerManager colorPickerManager, Consumer<Consumer<BarOverrides>> apply,
		Consumer<Consumer<BarOverrides>> applyAndRefresh, boolean withBreakpoints)
	{
		this.local = current.copy();
		this.inherited = inherited;
		this.colorPickerManager = colorPickerManager;
		this.apply = apply;
		this.applyAndRefresh = applyAndRefresh;

		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);

		JPanel top = new JPanel(new BorderLayout(4, 0));
		top.setOpaque(false);
		summary.setFont(FontManager.getRunescapeSmallFont());
		top.add(summary, BorderLayout.CENTER);
		resetAll = PanelComponents.smallButton("Reset all", "Set every style setting here back to Default", () ->
		{
			int answer = JOptionPane.showConfirmDialog(this, "Set every style setting here back to Default?",
				"Reset all", JOptionPane.YES_NO_OPTION);
			if (answer == JOptionPane.YES_OPTION)
			{
				applyAndRefresh.accept(BarOverrides::clear);
			}
		});
		top.add(resetAll, BorderLayout.EAST);
		top.setAlignmentX(LEFT_ALIGNMENT);
		add(top);

		// Style
		Section style = section(STYLE, sectionKey, openSections);
		style.body.add(themeSwatches());
		enumRow(style, "Shape", BarShape.values(), BarOverrides::getShape, BarOverrides::setShape,
			inherited.getShape(), "Old School is the game's look; Modern is rounded; Slim is thin; Segmented has notches");
		enumRow(style, "Color mode", ColorMode.values(), BarOverrides::getColorMode, BarOverrides::setColorMode,
			inherited.getColorMode(), "Gradient shifts from the health color to the low health color as HP drops");
		intRow(style, "Border width", 0, 4, 1, "", BarOverrides::getBorderWidth, BarOverrides::setBorderWidth,
			inherited.getBorderWidth(), "Border thickness in pixels");
		intRow(style, "Second boss bar height", BarRenderer.MIN_EXTRA_BAR_PERCENT, BarRenderer.MAX_EXTRA_BAR_PERCENT, 10,
			"%",
			BarOverrides::getExtraBarPercent, BarOverrides::setExtraBarPercent, inherited.getExtraBarPercent(),
			"Some bosses have a second bar under their health, such as a shield or charge bar. This is how much of"
				+ " the bar's height it takes.");

		// Colours
		Section colours = section(COLOURS, sectionKey, openSections);
		colorRow(colours, "Health", BarOverrides::getHealthColor, BarOverrides::setHealthColor, inherited.getHealthColor());
		colorRow(colours, "Low health", BarOverrides::getLowHealthColor, BarOverrides::setLowHealthColor,
			inherited.getLowHealthColor());
		colorRow(colours, "Missing health", BarOverrides::getBackgroundColor, BarOverrides::setBackgroundColor,
			inherited.getBackgroundColor());
		colorRow(colours, "Border", BarOverrides::getBorderColor, BarOverrides::setBorderColor, inherited.getBorderColor());
		colorRow(colours, "Queued damage", BarOverrides::getQueuedColor, BarOverrides::setQueuedColor,
			inherited.getQueuedColor());
		colorRow(colours, "Party damage", BarOverrides::getPartyColor, BarOverrides::setPartyColor,
			inherited.getPartyColor() != null ? inherited.getPartyColor() : PartyColors.PALETTE[0],
			inherited.getPartyColor() != null ? "One colour for every party member's queued damage"
				: "Default: each party member gets their own colour. Tick to use one colour for everyone.");
		colorRow(colours, "Second boss bar", BarOverrides::getExtraBarColor, BarOverrides::setExtraBarColor,
			inherited.getExtraBarColor());
		colorRow(colours, "Text", BarOverrides::getTextColor, BarOverrides::setTextColor, inherited.getTextColor());

		// Text
		Section text = section(TEXT, sectionKey, openSections);
		text.picker = new TextPositionPicker(
			field -> position(local, field),
			inherited::position,
			(field, position) -> change(o -> setPosition(o, field, position)),
			this::updateMarkers);
		text.body.add(text.picker);
		enumRow(text, "HP format", HpDisplay.values(), BarOverrides::getHpFormat, BarOverrides::setHpFormat,
			inherited.getHpDisplay(), "Hitpoints as numbers, a percentage or both");
		enumRow(text, "Queued text", QueuedTextMode.values(), BarOverrides::getQueuedText, BarOverrides::setQueuedText,
			inherited.getQueuedText(), "What the Queued text shows: your queued damage, the party's, both added up, or both"
				+ " apart. Place it with the -Q chip above.");
		queuedColorRow(text, inherited.isQueuedTextColored());
		enumRow(text, "Font", BarFont.values(), BarOverrides::getFont, BarOverrides::setFont, inherited.getFont(),
			"Font for text on the bar. Custom uses the font named below.");
		textRow(text, "Custom font", BarOverrides::getCustomFont, BarOverrides::setCustomFont,
			"Name of a font installed on this PC, for example Arial. Blank uses "
				+ (blank(inherited.getCustomFont()) ? "the RuneScape font." : inherited.getCustomFont() + "."));
		intRow(text, "Name size", BarTextPainter.MIN_TEXT_SIZE, BarTextPainter.MAX_TEXT_SIZE, 2, "",
			BarOverrides::getNameSize, BarOverrides::setNameSize, inherited.getNameSize(),
			"Text size of the name, level and hit marker");
		intRow(text, "HP size", BarTextPainter.MIN_TEXT_SIZE, BarTextPainter.MAX_TEXT_SIZE, 2, "",
			BarOverrides::getHpSize, BarOverrides::setHpSize, inherited.getHpSize(), "Text size of the hitpoints and queued damage");
		boolRow(text, "Text shadow", BarOverrides::getTextShadow, BarOverrides::setTextShadow, inherited.isTextShadow(),
			"A shadow behind text so it reads on any colour. Light themes look better without it.");

		if (withBreakpoints)
		{
			Section breakpoints = section(BREAKPOINTS, sectionKey, openSections);
			textRow(breakpoints, "Split at %", BarOverrides::getBreakpoints, BarOverrides::setBreakpoints,
				"Percentages to split the bar at, for example 75, 50, 25. Blank uses the breakpoints list in the"
					+ " HP bars card.");
			intRow(breakpoints, "Gap", 0, 10, 1, " px", BarOverrides::getBreakpointGap, BarOverrides::setBreakpointGap,
				inherited.getBreakpointGap(), "Width of the gap drawn at each breakpoint");
		}

		updateMarkers();
	}

	private static boolean blank(String s)
	{
		return s == null || s.trim().isEmpty();
	}

	// Saving

	private void change(Consumer<BarOverrides> c)
	{
		c.accept(local);
		apply.accept(c);
		updateMarkers();
	}

	private void updateMarkers()
	{
		for (Section section : sections.values())
		{
			int count = 0;
			for (Row row : section.rows)
			{
				boolean set = row.get.apply(local) != null;
				count += set ? 1 : 0;
				row.label.setText(set ? "• " + row.baseLabel : row.baseLabel);
				row.label.setForeground(set ? CHANGED : Color.LIGHT_GRAY);
				row.reset.setVisible(set);
			}
			if (section.picker != null)
			{
				count += section.picker.changedCount();
			}
			section.toggle.setText((section.body.isVisible() ? "▼ " : "▶ ") + section.title
				+ (count > 0 ? " (" + count + " changed)" : ""));
			section.toggle.setForeground(count > 0 ? CHANGED : Color.WHITE);
		}
		resetAll.setEnabled(!local.isEmpty());
		int set = local.setCount();
		if (set == 0)
		{
			summary.setText("<html><div style='width:" + SUMMARY_WIDTH + "px'>Nothing set here: everything follows " + above
				+ ".</div></html>");
			summary.setForeground(Color.GRAY);
		}
		else
		{
			summary.setText("<html><div style='width:" + SUMMARY_WIDTH + "px'>" + set + (set == 1 ? " setting" : " settings") + " set here (marked •). These don't"
				+ " follow " + above + "; the rest do.</div></html>");
			summary.setForeground(CHANGED);
		}
		revalidate();
	}

	/**
	 * Name the level this editor's unset settings come from, for the summary line, for example "Shared style".
	 *
	 * @return this editor
	 */
	OverridesEditor inheritsFrom(String name)
	{
		above = name;
		updateMarkers();
		return this;
	}

	// Layout

	private Section section(String title, String sectionKey, Set<String> openSections)
	{
		String key = sectionKey + ":" + title;
		JPanel body = PanelComponents.section();
		body.setVisible(openSections.contains(key));

		JButton toggle = new JButton(title);
		toggle.setHorizontalAlignment(JButton.LEFT);
		toggle.setFocusPainted(false);
		toggle.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
		toggle.setContentAreaFilled(false);
		toggle.setFont(FontManager.getRunescapeSmallFont());

		Section section = new Section(title, toggle, body);
		toggle.addActionListener(e ->
		{
			body.setVisible(!body.isVisible());
			if (body.isVisible())
			{
				openSections.add(key);
			}
			else
			{
				openSections.remove(key);
			}
			updateMarkers();
		});

		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setOpaque(false);
		wrapper.add(toggle, BorderLayout.NORTH);
		wrapper.add(body, BorderLayout.CENTER);
		add(wrapper);
		sections.put(title, section);
		return section;
	}

	/**
	 * A setting with a wide control (dropdown, text box): the label and its reset button on one line, the control
	 * full width below, so neither is cut off.
	 */
	private void addRow(Section section, String text, JComponent control, String tooltip,
		Function<BarOverrides, Object> get, Runnable resetControl, Runnable resetValue)
	{
		JLabel label = rowLabel(text, tooltip, control);
		JButton reset = resetButton(resetControl, resetValue);

		JPanel top = new JPanel(new BorderLayout(3, 0));
		top.setOpaque(false);
		top.add(label, BorderLayout.CENTER);
		top.add(reset, BorderLayout.EAST);
		// Same height with or without the reset button, so rows don't jump
		top.setPreferredSize(new Dimension(10, 18));

		JPanel row = new JPanel(new BorderLayout(0, 1));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 3, 0));
		row.add(top, BorderLayout.NORTH);
		row.add(control, BorderLayout.CENTER);
		section.body.add(row);
		section.rows.add(new Row(text, label, reset, get));
	}

	/**
	 * A setting with a small control (colour): label, control and reset button on one line.
	 */
	private void addInlineRow(Section section, String text, JComponent control, String tooltip,
		Function<BarOverrides, Object> get, Runnable resetControl, Runnable resetValue)
	{
		JLabel label = rowLabel(text, tooltip, control);
		JButton reset = resetButton(resetControl, resetValue);

		JPanel right = new JPanel(new BorderLayout(1, 0));
		right.setOpaque(false);
		right.add(control, BorderLayout.CENTER);
		right.add(reset, BorderLayout.EAST);
		// Keep controls lined up whether or not the reset button shows
		right.setPreferredSize(new Dimension(88, 20));

		JPanel row = new JPanel(new BorderLayout(3, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
		row.add(label, BorderLayout.CENTER);
		row.add(right, BorderLayout.EAST);
		section.body.add(row);
		section.rows.add(new Row(text, label, reset, get));
	}

	private static JLabel rowLabel(String text, String tooltip, JComponent control)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		if (tooltip != null)
		{
			label.setToolTipText(tooltip);
			control.setToolTipText(tooltip);
		}
		return label;
	}

	private JButton resetButton(Runnable resetControl, Runnable resetValue)
	{
		return PanelComponents.smallButton("↺", "Back to Default", () ->
		{
			updating = true;
			try
			{
				resetControl.run();
			}
			finally
			{
				updating = false;
			}
			resetValue.run();
		});
	}

	private JComboBox<Choice> choiceCombo(List<Choice> choices, Object current)
	{
		JComboBox<Choice> combo = new JComboBox<>(choices.toArray(new Choice[0]));
		combo.setFont(FontManager.getRunescapeSmallFont());
		for (int i = 0; i < choices.size(); i++)
		{
			if (Objects.equals(choices.get(i).value, current))
			{
				combo.setSelectedIndex(i);
			}
		}
		return combo;
	}

	private <E extends Enum<E>> void enumRow(Section section, String label, E[] values,
		Function<BarOverrides, E> getter, BiConsumer<BarOverrides, E> setter, E inheritedValue, String tooltip)
	{
		List<Choice> choices = new ArrayList<>();
		for (E value : values)
		{
			choices.add(new Choice(value, value.toString()));
		}
		@SuppressWarnings("unchecked")
		BiConsumer<BarOverrides, Object> set = (o, v) -> setter.accept(o, (E) v);
		choiceRow(section, label, choices, inheritedValue, String.valueOf(inheritedValue), getter::apply, set, tooltip);
	}

	private void intRow(Section section, String label, int min, int max, int step, String unit,
		Function<BarOverrides, Integer> getter, BiConsumer<BarOverrides, Integer> setter, int inheritedValue, String tooltip)
	{
		List<Choice> choices = new ArrayList<>();
		for (int v = min; v <= max; v += step)
		{
			choices.add(new Choice(v, v + unit));
		}
		// A value from an older version or a JSON edit that isn't one of the steps
		for (Integer extra : new Integer[]{getter.apply(local), inheritedValue})
		{
			if (extra != null && (extra < min || extra > max || (extra - min) % step != 0))
			{
				choices.add(new Choice(extra, extra + unit));
			}
		}
		choiceRow(section, label, choices, inheritedValue, inheritedValue + unit, getter::apply,
			(o, v) -> setter.accept(o, (Integer) v), tooltip);
	}

	private void boolRow(Section section, String label, Function<BarOverrides, Boolean> getter,
		BiConsumer<BarOverrides, Boolean> setter, boolean inheritedValue, String tooltip)
	{
		List<Choice> choices = new ArrayList<>();
		choices.add(new Choice(true, "On"));
		choices.add(new Choice(false, "Off"));
		choiceRow(section, label, choices, inheritedValue, inheritedValue ? "On" : "Off", getter::apply,
			(o, v) -> setter.accept(o, (Boolean) v), tooltip);
	}

	private void queuedColorRow(Section section, boolean inheritedValue)
	{
		List<Choice> choices = new ArrayList<>();
		choices.add(new Choice(true, "Damage colours"));
		choices.add(new Choice(false, "Same as text"));
		choiceRow(section, "Queued colours", choices, inheritedValue, inheritedValue ? "Damage colours" : "Same as text",
			BarOverrides::getQueuedTextColored, (o, v) -> o.setQueuedTextColored((Boolean) v),
			"Damage colours: your number in the Queued damage colour and party numbers in the Party damage colour (or"
				+ " each member's own). Same as text: everything in the Text colour.");
	}

	/**
	 * A dropdown setting. Only real values are listed, showing what is in use; picking the inherited value counts as
	 * unchanged, and the row's reset button goes back to it.
	 */
	private void choiceRow(Section section, String label, List<Choice> values, Object inheritedValue,
		String inheritedText, Function<BarOverrides, Object> getter, BiConsumer<BarOverrides, Object> setter,
		String tooltip)
	{
		List<Choice> choices = new ArrayList<>(values);
		Object current = getter.apply(local);
		JComboBox<Choice> combo = choiceCombo(choices, current != null ? current : inheritedValue);
		combo.addActionListener(e ->
		{
			if (updating)
			{
				return;
			}
			Choice choice = (Choice) combo.getSelectedItem();
			Object value = choice == null ? null : choice.value;
			Object stored = Objects.equals(value, inheritedValue) ? null : value;
			change(o -> setter.accept(o, stored));
		});
		Runnable resetControl = () ->
		{
			for (int i = 0; i < choices.size(); i++)
			{
				if (Objects.equals(choices.get(i).value, inheritedValue))
				{
					combo.setSelectedIndex(i);
				}
			}
		};
		addRow(section, label, combo, tooltip, getter, resetControl, () -> change(o -> setter.accept(o, null)));
	}

	private void textRow(Section section, String label, Function<BarOverrides, String> getter,
		BiConsumer<BarOverrides, String> setter, String tooltip)
	{
		String current = getter.apply(local);
		JTextField field = PanelComponents.textField(current == null ? "" : current, text ->
		{
			if (!updating)
			{
				String value = text.trim().isEmpty() ? null : text.trim();
				change(o -> setter.accept(o, value));
			}
		});
		addRow(section, label, field, tooltip, getter::apply, () -> field.setText(""),
			() -> change(o -> setter.accept(o, null)));
	}

	private void colorRow(Section section, String label, Function<BarOverrides, Integer> getter,
		BiConsumer<BarOverrides, Integer> setter, Color inheritedColor)
	{
		colorRow(section, label, getter, setter, inheritedColor, null);
	}

	private void colorRow(Section section, String label, Function<BarOverrides, Integer> getter,
		BiConsumer<BarOverrides, Integer> setter, Color inheritedColor, String tooltip)
	{
		Integer current = getter.apply(local);
		Color fallback = inheritedColor != null ? inheritedColor : Color.GRAY;

		JPanel control = new JPanel(new BorderLayout(2, 0));
		control.setOpaque(false);

		JCheckBox custom = new JCheckBox();
		custom.setOpaque(false);
		custom.setSelected(current != null);
		custom.setToolTipText("Tick to use your own colour; untick to go back to the default");

		ColorSwatch swatch = new ColorSwatch(current != null ? new Color(current, true) : fallback, current == null);
		// The open colour picker, closed when the colour goes back to Default so it can't set it again
		RuneliteColorPicker[] openPicker = {null};
		Runnable closePicker = () ->
		{
			if (openPicker[0] != null)
			{
				openPicker[0].setOnColorChange(c ->
				{
				});
				openPicker[0].dispose();
				openPicker[0] = null;
			}
		};
		Runnable showDefault = () ->
		{
			closePicker.run();
			custom.setSelected(false);
			swatch.show(fallback, true);
		};

		Runnable openPickerAction = () ->
		{
			closePicker.run();
			RuneliteColorPicker picker = colorPickerManager.create(SwingUtilities.windowForComponent(this),
				swatch.getColor(), label, false);
			picker.setLocationRelativeTo(swatch);
			picker.setOnColorChange(color ->
			{
				swatch.show(color, false);
				custom.setSelected(true);
				change(o -> setter.accept(o, color.getRGB()));
			});
			openPicker[0] = picker;
			picker.setVisible(true);
		};

		custom.addActionListener(e ->
		{
			if (updating)
			{
				return;
			}
			if (custom.isSelected())
			{
				// Start from the default colour, so nothing changes until a colour is picked
				swatch.show(swatch.getColor(), false);
				change(o -> setter.accept(o, swatch.getColor().getRGB()));
				openPickerAction.run();
			}
			else
			{
				showDefault.run();
				change(o -> setter.accept(o, null));
			}
		});
		swatch.addMouseListener(new java.awt.event.MouseAdapter()
		{
			@Override
			public void mousePressed(java.awt.event.MouseEvent e)
			{
				if (!custom.isSelected())
				{
					custom.setSelected(true);
					change(o -> setter.accept(o, swatch.getColor().getRGB()));
				}
				openPickerAction.run();
			}
		});

		control.add(custom, BorderLayout.WEST);
		control.add(swatch, BorderLayout.CENTER);
		addInlineRow(section, label, control, tooltip, getter::apply, showDefault,
			() -> change(o -> setter.accept(o, null)));
	}

	/**
	 * Shows a colour. Painted by hand so it always shows the colour in use, whatever the look and feel does with
	 * disabled buttons. Default colours are drawn with a diagonal line.
	 */
	private static final class ColorSwatch extends JComponent
	{
		private Color color;
		private boolean isDefault;

		ColorSwatch(Color color, boolean isDefault)
		{
			setPreferredSize(new Dimension(40, 18));
			show(color, isDefault);
		}

		void show(Color color, boolean isDefault)
		{
			this.color = color;
			this.isDefault = isDefault;
			setToolTipText(isDefault ? "Default colour. Click to pick your own." : "Click to pick a colour");
			repaint();
		}

		Color getColor()
		{
			return color;
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			int w = getWidth();
			int h = getHeight();
			// Checks behind, so see-through colours look see-through
			g.setColor(Color.LIGHT_GRAY);
			g.fillRect(0, 0, w, h);
			g.setColor(Color.GRAY);
			for (int x = 0; x < w; x += 6)
			{
				for (int y = (x / 6 % 2) * 6; y < h; y += 12)
				{
					g.fillRect(x, y, 6, 6);
				}
			}
			g.setColor(color);
			g.fillRect(0, 0, w, h);
			if (isDefault)
			{
				g.setColor(new Color(0, 0, 0, 120));
				g.drawLine(0, h - 1, w - 1, 0);
			}
			g.setColor(Color.BLACK);
			g.drawRect(0, 0, w - 1, h - 1);
		}
	}

	/**
	 * Themes as small bar previews; clicking one fills in the shape, colour mode, colours and border.
	 */
	private JPanel themeSwatches()
	{
		JPanel wrapper = new JPanel(new BorderLayout(0, 2));
		wrapper.setOpaque(false);
		JLabel title = new JLabel("<html><div style='width:" + (PluginPanel.PANEL_WIDTH - 65) + "px'>Theme (click to apply)."
			+ " Sets the shape, colours and border here, so they stop following " + above + " until reset.</div></html>");
		title.setFont(FontManager.getRunescapeSmallFont());
		title.setForeground(Color.LIGHT_GRAY);
		title.setToolTipText("Sets the shape, color mode, colors and border; you can change them afterwards");
		wrapper.add(title, BorderLayout.NORTH);

		JPanel grid = new JPanel(new GridLayout(0, 2, 3, 3));
		grid.setOpaque(false);
		for (Theme theme : Theme.values())
		{
			JButton button = new JButton(shortName(theme), new ThemeIcon(theme));
			button.setHorizontalAlignment(JButton.LEFT);
			button.setFont(FontManager.getRunescapeSmallFont());
			button.setMargin(new java.awt.Insets(1, 2, 1, 2));
			button.setFocusPainted(false);
			button.setToolTipText(theme.getLabel());
			button.addActionListener(e -> applyAndRefresh.accept(theme::applyTo));
			grid.add(button);
		}
		wrapper.add(grid, BorderLayout.CENTER);
		wrapper.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
		return wrapper;
	}

	private static String shortName(Theme theme)
	{
		String label = theme.getLabel();
		String[] words = label.split(" ");
		// "Ornate fantasy" -> "Ornate", "Sci-fi neon" -> "Sci-fi"
		return words[0];
	}

	/**
	 * A mini bar drawn in the theme's colours.
	 */
	private static final class ThemeIcon implements Icon
	{
		private final Theme theme;

		ThemeIcon(Theme theme)
		{
			this.theme = theme;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			int w = getIconWidth();
			int h = getIconHeight();
			if (theme.getShape() == BarShape.SLIM)
			{
				// A thin bar in the middle
				y += h / 4;
				h -= h / 2;
			}
			g.setColor(theme.getMissing());
			g.fillRect(x, y, w, h);
			if (theme.getColorMode() == ColorMode.GRADIENT)
			{
				int fill = w * 2 / 3;
				for (int i = 0; i < fill; i++)
				{
					g.setColor(ColorMode.gradient(theme.getLowHealth(), theme.getHealth(), 0.3 + 0.7 * i / (double) fill));
					g.drawLine(x + i, y, x + i, y + h - 1);
				}
			}
			else
			{
				g.setColor(theme.getHealth());
				g.fillRect(x, y, w * 2 / 3, h);
			}
			if (theme.getShape() == BarShape.SEGMENTED)
			{
				g.setColor(theme.getBorder());
				for (int i = 1; i < 4; i++)
				{
					g.drawLine(x + w * i / 4, y, x + w * i / 4, y + h - 1);
				}
			}
			g.setColor(theme.getBorder());
			g.drawRect(x, y, w - 1, h - 1);
		}

		@Override
		public int getIconWidth()
		{
			return 24;
		}

		@Override
		public int getIconHeight()
		{
			return 8;
		}
	}

	// Text positions live in five fields

	static TextPosition position(BarOverrides o, BarText.Field field)
	{
		switch (field)
		{
			case MARKER:
				return o.getMarkerPosition();
			case NAME:
				return o.getNamePosition();
			case LEVEL:
				return o.getLevelPosition();
			case QUEUED:
				return o.getQueuedPosition();
			default:
				return o.getHpPosition();
		}
	}

	static void setPosition(BarOverrides o, BarText.Field field, TextPosition position)
	{
		switch (field)
		{
			case MARKER:
				o.setMarkerPosition(position);
				break;
			case NAME:
				o.setNamePosition(position);
				break;
			case LEVEL:
				o.setLevelPosition(position);
				break;
			case QUEUED:
				o.setQueuedPosition(position);
				break;
			default:
				o.setHpPosition(position);
				break;
		}
	}
}
