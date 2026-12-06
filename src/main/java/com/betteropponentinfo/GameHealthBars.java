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
 * Client thread only.
 */
@Singleton
class GameHealthBars
{
	private static final int[] SPRITES = {
		SpriteID.StandardHealth30.FRONT, SpriteID.StandardHealth30.BACK,
		SpriteID.StandardHealth40.FRONT, SpriteID.StandardHealth40.BACK,
		SpriteID.StandardHealth50.FRONT, SpriteID.StandardHealth50.BACK,
		SpriteID.StandardHealth60.FRONT, SpriteID.StandardHealth60.BACK,
		SpriteID.StandardHealth70.FRONT, SpriteID.StandardHealth70.BACK,
		SpriteID.StandardHealth80.FRONT, SpriteID.StandardHealth80.BACK,
		SpriteID.StandardHealth90.FRONT, SpriteID.StandardHealth90.BACK,
		SpriteID.StandardHealth100.FRONT, SpriteID.StandardHealth100.BACK,
		SpriteID.StandardHealth120.FRONT, SpriteID.StandardHealth120.BACK,
		SpriteID.StandardHealth140.FRONT, SpriteID.StandardHealth140.BACK,
		SpriteID.StandardHealth160.FRONT, SpriteID.StandardHealth160.BACK,
	};

	private final Client client;
	// The invisible images this class put in, by sprite ID
	private final Map<Integer, SpritePixels> applied = new HashMap<>();
	// The game's own images for the player-sized bar, saved before hiding, so the bar can still be drawn on players
	private BufferedImage playerFront;
	private BufferedImage playerBack;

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
	 * @return the game's image for the filled part of a player's health bar, or null if it was never loaded
	 */
	BufferedImage getPlayerFront()
	{
		return playerFront;
	}

	/**
	 * @return the game's image for the empty part of a player's health bar, or null if it was never loaded
	 */
	BufferedImage getPlayerBack()
	{
		return playerBack;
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
			for (int id : SPRITES)
			{
				int width = 1;
				int height = 1;
				SpritePixels[] original = client.getSprites(index, id, 0);
				if (original != null && original.length > 0 && original[0] != null)
				{
					width = Math.max(1, original[0].getWidth());
					height = Math.max(1, original[0].getHeight());
					if (id == SpriteID.StandardHealth30.FRONT)
					{
						playerFront = original[0].toBufferedImage();
					}
					else if (id == SpriteID.StandardHealth30.BACK)
					{
						playerBack = original[0].toBufferedImage();
					}
				}
				// Pixel value 0 is transparent
				SpritePixels blank = client.createSpritePixels(new int[width * height], width, height);
				overrides.put(id, blank);
				applied.put(id, blank);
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
}
