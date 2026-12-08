package com.opponenthealthbars;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * Places the name, HP, queued damage, level and hit marker around a bar: pick a field, then click one of nine spots
 * above, inside or below a drawn bar. Replaces five dropdowns of ten options.
 */
class TextPositionPicker extends JPanel
{
	private static final TextPosition[][] GRID = {
		{TextPosition.ABOVE_LEFT, TextPosition.ABOVE_CENTER, TextPosition.ABOVE_RIGHT},
		{TextPosition.INSIDE_LEFT, TextPosition.INSIDE_CENTER, TextPosition.INSIDE_RIGHT},
		{TextPosition.BELOW_LEFT, TextPosition.BELOW_CENTER, TextPosition.BELOW_RIGHT},
	};
	private static final Color SELECTED = new Color(255, 200, 0);
	// Chip order: most used first
	private static final BarText.Field[] FIELDS = {BarText.Field.NAME, BarText.Field.HP, BarText.Field.QUEUED,
		BarText.Field.LEVEL, BarText.Field.MARKER};

	private final Function<BarText.Field, TextPosition> get;
	private final BiConsumer<BarText.Field, TextPosition> set;
	private final Map<BarText.Field, JToggleButton> chips = new EnumMap<>(BarText.Field.class);
	private final JLabel status = new JLabel();
	private final Grid grid = new Grid();
	private BarText.Field selected = BarText.Field.NAME;

	/**
	 * @param get a field's saved position
	 * @param set saves a field's position
	 */
	TextPositionPicker(Function<BarText.Field, TextPosition> get, BiConsumer<BarText.Field, TextPosition> set)
	{
		this.get = get;
		this.set = set;

		setLayout(new BorderLayout(0, 3));
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));

		JPanel chipRow = new JPanel(new GridLayout(1, FIELDS.length, 2, 0));
		chipRow.setOpaque(false);
		ButtonGroup group = new ButtonGroup();
		for (BarText.Field field : FIELDS)
		{
			JToggleButton chip = new JToggleButton(chipLabel(field));
			chip.setFocusPainted(false);
			chip.setMargin(new Insets(0, 2, 0, 2));
			chip.setFont(FontManager.getRunescapeSmallFont());
			chip.setToolTipText(fieldName(field) + ": choose this, then click a spot on the bar");
			chip.addActionListener(e ->
			{
				selected = field;
				refresh();
			});
			group.add(chip);
			chips.put(field, chip);
			chipRow.add(chip);
		}
		chips.get(selected).setSelected(true);
		add(chipRow, BorderLayout.NORTH);

		add(grid, BorderLayout.CENTER);

		JPanel bottom = new JPanel(new BorderLayout(4, 0));
		bottom.setOpaque(false);
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(Color.LIGHT_GRAY);
		bottom.add(status, BorderLayout.CENTER);
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		buttons.setOpaque(false);
		buttons.add(PanelComponents.smallButton("Hide", "Don't show this text", () -> choose(TextPosition.HIDDEN)));
		bottom.add(buttons, BorderLayout.EAST);
		add(bottom, BorderLayout.SOUTH);

		refresh();
	}

	private void choose(TextPosition position)
	{
		set.accept(selected, position);
		refresh();
	}

	/** Re-read every field, after a change from outside. */
	void refresh()
	{
		status.setText(fieldName(selected) + ": " + get.apply(selected));
		grid.repaint();
	}

	static String chipLabel(BarText.Field field)
	{
		switch (field)
		{
			case QUEUED:
				return "-Q";
			case MARKER:
				return "*";
			case LEVEL:
				return "Lvl";
			case HP:
				return "HP";
			default:
				return "Name";
		}
	}

	static String fieldName(BarText.Field field)
	{
		switch (field)
		{
			case QUEUED:
				return "Queued";
			case MARKER:
				return "Marker";
			case LEVEL:
				return "Level";
			case HP:
				return "HP";
			default:
				return "Name";
		}
	}

	/**
	 * The drawn bar with its nine spots.
	 */
	private class Grid extends JComponent
	{
		private static final int ROW = 16;

		Grid()
		{
			setPreferredSize(new Dimension(150, ROW * 3 + 4));
			setToolTipText("Click a spot to put the chosen text there");
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					int row = Math.min(2, Math.max(0, (e.getY() - 2) / ROW));
					int col = Math.min(2, Math.max(0, e.getX() * 3 / Math.max(1, getWidth())));
					choose(GRID[row][col]);
				}
			});
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			try
			{
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int w = getWidth();
				g2.setColor(ColorScheme.DARK_GRAY_COLOR);
				g2.fillRect(0, 0, w, getHeight());

				// The bar in the middle row
				int barTop = 2 + ROW;
				g2.setColor(new Color(102, 15, 16));
				g2.fillRect(0, barTop, w, ROW);
				g2.setColor(new Color(0, 146, 54));
				g2.fillRect(0, barTop, w * 2 / 3, ROW);
				g2.setColor(Color.BLACK);
				g2.drawRect(0, barTop, w - 1, ROW - 1);

				// Spot outlines
				g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{2, 2}, 0));
				g2.setColor(new Color(255, 255, 255, 50));
				for (int r = 0; r < 3; r++)
				{
					for (int c = 0; c < 3; c++)
					{
						g2.drawRect(c * w / 3 + 1, 2 + r * ROW + 1, w / 3 - 3, ROW - 3);
					}
				}

				g2.setFont(FontManager.getRunescapeSmallFont());
				FontMetrics fm = g2.getFontMetrics();
				for (int r = 0; r < 3; r++)
				{
					for (int c = 0; c < 3; c++)
					{
						paintSpot(g2, fm, GRID[r][c], c * w / 3, 2 + r * ROW, w / 3);
					}
				}
			}
			finally
			{
				g2.dispose();
			}
		}

		private void paintSpot(Graphics2D g2, FontMetrics fm, TextPosition position, int x, int y, int width)
		{
			// Every field in this spot, the chosen one highlighted
			StringBuilder text = new StringBuilder();
			boolean hasSelected = false;
			for (BarText.Field field : FIELDS)
			{
				if (get.apply(field) == position)
				{
					if (text.length() > 0)
					{
						text.append(' ');
					}
					text.append(chipLabel(field));
					hasSelected |= field == selected;
				}
			}
			if (text.length() == 0)
			{
				return;
			}
			String s = text.toString();
			int tx;
			switch (position.getColumn())
			{
				case LEFT:
					tx = x + 3;
					break;
				case RIGHT:
					tx = x + width - fm.stringWidth(s) - 3;
					break;
				default:
					tx = x + (width - fm.stringWidth(s)) / 2;
					break;
			}
			int ty = y + (ROW + fm.getAscent()) / 2 - 1;
			g2.setColor(Color.BLACK);
			g2.drawString(s, tx + 1, ty + 1);
			g2.setColor(hasSelected ? SELECTED : Color.WHITE);
			g2.drawString(s, tx, ty);
		}
	}
}
