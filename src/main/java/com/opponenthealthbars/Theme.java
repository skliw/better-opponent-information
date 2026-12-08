package com.opponenthealthbars;

import java.awt.Color;
import lombok.Getter;
import net.runelite.client.config.ConfigManager;

/**
 * One-click presets that set the bars' shape, colour mode, colours, border and text shadow. Applying a theme changes
 * those settings once; they can be tweaked afterwards.
 * <p>
 * Classic is the plugin's default look; the others are designed for this plugin.
 */
@Getter
enum Theme
{
	CLASSIC("Classic", BarShape.OLD_SCHOOL, ColorMode.SOLID,
		new Color(0, 146, 54, 230), new Color(220, 30, 30), new Color(102, 15, 16, 230), new Color(0, 0, 0, 230), 1,
		new Color(255, 176, 0), new Color(230, 190, 30, 230), Color.WHITE, true),
	/** Muted colours on near-black, for players who find the game's colours loud. */
	DARK("Dark", BarShape.MODERN, ColorMode.SOLID,
		new Color(88, 150, 110), new Color(170, 70, 70), new Color(24, 24, 28, 235), new Color(58, 58, 64), 1,
		new Color(200, 170, 90), new Color(110, 140, 180), new Color(220, 220, 220), true),
	/** Pale track with dark text; reads well over dark areas such as caves. */
	LIGHT("Light", BarShape.MODERN, ColorMode.SOLID,
		new Color(60, 170, 90), new Color(220, 80, 60), new Color(226, 226, 232, 235), new Color(150, 150, 160), 1,
		new Color(255, 160, 0), new Color(90, 140, 220), new Color(30, 30, 36), false),
	/** Deep reds: the bar darkens as the opponent bleeds out. */
	BLOOD("Blood", BarShape.OLD_SCHOOL, ColorMode.GRADIENT,
		new Color(200, 24, 36), new Color(90, 0, 12), new Color(28, 4, 8, 235), new Color(70, 0, 6), 1,
		new Color(255, 205, 130), new Color(225, 225, 225), new Color(255, 228, 228), true),
	/** 8-bit: thin bar, bright colours, thick white border. */
	RETRO("Retro", BarShape.SLIM, ColorMode.SOLID,
		new Color(56, 208, 48), new Color(232, 40, 24), new Color(16, 16, 32, 235), new Color(248, 248, 248), 2,
		new Color(252, 216, 0), new Color(60, 188, 252), Color.WHITE, true),
	ORNATE("Ornate", BarShape.MODERN, ColorMode.GRADIENT,
		new Color(60, 180, 90), new Color(200, 40, 40), new Color(28, 28, 43, 230), new Color(212, 175, 55), 2,
		new Color(255, 215, 0), new Color(120, 160, 255), new Color(255, 245, 210), true),
	/** Violet plasma fading to pink, in segments. */
	NEON("Sci-fi", BarShape.SEGMENTED, ColorMode.GRADIENT,
		new Color(124, 92, 255), new Color(255, 64, 150), new Color(14, 10, 30, 230), new Color(170, 140, 255), 1,
		Color.WHITE, new Color(0, 230, 200), new Color(232, 224, 255), true);

	private final String label;
	private final BarShape shape;
	private final ColorMode colorMode;
	private final Color health;
	private final Color lowHealth;
	private final Color missing;
	private final Color border;
	private final int borderWidth;
	private final Color queued;
	private final Color extra;
	private final Color text;
	private final boolean textShadow;

	Theme(String label, BarShape shape, ColorMode colorMode, Color health, Color lowHealth, Color missing, Color border,
		int borderWidth, Color queued, Color extra, Color text, boolean textShadow)
	{
		this.label = label;
		this.shape = shape;
		this.colorMode = colorMode;
		this.health = health;
		this.lowHealth = lowHealth;
		this.missing = missing;
		this.border = border;
		this.borderWidth = borderWidth;
		this.queued = queued;
		this.extra = extra;
		this.text = text;
		this.textShadow = textShadow;
	}

	@Override
	public String toString()
	{
		return label;
	}

	/**
	 * Saves this theme's values into the settings.
	 */
	void apply(ConfigManager configManager)
	{
		String group = OpponentHealthBarsConfig.GROUP;
		configManager.setConfiguration(group, "shape", shape);
		configManager.setConfiguration(group, "colorMode", colorMode);
		configManager.setConfiguration(group, "healthColor", health);
		configManager.setConfiguration(group, "lowHealthColor", lowHealth);
		configManager.setConfiguration(group, "backgroundColor", missing);
		configManager.setConfiguration(group, "borderColor", border);
		configManager.setConfiguration(group, "borderWidth", borderWidth);
		configManager.setConfiguration(group, "queuedDamageColor", queued);
		configManager.setConfiguration(group, "extraBarColor", extra);
		configManager.setConfiguration(group, "textColor", text);
		configManager.setConfiguration(group, "textShadow", textShadow);
	}
}
