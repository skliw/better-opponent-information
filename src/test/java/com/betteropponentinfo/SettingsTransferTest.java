package com.betteropponentinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import com.google.gson.Gson;
import java.awt.Color;
import org.junit.Test;

public class SettingsTransferTest
{
	// parse() only needs Gson; config isn't touched until apply()
	private final SettingsTransfer transfer = new SettingsTransfer(null, new GroupStore(null, new Gson()), new Gson());

	private SettingsTransfer.Parsed parse(String json) throws SettingsTransfer.ImportException
	{
		return transfer.parse(json);
	}

	private String importError(String json)
	{
		try
		{
			transfer.parse(json);
			fail("Expected the import to be refused");
			return null;
		}
		catch (SettingsTransfer.ImportException e)
		{
			return e.getMessage();
		}
	}

	@Test
	public void colorsRoundTrip()
	{
		assertEquals("#E6009236", SettingsTransfer.hex(new Color(0, 146, 54, 230).getRGB()));
		assertEquals(new Color(0, 146, 54, 230).getRGB(), SettingsTransfer.parseColor("#E6009236"));
		assertEquals(new Color(0, 160, 80).getRGB(), SettingsTransfer.parseColor("00A050"));
	}

	@Test
	public void readsSettingsAndGroups() throws Exception
	{
		SettingsTransfer.Parsed parsed = parse("{\"format\":\"better-opponent-information\",\"version\":1,"
			+ "\"settings\":{\"shape\":\"modern\",\"healthColor\":\"#FF00FF00\",\"maxBars\":6,\"multiCombat\":true},"
			+ "\"groups\":[{\"id\":\"a\",\"name\":\"Vasa\",\"defaults\":{\"healthColor\":\"#FFFF0000\"},"
			+ "\"members\":[{\"name\":\"Vasa Nistirio\",\"overrides\":{\"textColor\":\"#FFFFFFFF\"}}]}]}");

		assertEquals(BarShape.MODERN, parsed.settings.get("shape"));
		assertEquals(Color.GREEN, parsed.settings.get("healthColor"));
		assertEquals(6, parsed.settings.get("maxBars"));
		assertEquals(true, parsed.settings.get("multiCombat"));

		assertEquals(1, parsed.groups.size());
		HpGroup group = parsed.groups.get(0);
		assertEquals("Vasa", group.getName());
		assertEquals(Integer.valueOf(Color.RED.getRGB()), group.getDefaults().getHealthColor());
		assertEquals(Integer.valueOf(Color.WHITE.getRGB()), group.getMembers().get(0).getOverrides().getTextColor());
		// Missing values are filled in
		assertEquals(MemberMatch.NAME, group.getMembers().get(0).getMatch());
	}

	@Test
	public void refusesOtherJson()
	{
		assertTrue(importError("").contains("nothing to import"));
		assertTrue(importError("not json {").contains("isn't"));
		assertTrue(importError("{\"settings\":{}}").contains("format"));
		assertTrue(importError("{\"format\":\"better-opponent-information\",\"version\":99}").contains("newer"));
	}

	@Test
	public void listsEveryProblem()
	{
		String message = importError("{\"format\":\"better-opponent-information\",\"settings\":{"
			+ "\"shape\":\"ROUND\",\"maxBars\":\"lots\",\"bogus\":1,\"healthColor\":\"green\"}}");
		assertTrue(message, message.contains("Nothing was changed"));
		assertTrue(message, message.contains("OLD_SCHOOL"));
		assertTrue(message, message.contains("whole number"));
		assertTrue(message, message.contains("Unknown setting \"bogus\""));
		assertTrue(message, message.contains("colour"));
	}

	@Test
	public void duplicateGroupIdsGetNewOnes() throws Exception
	{
		SettingsTransfer.Parsed parsed = parse("{\"format\":\"better-opponent-information\","
			+ "\"groups\":[{\"id\":\"x\",\"name\":\"A\"},{\"id\":\"x\",\"name\":\"B\"},{\"name\":\"C\"}]}");
		assertEquals(3, parsed.groups.size());
		assertEquals("x", parsed.groups.get(0).getId());
		assertNotEquals("x", parsed.groups.get(1).getId());
		assertFalse(parsed.groups.get(2).getId().isEmpty());
	}

	@Test
	public void sharedKeysExist()
	{
		// Every global style key is shared, and per-PC state isn't
		assertTrue(SettingsTransfer.keys().containsAll(GlobalSettings.keys()));
		assertFalse(SettingsTransfer.keys().contains("preview"));
		assertFalse(SettingsTransfer.keys().contains("dragHintSeen"));
		assertFalse(SettingsTransfer.keys().contains(GroupStore.CONFIG_KEY));
		assertTrue(SettingsTransfer.keys().containsAll(java.util.Arrays.asList("nameplateHover", "keepMyGameHpBar",
			"keepPlayersGameHpBars", "nameplateSelfOwnSize", "nameplateSelfWidth", "queuedPosition", "queuedText", "queuedTextColored")));
	}

	@Test
	public void hideAfterTicksBecomeSeconds()
	{
		assertEquals(Integer.valueOf(5), GlobalSettings.secondsFromTicks("8"));
		assertEquals(Integer.valueOf(1), GlobalSettings.secondsFromTicks("0"));
		assertEquals(Integer.valueOf(60), GlobalSettings.secondsFromTicks("500"));
		assertNull(GlobalSettings.secondsFromTicks("abc"));
	}

	@Test
	public void overridesCopyAndClear()
	{
		BarOverrides overrides = new BarOverrides();
		assertTrue(overrides.isEmpty());
		overrides.setShape(BarShape.SLIM);
		overrides.setHpPosition(TextPosition.ABOVE_RIGHT);
		overrides.setBreakpoints("50");

		overrides.setTextShadow(false);
		overrides.setBreakpointGap(4);
		overrides.setQueuedPosition(TextPosition.BELOW_RIGHT);
		overrides.setQueuedText(QueuedTextMode.SEPARATE);
		overrides.setQueuedTextColored(false);
		assertEquals(8, overrides.setCount());
		BarOverrides copy = overrides.copy();
		assertEquals(overrides, copy);
		copy.clear();
		assertTrue(copy.isEmpty());
		assertFalse(overrides.isEmpty());
	}

	@Test
	public void textShadowAndGapOverride()
	{
		BarOverrides overrides = new BarOverrides();
		overrides.setTextShadow(false);
		overrides.setBreakpointGap(5);
		BarAppearance appearance = GlobalSettings.factoryAppearance().with(overrides);
		assertFalse(appearance.isTextShadow());
		assertEquals(5, appearance.getBreakpointGap());
	}

	@Test
	public void readsNameplateSettingsAndStyle() throws Exception
	{
		SettingsTransfer.Parsed parsed = parse("{\"format\":\"better-opponent-information\","
			+ "\"settings\":{\"nameplates\":true,\"nameplateAnchor\":\"HEAD\",\"nameplateDenyList\":\"Goblin\"},"
			+ "\"nameplateStyle\":{\"healthColor\":\"#FF0000FF\",\"shape\":\"SLIM\"},"
			+ "\"groups\":[{\"name\":\"A\",\"nameplates\":\"OFF\"}]}");
		assertEquals(true, parsed.settings.get("nameplates"));
		assertEquals(NameplateAnchor.HEAD, parsed.settings.get("nameplateAnchor"));
		assertEquals("Goblin", parsed.settings.get("nameplateDenyList"));
		assertEquals(Integer.valueOf(Color.BLUE.getRGB()), parsed.nameplateStyle.getHealthColor());
		assertEquals(BarShape.SLIM, parsed.nameplateStyle.getShape());
		assertEquals(GroupNameplates.OFF, parsed.groups.get(0).getNameplates());

		// Groups from before nameplates get the default switch
		assertEquals(GroupNameplates.DEFAULT,
			parse("{\"format\":\"better-opponent-information\",\"groups\":[{\"name\":\"B\"}]}").groups.get(0).getNameplates());
		assertTrue(importError("{\"format\":\"better-opponent-information\",\"nameplateStyle\":[1]}")
			.contains("nameplateStyle"));

		HpGroup styled = parse("{\"format\":\"better-opponent-information\",\"groups\":[{\"name\":\"C\",\"showFrame\":false,"
			+ "\"nameplateStyle\":{\"healthColor\":\"#FFFF0000\"}}]}").groups.get(0);
		assertFalse(styled.isShowFrame());
		assertEquals(Integer.valueOf(Color.RED.getRGB()), styled.getNameplateStyle().getHealthColor());
		assertTrue(parse("{\"format\":\"better-opponent-information\",\"groups\":[{\"name\":\"D\"}]}").groups.get(0).isShowFrame());

		// Your own nameplate's style and Show setting
		SettingsTransfer.Parsed self = parse("{\"format\":\"better-opponent-information\",\"settings\":{\"nameplateSelfShow\":\"DAMAGED\"},"
			+ "\"nameplateSelfStyle\":{\"healthColor\":\"#FF00FF00\"}}");
		assertEquals(SelfNameplateMode.DAMAGED, self.settings.get("nameplateSelfShow"));
		assertEquals(Integer.valueOf(Color.GREEN.getRGB()), self.selfStyle.getHealthColor());
		assertNull(parsed.selfStyle);
		SettingsTransfer.Parsed others = parse("{\"format\":\"better-opponent-information\",\"settings\":{\"nameplateOthers\":\"PARTY\"},"
			+ "\"nameplateOthersStyle\":{\"healthColor\":\"#FF0000FF\"}}");
		assertEquals(OtherPlayersMode.PARTY, others.settings.get("nameplateOthers"));
		assertEquals(Integer.valueOf(Color.BLUE.getRGB()), others.othersStyle.getHealthColor());
		assertNull(parsed.barsStyle);
		SettingsTransfer.Parsed bars = parse("{\"format\":\"better-opponent-information\",\"barsStyle\":{\"healthColor\":\"#FFFF0000\"}}");
		assertEquals(Integer.valueOf(Color.RED.getRGB()), bars.barsStyle.getHealthColor());
		assertTrue(importError("{\"format\":\"better-opponent-information\",\"nameplateSelfStyle\":5}")
			.contains("nameplateSelfStyle"));
	}

	@Test
	public void groupDeathSettings() throws Exception
	{
		HpGroup plain = parse("{\"format\":\"better-opponent-information\",\"groups\":[{\"name\":\"A\"}]}").groups.get(0);
		assertEquals(DeathMode.KEEP, plain.getDeath());
		assertEquals(HpGroup.DEFAULT_FADE_MS, plain.getFadeMs());
		HpGroup fading = parse("{\"format\":\"better-opponent-information\",\"groups\":[{\"name\":\"B\",\"death\":\"FADE\","
			+ "\"fadeMs\":99999}]}").groups.get(0);
		assertEquals(DeathMode.FADE, fading.getDeath());
		assertEquals(HpGroup.MAX_FADE_MS, fading.getFadeMs());
	}

	@Test
	public void nameplateStyleReadsBack()
	{
		Gson gson = new Gson();
		BarOverrides style = new BarOverrides();
		style.setHpPosition(TextPosition.INSIDE_CENTER);
		assertEquals(style, BetterOpponentInfoPlugin.parseNameplateStyle(gson, gson.toJson(style)));
		assertTrue(BetterOpponentInfoPlugin.parseNameplateStyle(gson, "not json {").isEmpty());
		assertTrue(BetterOpponentInfoPlugin.parseNameplateStyle(gson, "").isEmpty());
	}

	@Test
	public void gameBarWidthFollowsScale()
	{
		assertEquals(30, GameHealthBars.widthFor(30));
		assertEquals(30, GameHealthBars.widthFor(1));
		assertEquals(100, GameHealthBars.widthFor(100));
		assertEquals(120, GameHealthBars.widthFor(118));
		assertEquals(160, GameHealthBars.widthFor(255));
	}

	@Test
	public void factoryDefaultsMatchConfig()
	{
		BarAppearance factory = GlobalSettings.factoryAppearance();
		assertEquals(BarShape.OLD_SCHOOL, factory.getShape());
		assertEquals(TextPosition.INSIDE_LEFT, factory.getNamePosition());
		assertEquals(16, factory.getHpSize());
	}
}
