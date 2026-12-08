package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class NpcFilterTest
{
	@Test
	public void emptyMatchesNothingButAllowsAll()
	{
		NpcFilter empty = NpcFilter.parse("  \n ");
		assertTrue(empty.isEmpty());
		assertFalse(empty.matches("Goblin", 3029));
		assertTrue(NpcFilter.allows(empty, empty, "Goblin", 3029));
	}

	@Test
	public void namesIgnoreCaseAndMustMatchWhole()
	{
		NpcFilter filter = NpcFilter.parse("Hill Giant");
		assertTrue(filter.matches("hill giant", 0));
		assertTrue(filter.matches("HILL GIANT", 0));
		assertFalse(filter.matches("Hill Giant Club", 0));
	}

	@Test
	public void idsWildcardsAndCommas()
	{
		NpcFilter filter = NpcFilter.parse("8615, Vasa*\n*Guardian\nTz*Ket");
		assertTrue(filter.matches("Anything", 8615));
		assertFalse(filter.matches("Anything", 0));
		assertTrue(filter.matches("Vasa Nistirio", 1));
		assertTrue(filter.matches("Vasa", 1));
		assertTrue(filter.matches("Great Olm Guardian", 1));
		assertTrue(filter.matches("Tz-Kih-Ket", 1));
		assertFalse(filter.matches("Guardian of Olm", 1));
		// Regex characters in names are literal
		assertFalse(NpcFilter.parse("a.c").matches("abc", 0));
	}

	@Test
	public void regexTakesItsWholeLine()
	{
		NpcFilter filter = NpcFilter.parse("/^(spider|bat){1,2}$/\n/giant (rat|frog)/");
		assertTrue(filter.matches("Spider", 0));
		assertTrue(filter.matches("batbat", 0));
		assertTrue(filter.matches("Giant Frog", 0));
		assertFalse(filter.matches("Goblin", 0));
		assertTrue(filter.getProblems().isEmpty());
	}

	@Test
	public void badRegexIsReportedAndSkipped()
	{
		NpcFilter filter = NpcFilter.parse("/(unclosed/\nGoblin");
		assertEquals(1, filter.getProblems().size());
		assertTrue(filter.getProblems().get(0).contains("(unclosed"));
		assertTrue(filter.matches("Goblin", 0));
	}

	@Test
	public void denyWinsOverAllow()
	{
		NpcFilter allow = NpcFilter.parse("*Giant");
		NpcFilter deny = NpcFilter.parse("Moss Giant");
		assertTrue(NpcFilter.allows(allow, deny, "Hill Giant", 0));
		assertFalse(NpcFilter.allows(allow, deny, "Moss Giant", 0));
		assertFalse(NpcFilter.allows(allow, deny, "Goblin", 0));
		assertFalse(NpcFilter.allows(NpcFilter.EMPTY, deny, "Moss Giant", 0));
	}
}
