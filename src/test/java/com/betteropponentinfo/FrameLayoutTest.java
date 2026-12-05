package com.betteropponentinfo;

import static org.junit.Assert.assertEquals;
import java.awt.Dimension;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class FrameLayoutTest
{
	private static final FrameLayout.SlotSpec PLAIN = FrameLayout.SlotSpec.FULL_WIDTH;

	@Test
	public void singleBarFrameIsTheBar()
	{
		assertEquals(new Dimension(200, 20), FrameLayout.frameSize(200, 20, 2, Collections.singletonList(PLAIN)));
	}

	@Test
	public void multiFrameIncludesSpacing()
	{
		assertEquals(new Dimension(200, 4 * 20 + 3 * 2), FrameLayout.frameSize(200, 20, 2, Collections.nCopies(4, PLAIN)));
	}

	@Test
	public void unitRoundTripsFrameSize()
	{
		for (int slots = 1; slots <= 10; slots++)
		{
			List<FrameLayout.SlotSpec> specs = Collections.nCopies(slots, PLAIN);
			for (int unit = FrameLayout.MIN_BAR_HEIGHT; unit <= 60; unit++)
			{
				Dimension frame = FrameLayout.frameSize(200, unit, 3, specs);
				assertEquals(unit, FrameLayout.unitHeight(frame.height, 3, specs));
			}
		}
	}

	@Test
	public void weightsKeepRatiosWhenResizing()
	{
		// Boss at 2x and a minion at 1x: shrinking the frame keeps the boss twice as tall
		List<FrameLayout.SlotSpec> specs = Arrays.asList(
			new FrameLayout.SlotSpec(100, 2, 0, 0),
			new FrameLayout.SlotSpec(70, 1, 0, 0));
		assertEquals(20 * 2 + 20 + 2, FrameLayout.frameSize(200, 20, 2, specs).height);

		int unit = FrameLayout.unitHeight(32, 2, specs);
		assertEquals(10, unit);
		assertEquals(20, FrameLayout.barHeight(unit, 2));
		assertEquals(10, FrameLayout.barHeight(unit, 1));
	}

	@Test
	public void textRowsAreFixedHeight()
	{
		List<FrameLayout.SlotSpec> specs = Collections.singletonList(new FrameLayout.SlotSpec(100, 1, 12, 18));
		assertEquals(12 + 20 + 18, FrameLayout.frameSize(200, 20, 2, specs).height);
		// Dragging taller only grows the bar, not the text rows
		assertEquals(30, FrameLayout.unitHeight(12 + 30 + 18, 2, specs));
	}

	@Test
	public void barsStopAtMinimumHeight()
	{
		assertEquals(FrameLayout.MIN_BAR_HEIGHT, FrameLayout.unitHeight(5, 2, Collections.nCopies(4, PLAIN)));
		assertEquals(FrameLayout.MIN_BAR_HEIGHT, FrameLayout.barHeight(4, 0.25));
	}

	@Test
	public void alignment()
	{
		assertEquals(0, FrameLayout.barX(200, 140, BarAlignment.LEFT));
		assertEquals(30, FrameLayout.barX(200, 140, BarAlignment.CENTER));
		assertEquals(60, FrameLayout.barX(200, 140, BarAlignment.RIGHT));
		assertEquals(140, FrameLayout.barWidth(200, 70));
	}
}
