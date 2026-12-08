package com.opponenthealthbars;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * Small Swing helpers for the style panel.
 */
final class PanelComponents
{
	static final Color SECTION_BACKGROUND = ColorScheme.DARKER_GRAY_COLOR;

	/**
	 * Width a row can use inside a section, for deciding whether a label and its control fit on one line.
	 */
	static final int ROW_WIDTH = 185;

	private PanelComponents()
	{
	}

	/**
	 * A label on the left and a control on the right, or the label above a full-width control when they wouldn't
	 * fit side by side (a long label, or a dropdown whose choices are wider than the control).
	 */
	static JPanel row(String label, JComponent control, String tooltip)
	{
		JLabel text = label(label, Color.LIGHT_GRAY);
		if (tooltip != null)
		{
			text.setToolTipText(tooltip);
			control.setToolTipText(tooltip);
		}

		FontMetrics metrics = text.getFontMetrics(text.getFont());
		int controlWidth = control.getPreferredSize().width;
		boolean stack = metrics.stringWidth(label) + 4 + controlWidth > ROW_WIDTH;
		if (control instanceof JComboBox && widestChoice((JComboBox<?>) control) > controlWidth)
		{
			stack = true;
		}

		if (stack)
		{
			// Let the control take the full width
			control.setPreferredSize(new Dimension(10, control.getPreferredSize().height));
			JPanel row = new JPanel(new BorderLayout(0, 1));
			row.setOpaque(false);
			row.setBorder(BorderFactory.createEmptyBorder(1, 0, 3, 0));
			row.add(text, BorderLayout.NORTH);
			row.add(control, BorderLayout.CENTER);
			return row;
		}

		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
		row.add(text, BorderLayout.CENTER);
		row.add(control, BorderLayout.EAST);
		return row;
	}

	/**
	 * @return roughly how wide a dropdown needs to be to show its longest choice
	 */
	private static int widestChoice(JComboBox<?> combo)
	{
		FontMetrics metrics = combo.getFontMetrics(combo.getFont());
		int widest = 0;
		for (int i = 0; i < combo.getItemCount(); i++)
		{
			widest = Math.max(widest, metrics.stringWidth(String.valueOf(combo.getItemAt(i))));
		}
		// Room for the arrow button and padding
		return widest + 30;
	}

	static JLabel label(String text, Color color)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(color);
		return label;
	}

	/**
	 * Text that wraps to the panel's width.
	 */
	static JLabel note(String text, Color color)
	{
		return label("<html><div style='width:" + (ROW_WIDTH - 10) + "px'>" + text + "</div></html>", color);
	}

	static JButton smallButton(String text, String tooltip, Runnable action)
	{
		JButton button = new JButton(text);
		button.setToolTipText(tooltip);
		button.setMargin(new Insets(0, 3, 0, 3));
		button.setFocusPainted(false);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.addActionListener(e -> action.run());
		return button;
	}

	static JPanel column()
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		return panel;
	}

	/**
	 * Lines up everything in a column on one left edge. In a vertical BoxLayout, children with different
	 * alignments (Swing gives labels left and panels centre) are offset from each other. Goes through nested columns
	 * too.
	 */
	static void alignLeft(Container container)
	{
		boolean column = container.getLayout() instanceof BoxLayout
			&& ((BoxLayout) container.getLayout()).getAxis() == BoxLayout.Y_AXIS;
		for (Component child : container.getComponents())
		{
			if (column && child instanceof JComponent)
			{
				((JComponent) child).setAlignmentX(Component.LEFT_ALIGNMENT);
			}
			if (child instanceof Container)
			{
				alignLeft((Container) child);
			}
		}
	}
}
