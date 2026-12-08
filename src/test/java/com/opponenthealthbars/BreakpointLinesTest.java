package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import java.awt.Rectangle;
import java.util.List;
import org.junit.Test;

public class BreakpointLinesTest
{
	@Test
	public void linesAreCentredOnTheirBreakpoints()
	{
		List<Rectangle> lines = ShapedBarRenderer.breakpointLines(new Rectangle(10, 5, 100, 20), new float[]{0.25f, 0.5f}, 4);
		assertEquals(new Rectangle(33, 5, 4, 20), lines.get(0));
		assertEquals(new Rectangle(58, 5, 4, 20), lines.get(1));
	}
}
