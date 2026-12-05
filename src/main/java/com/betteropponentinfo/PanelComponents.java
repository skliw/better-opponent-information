package com.betteropponentinfo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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
	 * A label on the left and a control on the right.
	 */
	static JPanel row(String label, JComponent control, String tooltip)
	{
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
		JLabel text = new JLabel(label);
		text.setFont(FontManager.getRunescapeSmallFont());
		text.setForeground(Color.LIGHT_GRAY);
		if (tooltip != null)
		{
			text.setToolTipText(tooltip);
			control.setToolTipText(tooltip);
		}
		row.add(text, BorderLayout.CENTER);
		row.add(control, BorderLayout.EAST);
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
