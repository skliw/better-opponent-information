package com.opponenthealthbars;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Map;
import org.junit.Test;

public class BreakpointsTest
{
	@Test
	public void parsesAndSorts()
	{
		Map<String, float[]> result = Breakpoints.parse("Alchemical Hydra: 75, 50, 25\nYama: 66%, 33");
		assertArrayEquals(new float[]{0.25f, 0.5f, 0.75f}, result.get("alchemical hydra"), 1e-6f);
		assertArrayEquals(new float[]{0.33f, 0.66f}, result.get("yama"), 1e-6f);
	}

	@Test
	public void skipsBadInput()
	{
		Map<String, float[]> result = Breakpoints.parse("no colon\n: 50\nZulrah: abc, 0, 100, 150\nVorkath: x, 50");
		assertFalse(result.containsKey("zulrah"));
		assertTrue(result.containsKey("vorkath"));
		assertArrayEquals(new float[]{0.5f}, result.get("vorkath"), 1e-6f);
	}

	@Test
	public void bareList()
	{
		assertArrayEquals(new float[]{0.25f, 0.75f}, Breakpoints.parseValues("75, x, 25%, 120"), 1e-6f);
		assertArrayEquals(Breakpoints.NONE, Breakpoints.parseValues("  "), 0f);
	}

	@Test
	public void npcIdPicksOutOnePhase()
	{
		Map<String, float[]> parsed = Breakpoints.parse("Ocellus: 50\n12345: 75, 25");
		assertArrayEquals(new float[]{0.25f, 0.75f}, Breakpoints.find(parsed, 12345, "Ocellus"), 1e-6f);
		assertArrayEquals(new float[]{0.5f}, Breakpoints.find(parsed, 999, "Ocellus"), 1e-6f);
		assertArrayEquals(Breakpoints.NONE, Breakpoints.find(parsed, 999, "Vorkath"), 0f);
		assertArrayEquals(Breakpoints.NONE, Breakpoints.find(parsed, -1, null), 0f);
	}
}
