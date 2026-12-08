package com.opponenthealthbars;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class PreviewBarsTest
{
	private static final OpponentHealthBarsConfig DEFAULTS = new OpponentHealthBarsConfig()
	{
	};

	private static final OpponentHealthBarsConfig GAME_LOOK_OFF = new OpponentHealthBarsConfig()
	{
		@Override
		public boolean gameColors()
		{
			return false;
		}

		@Override
		public boolean gameMarkers()
		{
			return false;
		}
	};

	@Test
	public void previewFollowsTheGameLookSettings()
	{
		assertEquals(SpecialBars.SHIELD, PreviewBars.sample(PreviewBars.SHIELD_SAMPLE, DEFAULTS).getSpecialHealthColor());
		assertArrayEquals(PreviewBars.PREVIEW_MARKERS, PreviewBars.sample(0, DEFAULTS).getGameMarkers(), 0);

		assertNull(PreviewBars.sample(PreviewBars.SHIELD_SAMPLE, GAME_LOOK_OFF).getSpecialHealthColor());
		assertEquals(0, PreviewBars.sample(0, GAME_LOOK_OFF).getGameMarkers().length);
	}

	@Test
	public void bossSampleShowsTheSecondBar()
	{
		BarData boss = PreviewBars.sample(0, DEFAULTS);
		assertEquals(PreviewBars.PREVIEW_BOSS, boss.getName());
		assertEquals(5, boss.getExtraMax());
	}
}
