package com.betteropponentinfo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;

/**
 * Edits a {@link BarOverrides}. Every setting can be left at "Default", which uses the next level up.
 */
class OverridesEditor extends JPanel
{
	private static final String DEFAULT = "Default";

	private final ColorPickerManager colorPickerManager;
	private final Consumer<Consumer<BarOverrides>> apply;

	/**
	 * @param apply runs a change against the stored overrides and saves it
	 */
	OverridesEditor(BarOverrides current, ColorPickerManager colorPickerManager, Consumer<Consumer<BarOverrides>> apply)
	{
		this.colorPickerManager = colorPickerManager;
		this.apply = apply;

		setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
		setOpaque(false);

		add(colorRow("Health", current.getHealthColor(), BarOverrides::setHealthColor));
		add(colorRow("Missing health", current.getBackgroundColor(), BarOverrides::setBackgroundColor));
		add(colorRow("Border", current.getBorderColor(), BarOverrides::setBorderColor));
		add(enumRow("Marker", TextPosition.values(), current.getMarkerPosition(), BarOverrides::setMarkerPosition,
			"Where to put the * on opponents you've hit"));
		add(enumRow("Name", TextPosition.values(), current.getNamePosition(), BarOverrides::setNamePosition, null));
		add(enumRow("Level", TextPosition.values(), current.getLevelPosition(), BarOverrides::setLevelPosition, null));
		add(enumRow("HP", TextPosition.values(), current.getHpPosition(), BarOverrides::setHpPosition, null));
		add(enumRow("HP format", HpDisplay.values(), current.getHpFormat(), BarOverrides::setHpFormat, null));
		add(sizeRow("Name size", current.getNameSize(), BarOverrides::setNameSize,
			"Text size of the name, level and marker"));
		add(sizeRow("HP size", current.getHpSize(), BarOverrides::setHpSize, "Text size of the hitpoints"));
		add(extraBarRow(current.getExtraBarPercent()));
		add(PanelComponents.row("Breakpoints",
			sized(PanelComponents.textField(current.getBreakpoints() == null ? "" : current.getBreakpoints(),
				text -> apply.accept(o -> o.setBreakpoints(text.trim().isEmpty() ? null : text.trim())))),
			"Percentages to split the bar at, for example 75, 50, 25. Blank uses the global list."));
	}

	private static <T extends javax.swing.JComponent> T sized(T component)
	{
		component.setPreferredSize(new Dimension(110, 20));
		return component;
	}

	private <E extends Enum<E>> JPanel enumRow(String label, E[] values, E current, BiConsumer<BarOverrides, E> setter,
		String tooltip)
	{
		JComboBox<Object> combo = new JComboBox<>();
		combo.addItem(DEFAULT);
		for (E value : values)
		{
			combo.addItem(value);
		}
		combo.setSelectedItem(current == null ? DEFAULT : current);
		combo.addActionListener(e ->
		{
			Object selected = combo.getSelectedItem();
			@SuppressWarnings("unchecked")
			E value = selected == DEFAULT ? null : (E) selected;
			apply.accept(o -> setter.accept(o, value));
		});
		return PanelComponents.row(label, sized(combo), tooltip);
	}

	/**
	 * A text size, in steps of 2, or Default.
	 */
	private JPanel sizeRow(String label, Integer current, BiConsumer<BarOverrides, Integer> setter, String tooltip)
	{
		JComboBox<Object> combo = new JComboBox<>();
		combo.addItem(DEFAULT);
		for (int size = BarTextPainter.MIN_TEXT_SIZE; size <= BarTextPainter.MAX_TEXT_SIZE; size += 2)
		{
			combo.addItem(size);
		}
		combo.setSelectedItem(current == null ? DEFAULT : current);
		combo.addActionListener(e ->
		{
			Object selected = combo.getSelectedItem();
			Integer value = selected instanceof Integer ? (Integer) selected : null;
			apply.accept(o -> setter.accept(o, value));
		});
		return PanelComponents.row(label, sized(combo), tooltip);
	}

	/**
	 * Extra bar height as a percentage of the bar, in steps of 10, or Default.
	 */
	private JPanel extraBarRow(Integer current)
	{
		JComboBox<String> combo = new JComboBox<>();
		combo.addItem(DEFAULT);
		for (int percent = BarRenderer.MIN_EXTRA_BAR_PERCENT; percent <= BarRenderer.MAX_EXTRA_BAR_PERCENT; percent += 10)
		{
			combo.addItem(percent + "%");
		}
		combo.setSelectedItem(current == null ? DEFAULT : current + "%");
		combo.addActionListener(e ->
		{
			String selected = (String) combo.getSelectedItem();
			Integer value = selected == null || DEFAULT.equals(selected) ? null : Integer.valueOf(selected.replace("%", ""));
			apply.accept(o -> o.setExtraBarPercent(value));
		});
		return PanelComponents.row("Extra bar", sized(combo),
			"How much of the bar's height the extra bar (such as a boss charge bar) takes");
	}

	private JPanel colorRow(String label, Integer current, BiConsumer<BarOverrides, Integer> setter)
	{
		JPanel control = new JPanel(new BorderLayout(2, 0));
		control.setOpaque(false);

		JCheckBox custom = new JCheckBox();
		custom.setOpaque(false);
		custom.setSelected(current != null);
		custom.setToolTipText("Use a custom colour instead of the default");

		Color initial = current != null ? new Color(current, true) : Color.GRAY;
		JButton swatch = new JButton();
		swatch.setPreferredSize(new Dimension(40, 18));
		swatch.setBackground(initial);
		swatch.setBorder(BorderFactory.createLineBorder(Color.BLACK));
		swatch.setEnabled(current != null);
		swatch.setToolTipText("Pick a colour");

		custom.addActionListener(e ->
		{
			swatch.setEnabled(custom.isSelected());
			Integer value = custom.isSelected() ? swatch.getBackground().getRGB() : null;
			apply.accept(o -> setter.accept(o, value));
		});

		swatch.addActionListener(e ->
		{
			RuneliteColorPicker picker = colorPickerManager.create(SwingUtilities.windowForComponent(this),
				swatch.getBackground(), label, false);
			picker.setLocationRelativeTo(swatch);
			picker.setOnColorChange(color ->
			{
				swatch.setBackground(color);
				apply.accept(o -> setter.accept(o, color.getRGB()));
			});
			picker.setVisible(true);
		});

		control.add(custom, BorderLayout.WEST);
		control.add(swatch, BorderLayout.CENTER);
		return PanelComponents.row(label, control, null);
	}

}
