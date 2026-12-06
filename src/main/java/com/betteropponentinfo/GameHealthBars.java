package com.betteropponentinfo;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.IndexDataBase;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;

/**
 * Hides the game's overhead health bars by swapping their images for invisible ones of the same size, the same way
 * RuneLite's Interface Styles plugin restyles them. This hides every overhead health bar: NPCs, players and the
 * player's own. Only the images this class put in are taken out again, so other plugins' overrides are left alone.
 * The game's own images are saved first, so copies of its bars can still be drawn where they are wanted.
 * Client thread only.
 */
@Singleton
class GameHealthBars
{
	// The game's bar widths in pixels, and the front (filled) and back (empty) image of each
	private static final int[] WIDTHS = {30, 40, 50, 60, 70, 80, 90, 100, 120, 140, 160};
	private static final int[] FRONTS = {
		SpriteID.StandardHealth30.FRONT, SpriteID.StandardHealth40.FRONT, SpriteID.StandardHealth50.FRONT,
		SpriteID.StandardHealth60.FRONT, SpriteID.StandardHealth70.FRONT, SpriteID.StandardHealth80.FRONT,
		SpriteID.StandardHealth90.FRONT, SpriteID.StandardHealth100.FRONT, SpriteID.StandardHealth120.FRONT,
		SpriteID.StandardHealth140.FRONT, SpriteID.StandardHealth160.FRONT,
	};
	private static final int[] BACKS = {
		SpriteID.StandardHealth30.BACK, SpriteID.StandardHealth40.BACK, SpriteID.StandardHealth50.BACK,
		SpriteID.StandardHealth60.BACK, SpriteID.StandardHealth70.BACK, SpriteID.StandardHealth80.BACK,
		SpriteID.StandardHealth90.BACK, SpriteID.StandardHealth100.BACK, SpriteID.StandardHealth120.BACK,
		SpriteID.StandardHealth140.BACK, SpriteID.StandardHealth160.BACK,
	};

	/**
	 * The game's own images for one bar width.
	 */
	static final class BarImages
	{
		final BufferedImage front;
		final BufferedImage back;

		BarImages(BufferedImage front, BufferedImage back)
		{
			this.front = front;
			this.back = back;
		}
	}

	private final Client client;
	// The invisible images this class put in, by sprite ID
	private final Map<Integer, SpritePixels> applied = new HashMap<>();
	// The game's own images, by bar width, saved before hiding
	private final Map<Integer, BarImages> originals = new HashMap<>();

	@Inject
	GameHealthBars(Client client)
	{
		this.client = client;
	}

	/**
	 * @return true while this class is hiding the game's health bars
	 */
	boolean isHidden()
	{
		return !applied.isEmpty();
	}

	/**
	 * @param healthScale the actor's health scale. Players use the 30 pixel bar. For NPCs the game doesn't say which
	 * bar it uses, but its standard bars are as wide as their scale, so the bar nearest the scale is picked.
	 * @return the game's images for that bar, or null if they were never loaded
	 */
	BarImages imagesFor(int healthScale)
	{
		return originals.get(widthFor(healthScale));
	}

	/**
	 * @return the width of the game's standard bar nearest this health scale
	 */
	static int widthFor(int healthScale)
	{
		int best = WIDTHS[0];
		for (int width : WIDTHS)
		{
			if (Math.abs(width - healthScale) < Math.abs(best - healthScale))
			{
				best = width;
			}
		}
		return best;
	}

	/**
	 * Hide or show the game's health bars. Does nothing if already in that state.
	 */
	void setHidden(boolean hide)
	{
		if (hide == !applied.isEmpty())
		{
			return;
		}
		Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
		if (hide)
		{
			IndexDataBase index = client.getIndexSprites();
			if (index == null)
			{
				// The game cache isn't loaded yet; try again on the next change or login
				return;
			}
			for (int i = 0; i < WIDTHS.length; i++)
			{
				BufferedImage front = hideSprite(index, overrides, FRONTS[i]);
				BufferedImage back = hideSprite(index, overrides, BACKS[i]);
				if (front != null && back != null)
				{
					originals.put(WIDTHS[i], new BarImages(front, back));
				}
			}
		}
		else
		{
			for (Map.Entry<Integer, SpritePixels> entry : applied.entrySet())
			{
				overrides.remove(entry.getKey(), entry.getValue());
			}
			applied.clear();
		}
		client.resetHealthBarCaches();
	}

	/**
	 * Swap one image for an invisible one of the same size.
	 *
	 * @return the game's own image, or null if it couldn't be read
	 */
	private BufferedImage hideSprite(IndexDataBase index, Map<Integer, SpritePixels> overrides, int id)
	{
		int width = 1;
		int height = 1;
		BufferedImage image = null;
		SpritePixels[] original = client.getSprites(index, id, 0);
		if (original != null && original.length > 0 && original[0] != null)
		{
			width = Math.max(1, original[0].getWidth());
			height = Math.max(1, original[0].getHeight());
			image = original[0].toBufferedImage();
		}
		// Pixel value 0 is transparent
		SpritePixels blank = client.createSpritePixels(new int[width * height], width, height);
		overrides.put(id, blank);
		applied.put(id, blank);
		return image;
	}
}
