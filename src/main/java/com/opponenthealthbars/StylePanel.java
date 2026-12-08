package com.opponenthealthbars;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;

/**
 * The side panel: everything about how the bars look. It edits the same settings the plugin reads (hidden from
 * RuneLite's settings panel), so changes show on the bars at once, and changes made elsewhere (resizing the frame,
 * Preview in the settings) show here.
 */
class StylePanel extends PluginPanel
{
	private static final String GROUP = OpponentHealthBarsConfig.GROUP;
	// Sections open across rebuilds of the panel (the plugin turned off and on)
	private static final Set<String> OPEN = new HashSet<>(java.util.Arrays.asList("Theme", "Shape, size and colours", "Text"));

	private final OpponentHealthBarsConfig config;
	private final ConfigManager configManager;
	private final ColorPickerManager colorPickerManager;
	private final Consumer<Boolean> openChanged;

	// Puts a control back to its saved value, by setting key
	private final Map<String, Runnable> refreshers = new HashMap<>();
	// Every style setting, for Reset
	private final List<String> styleKeys = new ArrayList<>();
	// Set while a control is put back, so its listener doesn't save again
	private boolean updating;

	/**
	 * @param openChanged told when the panel is opened or closed
	 */
	StylePanel(OpponentHealthBarsConfig config, ConfigManager configManager, ColorPickerManager colorPickerManager,
		Consumer<Boolean> openChanged)
	{
		this.config = config;
		this.configManager = configManager;
		this.colorPickerManager = colorPickerManager;
		this.openChanged = openChanged;

		JPanel content = PanelComponents.column();
		content.add(PanelComponents.label("Opponent Health Bars", Color.WHITE));
		content.getComponent(0).setFont(FontManager.getRunescapeBoldFont());
		content.add(PanelComponents.note("How the bars look. Which opponents get bars, and for how long, is in the"
			+ " plugin's settings. Hold Alt to move or resize the bars.", Color.GRAY));

		JPanel top = new JPanel(new BorderLayout(4, 0));
		top.setOpaque(false);
		top.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
		JCheckBox preview = checkBox("Preview", "preview", config::preview,
			"Show sample bars so you can see your changes outside combat");
		top.add(preview, BorderLayout.CENTER);
		top.add(PanelComponents.smallButton("Reset style", "Put every setting in this panel back to the default",
			this::resetStyle), BorderLayout.EAST);
		content.add(top);

		content.add(themeSection());
		content.add(colourSection());
		content.add(textSection());
		content.add(queuedSection());

		PanelComponents.alignLeft(content);
		add(content, BorderLayout.NORTH);
	}

	@Override
	public void onActivate()
	{
		openChanged.accept(true);
	}

	@Override
	public void onDeactivate()
	{
		openChanged.accept(false);
	}

	/**
	 * A setting changed (here or elsewhere): show its saved value. Called from any thread.
	 */
	void settingChanged(String key)
	{
		Runnable refresh = refreshers.get(key);
		if (refresh != null)
		{
			SwingUtilities.invokeLater(() ->
			{
				updating = true;
				try
				{
					refresh.run();
				}
				finally
				{
					updating = false;
				}
			});
		}
	}

	private void save(String key, Object value)
	{
		if (updating)
		{
			return;
		}
		if (value == null)
		{
			configManager.unsetConfiguration(GROUP, key);
		}
		else
		{
			configManager.setConfiguration(GROUP, key, value);
		}
	}

	private void resetStyle()
	{
		int answer = JOptionPane.showConfirmDialog(this, "Put every setting in this panel back to the default?",
			"Reset style", JOptionPane.YES_NO_OPTION);
		if (answer == JOptionPane.YES_OPTION)
		{
			for (String key : styleKeys)
			{
				configManager.unsetConfiguration(GROUP, key);
			}
		}
	}

	// Sections

	private JPanel themeSection()
	{
		JPanel body = PanelComponents.column();
		body.add(PanelComponents.note("Click one to set the shape, colours and border. You can change them afterwards.",
			Color.LIGHT_GRAY));
		JPanel grid = new JPanel(new GridLayout(0, 2, 3, 3));
		grid.setOpaque(false);
		grid.setBorder(BorderFactory.createEmptyBorder(3, 0, 2, 0));
		for (Theme theme : Theme.values())
		{
			JButton button = new JButton(theme.getLabel(), new ThemeIcon(theme));
			button.setHorizontalAlignment(JButton.LEFT);
			button.setFont(FontManager.getRunescapeSmallFont());
			button.setMargin(new Insets(1, 2, 1, 2));
			button.setFocusPainted(false);
			button.addActionListener(e -> theme.apply(configManager));
			grid.add(button);
		}
		body.add(grid);
		return section("Theme", body);
	}

	private JPanel colourSection()
	{
		JPanel body = PanelComponents.column();
		enumRow(body, "Shape", "shape", BarShape.values(), config::shape,
			"Old School is the game's look; Modern is rounded; Slim is thin; Segmented has notches");
		enumRow(body, "Colour mode", "colorMode", ColorMode.values(), config::colorMode,
			"One health colour, or a gradient to the low health colour as health drops");
		colorRow(body, "Health", "healthColor", config::healthColor, false, null);
		colorRow(body, "Low health", "lowHealthColor", config::lowHealthColor, false, "Gradient colour near 0 HP");
		colorRow(body, "Missing health", "backgroundColor", config::backgroundColor, false, null);
		colorRow(body, "Border", "borderColor", config::borderColor, false, null);
		intRow(body, "Border width", "borderWidth", 0, 6, config::borderWidth, "Border thickness in pixels");
		colorRow(body, "Second bar", "extraBarColor", config::extraBarColor, false,
			"Colour of the second bar some bosses have under their health, such as a charge bar");
		intRow(body, "Second bar height %", "extraBarHeight", BarRenderer.MIN_EXTRA_BAR_PERCENT,
			BarRenderer.MAX_EXTRA_BAR_PERCENT, config::extraBarHeight, "Share of the bar's height the second bar takes");
		intRow(body, "Breakpoint width", "breakpointGap", 0, 10, config::breakpointGap,
			"Thickness in pixels of the line at each breakpoint and phase marker; 0 hides them");
		colorRow(body, "Breakpoint colour", "breakpointColor", config::breakpointColor, false,
			"Colour of the breakpoint lines. Fully see-through (the default) splits the bar into pieces; any other colour"
				+ " draws a solid line.");
		checkRow(body, "Game's special colours", "gameColors", config::gameColors,
			"Use the colours the game gives some health bars, such as blue for a boss's shield, orange for heat or pale"
				+ " blue for ice");
		checkRow(body, "Game's phase markers", "gameMarkers", config::gameMarkers,
			"Show the dividers the game draws on a boss's health bar, unless you've set breakpoints for it");
		// Size and layout
		intRow(body, "Width", OpponentHealthBarsConfig.BAR_WIDTH_KEY, FrameLayout.MIN_BAR_WIDTH,
			FrameLayout.MAX_BAR_WIDTH, config::barWidth, "Width of the bars; also set by resizing the frame with Alt held");
		intRow(body, "Height", OpponentHealthBarsConfig.BAR_HEIGHT_KEY, FrameLayout.MIN_BAR_HEIGHT,
			FrameLayout.MAX_BAR_HEIGHT, config::barHeight,
			"Height of each bar; also set by resizing the frame with Alt held");
		intRow(body, "Spacing", "barSpacing", 0, 20, config::barSpacing, "Gap between bars in pixels");
		enumRow(body, "Layout", "layout", BarLayout.values(), config::layout,
			"Bars side by side across, or standing upright");
		enumRow(body, "New bars", "growDirection", GrowDirection.values(), config::growDirection,
			"Where new bars appear");
		checkRow(body, "Grow to fit text", "growToFit", config::growToFit,
			"Make the frame bigger while text wouldn't fit");
		checkRow(body, "Shrink text to fit", "shrinkText", config::shrinkText,
			"Make text smaller while it wouldn't fit, before shortening it");
		return section("Shape, size and colours", body);
	}

	private JPanel textSection()
	{
		JPanel body = PanelComponents.column();
		body.add(PanelComponents.note("Pick a text, then click where it goes.", Color.LIGHT_GRAY));
		TextPositionPicker picker = new TextPositionPicker(this::position,
			(field, position) -> save(positionKey(field), position));
		body.add(picker);
		for (BarText.Field field : BarText.Field.values())
		{
			styleKeys.add(positionKey(field));
			refreshers.put(positionKey(field), picker::refresh);
		}
		enumRow(body, "HP format", "hpDisplay", HpDisplay.values(), config::hpDisplay,
			"HP as numbers, a percentage or both");
		enumRow(body, "Font", "font", BarFont.values(), config::font, "Custom uses the font named below");
		textRow(body, "Custom font", "customFont", config::customFont,
			"Name of a font installed on this PC, for example Arial; used when Font is Custom");
		intRow(body, "Name size", "nameTextSize", BarTextPainter.MIN_TEXT_SIZE, BarTextPainter.MAX_TEXT_SIZE,
			config::nameTextSize, "Size of the name, level and hit marker");
		intRow(body, "HP size", "hpTextSize", BarTextPainter.MIN_TEXT_SIZE, BarTextPainter.MAX_TEXT_SIZE,
			config::hpTextSize, "Size of the HP and queued damage text");
		colorRow(body, "Text colour", "textColor", config::textColor, false, null);
		checkRow(body, "Text shadow", "textShadow", config::textShadow,
			"A shadow behind text so it reads on any colour. Light themes look better without it.");
		return section("Text", body);
	}

	private JPanel queuedSection()
	{
		JPanel body = PanelComponents.column();
		colorRow(body, "Queued colour", "queuedDamageColor", config::queuedDamageColor, false,
			"Colour of your queued damage");
		colorRow(body, "Party colour", "partyColor", config::partyColor, true,
			"Tick to give every party member's queued damage one colour; unticked, each member gets their own");
		enumRow(body, "Text shows", "queuedText", QueuedTextMode.values(), config::queuedText,
			"Your queued damage, the party's, both added up or both apart. Place it with -Q under Text.");
		checkRow(body, "Coloured queued text", "queuedTextColored", config::queuedTextColored,
			"Queued damage text in the queued and party colours, instead of the text colour");
		return section("Queued damage", body);
	}

	/**
	 * A titled section that opens and closes when its title is clicked.
	 */
	private JPanel section(String title, JPanel body)
	{
		JPanel inner = new JPanel(new BorderLayout());
		inner.setBackground(PanelComponents.SECTION_BACKGROUND);
		inner.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
		inner.add(body, BorderLayout.CENTER);
		inner.setVisible(OPEN.contains(title));

		JButton toggle = new JButton();
		toggle.setHorizontalAlignment(JButton.LEFT);
		toggle.setFocusPainted(false);
		toggle.setContentAreaFilled(false);
		toggle.setBorder(BorderFactory.createEmptyBorder(4, 2, 3, 2));
		toggle.setFont(FontManager.getRunescapeBoldFont());
		toggle.setForeground(Color.WHITE);
		Runnable label = () -> toggle.setText((inner.isVisible() ? "▼ " : "▶ ") + title);
		label.run();
		toggle.addActionListener(e ->
		{
			inner.setVisible(!inner.isVisible());
			if (inner.isVisible())
			{
				OPEN.add(title);
			}
			else
			{
				OPEN.remove(title);
			}
			label.run();
			revalidate();
		});

		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setOpaque(false);
		wrapper.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
		wrapper.add(toggle, BorderLayout.NORTH);
		wrapper.add(inner, BorderLayout.CENTER);
		return wrapper;
	}

	// Rows. Each saves on change and registers how to show the saved value.

	private void bind(String key, Runnable refresh)
	{
		styleKeys.add(key);
		refreshers.put(key, refresh);
	}

	private <E extends Enum<E>> void enumRow(JPanel body, String label, String key, E[] values, Supplier<E> get,
		String tooltip)
	{
		JComboBox<E> combo = new JComboBox<>(values);
		combo.setFont(FontManager.getRunescapeSmallFont());
		combo.setSelectedItem(get.get());
		combo.addActionListener(e -> save(key, combo.getSelectedItem()));
		bind(key, () -> combo.setSelectedItem(get.get()));
		body.add(PanelComponents.row(label, combo, tooltip));
	}

	private void intRow(JPanel body, String label, String key, int min, int max, Supplier<Integer> get, String tooltip)
	{
		JSpinner spinner = new JSpinner(new SpinnerNumberModel(clamp(get.get(), min, max), min, max, 1));
		spinner.setPreferredSize(new Dimension(64, 20));
		spinner.addChangeListener(e -> save(key, ((Number) spinner.getValue()).intValue()));
		bind(key, () -> spinner.setValue(clamp(get.get(), min, max)));
		body.add(PanelComponents.row(label, spinner, tooltip));
	}

	private void checkRow(JPanel body, String label, String key, Supplier<Boolean> get, String tooltip)
	{
		JCheckBox box = checkBox(label, key, get, tooltip);
		styleKeys.add(key);
		body.add(box);
	}

	/**
	 * A checkbox with its label as its own text, using the full width.
	 */
	private JCheckBox checkBox(String label, String key, Supplier<Boolean> get, String tooltip)
	{
		JCheckBox box = new JCheckBox(label);
		box.setOpaque(false);
		box.setFont(FontManager.getRunescapeSmallFont());
		box.setForeground(Color.LIGHT_GRAY);
		box.setToolTipText(tooltip);
		box.setSelected(get.get());
		box.addActionListener(e -> save(key, box.isSelected()));
		refreshers.put(key, () -> box.setSelected(get.get()));
		return box;
	}

	private void textRow(JPanel body, String label, String key, Supplier<String> get, String tooltip)
	{
		JTextField field = new JTextField(get.get());
		field.getDocument().addDocumentListener(new DocumentListener()
		{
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
				changed();
			}

			private void changed()
			{
				save(key, field.getText().trim());
			}
		});
		bind(key, () ->
		{
			// Don't rewrite the text while it's being typed
			if (!Objects.equals(field.getText().trim(), get.get()))
			{
				field.setText(get.get());
			}
		});
		body.add(PanelComponents.row(label, field, tooltip));
	}

	/**
	 * A colour swatch that opens RuneLite's colour picker. With optional, a tick box turns the colour on and off
	 * (off saves nothing, so the plugin's fallback applies).
	 */
	private void colorRow(JPanel body, String label, String key, Supplier<Color> get, boolean optional, String tooltip)
	{
		ColorSwatch swatch = new ColorSwatch();
		JCheckBox enabled = new JCheckBox();
		enabled.setOpaque(false);
		Runnable show = () ->
		{
			Color color = get.get();
			enabled.setSelected(color != null);
			swatch.show(color != null ? color : PartyColors.PALETTE[0], color == null);
		};
		show.run();

		Runnable pick = () ->
		{
			RuneliteColorPicker picker = colorPickerManager.create(SwingUtilities.windowForComponent(this),
				swatch.getColor(), label, false);
			picker.setLocationRelativeTo(swatch);
			picker.setOnColorChange(color ->
			{
				swatch.show(color, false);
				enabled.setSelected(true);
				save(key, color);
			});
			picker.setVisible(true);
		};
		swatch.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				pick.run();
			}
		});

		JComponent control = swatch;
		if (optional)
		{
			enabled.addActionListener(e ->
			{
				if (enabled.isSelected())
				{
					save(key, swatch.getColor());
				}
				else
				{
					save(key, null);
				}
			});
			JPanel both = new JPanel(new BorderLayout(2, 0));
			both.setOpaque(false);
			both.add(enabled, BorderLayout.WEST);
			both.add(swatch, BorderLayout.CENTER);
			control = both;
		}
		bind(key, show);
		body.add(PanelComponents.row(label, control, tooltip));
	}

	// Text positions live in five settings

	private TextPosition position(BarText.Field field)
	{
		switch (field)
		{
			case MARKER:
				return config.markerPosition();
			case NAME:
				return config.namePosition();
			case LEVEL:
				return config.levelPosition();
			case QUEUED:
				return config.queuedPosition();
			default:
				return config.hpPosition();
		}
	}

	static String positionKey(BarText.Field field)
	{
		switch (field)
		{
			case MARKER:
				return "markerPosition";
			case NAME:
				return "namePosition";
			case LEVEL:
				return "levelPosition";
			case QUEUED:
				return "queuedPosition";
			default:
				return "hpPosition";
		}
	}

	private static int clamp(int value, int min, int max)
	{
		return Math.max(min, Math.min(max, value));
	}

	/**
	 * Shows a colour, painted by hand so see-through colours show over checks. An unset optional colour has a
	 * diagonal line.
	 */
	private static final class ColorSwatch extends JComponent
	{
		private Color color = Color.GRAY;
		private boolean unset;

		ColorSwatch()
		{
			setPreferredSize(new Dimension(48, 18));
			setToolTipText("Click to pick a colour");
		}

		void show(Color color, boolean unset)
		{
			this.color = color;
			this.unset = unset;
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
			if (unset)
			{
				g.setColor(ColorScheme.DARKER_GRAY_COLOR);
				g.drawLine(0, h - 1, w - 1, 0);
			}
			g.setColor(Color.BLACK);
			g.drawRect(0, 0, w - 1, h - 1);
		}
	}

	/**
	 * A mini bar drawn in a theme's colours.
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
}
