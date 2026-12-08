package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import org.junit.Test;

public class LegacySettingsTest
{
	@Test
	public void defaultDenyListIsAddedToSavedLists()
	{
		assertEquals("Jewelled Crab*", LegacySettings.withDefaultDenyList(""));
		assertEquals("Jewelled Crab*", LegacySettings.withDefaultDenyList("  "));
		assertEquals("Vasa*\nJewelled Crab*", LegacySettings.withDefaultDenyList("Vasa*"));
		assertEquals("jewelled crab", LegacySettings.withDefaultDenyList("jewelled crab"));
		// The default list really hides the crab
		NpcFilter filter = NpcFilter.parse(OpponentHealthBarsConfig.DEFAULT_DENY_LIST);
		assertTrue(filter.matches("Jewelled Crab", 0));
		assertTrue(filter.matches("Jewelled Crab (red)", 0));
		assertFalse(filter.matches("Crab", 0));
	}

	@Test
	public void oldHpBarsStyleIsRead()
	{
		LegacySettings.OldStyle style = LegacySettings.parse(new Gson(),
			"{\"shape\":\"SLIM\",\"healthColor\":-65536,\"hpFormat\":\"PERCENTAGE\",\"nameSize\":12,\"breakpoints\":\"50\"}");
		assertEquals(BarShape.SLIM, style.shape);
		assertEquals(Integer.valueOf(-65536), style.healthColor);
		assertEquals(HpDisplay.PERCENTAGE, style.hpFormat);
		assertEquals(Integer.valueOf(12), style.nameSize);
		assertNull(style.borderWidth);
	}

	@Test
	public void unreadableStyleIsSkipped()
	{
		assertNull(LegacySettings.parse(new Gson(), "not json {"));
		assertNull(LegacySettings.parse(new Gson(), " "));
	}

	@Test
	public void ticksBecomeSeconds()
	{
		assertEquals(Integer.valueOf(6), LegacySettings.secondsFromTicks("10"));
		assertEquals(Integer.valueOf(1), LegacySettings.secondsFromTicks("0"));
		assertEquals(Integer.valueOf(60), LegacySettings.secondsFromTicks("500"));
		assertNull(LegacySettings.secondsFromTicks("x"));
	}
}
