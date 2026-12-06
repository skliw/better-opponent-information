package com.betteropponentinfo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * Small Swing helpers shared by the sidebar panel.
 */
final class PanelComponents
{
	static final Color CARD_BACKGROUND = ColorScheme.DARKER_GRAY_COLOR;
	static final Color SECTION_BACKGROUND = ColorScheme.DARK_GRAY_COLOR;

	private PanelComponents()
	{
	}

	/**
	 * Width a row can use in the narrowest card, for deciding whether a label and its control fit on one line.
	 */
	static final int ROW_WIDTH = 175;

	/**
	 * A label on the left and a control on the right, or the label above a full-width control when they wouldn't
	 * fit side by side (a long label, or a dropdown whose choices are wider than the control).
	 */
	static JPanel row(String label, JComponent control, String tooltip)
	{
		JLabel text = new JLabel(label);
		text.setFont(FontManager.getRunescapeSmallFont());
		text.setForeground(Color.LIGHT_GRAY);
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
			Object item = combo.getItemAt(i);
			widest = Math.max(widest, metrics.stringWidth(String.valueOf(item)));
		}
		// Room for the arrow button and padding
		return widest + 30;
	}

	/**
	 * A checkbox with its label as its own text, using the full width.
	 */
	static JPanel checkRow(String label, boolean value, Consumer<Boolean> onChange, String tooltip)
	{
		JCheckBox box = new JCheckBox(label);
		box.setOpaque(false);
		box.setSelected(value);
		box.setFont(FontManager.getRunescapeSmallFont());
		box.setForeground(Color.LIGHT_GRAY);
		box.setToolTipText(tooltip);
		box.addActionListener(e -> onChange.accept(box.isSelected()));
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.add(box, BorderLayout.CENTER);
		return row;
	}

	static JLabel heading(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(Color.WHITE);
		label.setBorder(BorderFactory.createEmptyBorder(4, 0, 2, 0));
		return label;
	}

	static JButton smallButton(String text, String tooltip, Runnable action)
	{
		JButton button = new JButton(text);
		button.setToolTipText(tooltip);
		button.setMargin(new Insets(0, 3, 0, 3));
		button.setFocusPainted(false);
		button.addActionListener(e -> action.run());
		return button;
	}

	static JSpinner intSpinner(int value, int min, int max, int step, IntConsumer onChange)
	{
		JSpinner spinner = new JSpinner(new SpinnerNumberModel(clamp(value, min, max), min, max, step));
		spinner.setPreferredSize(new Dimension(64, 20));
		spinner.addChangeListener(e -> onChange.accept(((Number) spinner.getValue()).intValue()));
		return spinner;
	}

	/**
	 * A text field that reports every edit.
	 */
	static JTextField textField(String value, Consumer<String> onChange)
	{
		JTextField field = new JTextField(value);
		field.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				onChange.accept(field.getText());
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				onChange.accept(field.getText());
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				onChange.accept(field.getText());
			}
		});
		return field;
	}

	/**
	 * Lines up everything in a column on one left edge. In a vertical BoxLayout, children with different
	 * alignments (Swing gives labels left and panels centre) are offset from each other, so text, lists and rows
	 * would not line up. Goes through nested columns too.
	 */
	static void alignLeft(java.awt.Container container)
	{
		boolean column = container.getLayout() instanceof javax.swing.BoxLayout
			&& ((javax.swing.BoxLayout) container.getLayout()).getAxis() == javax.swing.BoxLayout.Y_AXIS;
		for (java.awt.Component child : container.getComponents())
		{
			if (column && child instanceof javax.swing.JComponent)
			{
				((javax.swing.JComponent) child).setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
			}
			if (child instanceof java.awt.Container)
			{
				alignLeft((java.awt.Container) child);
			}
		}
	}

	static JPanel section()
	{
		JPanel panel = new JPanel();
		panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
		panel.setBackground(SECTION_BACKGROUND);
		panel.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
		return panel;
	}

	private static int clamp(int value, int min, int max)
	{
		return Math.max(min, Math.min(max, value));
	}
}
