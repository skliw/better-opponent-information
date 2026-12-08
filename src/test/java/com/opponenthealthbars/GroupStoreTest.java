package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class GroupStoreTest
{
	private static final Gson GSON = new Gson();

	@Test
	public void jsonRoundTrip()
	{
		HpGroup group = GroupStore.newGroup();
		group.setName("Vasa");
		GroupMember member = new GroupMember();
		member.setName("Vasa Nistirio");
		member.setHeightWeight(2);
		member.getOverrides().setHealthColor(Color.ORANGE.getRGB());
		member.getOverrides().setHpPosition(TextPosition.ABOVE_RIGHT);
		group.getMembers().add(member);

		List<HpGroup> list = new ArrayList<>();
		list.add(group);
		String json = GSON.toJson(list);
		List<HpGroup> parsed = GSON.fromJson(json, new TypeToken<List<HpGroup>>()
		{
		}.getType());

		assertEquals(group, parsed.get(0));
		assertEquals(TextPosition.ABOVE_RIGHT, parsed.get(0).getMembers().get(0).getOverrides().getHpPosition());
	}

	@Test
	public void sanitizeFillsGapsAndClamps()
	{
		List<HpGroup> list = GSON.fromJson("[{\"maxBars\":0,\"width\":5,\"members\":[{\"heightWeight\":99},null]},null]",
			new TypeToken<List<HpGroup>>()
			{
			}.getType());
		list = new ArrayList<>(list);
		GroupStore.sanitize(list);

		assertEquals(1, list.size());
		HpGroup group = list.get(0);
		assertNotNull(group.getId());
		assertNotNull(group.getDefaults());
		assertEquals(HpGroup.MIN_MAX_BARS, group.getMaxBars());
		assertEquals(FrameLayout.MIN_BAR_WIDTH, group.getWidth());
		assertEquals(1, group.getMembers().size());
		assertEquals(GroupMember.MAX_HEIGHT_WEIGHT, group.getMembers().get(0).getHeightWeight(), 0);
	}

	@Test
	public void overridesFallBackLevelByLevel()
	{
		BarAppearance global = BarAppearance.builder()
			.healthColor(Color.GREEN).backgroundColor(Color.RED).borderColor(Color.BLACK)
			.markerPosition(TextPosition.HIDDEN).namePosition(TextPosition.INSIDE_LEFT)
			.levelPosition(TextPosition.HIDDEN).hpPosition(TextPosition.INSIDE_RIGHT)
			.hpDisplay(HpDisplay.BOTH).build();

		BarOverrides groupDefaults = new BarOverrides();
		groupDefaults.setHealthColor(Color.BLUE.getRGB());
		groupDefaults.setHpPosition(TextPosition.ABOVE_CENTER);

		BarOverrides member = new BarOverrides();
		member.setHpPosition(TextPosition.BELOW_LEFT);
		member.setBreakpoints("50");

		BarAppearance resolved = global.with(groupDefaults).with(member);
		assertEquals(Color.BLUE, resolved.getHealthColor());
		assertEquals(Color.RED, resolved.getBackgroundColor());
		assertEquals(TextPosition.BELOW_LEFT, resolved.getHpPosition());
		assertEquals(TextPosition.INSIDE_LEFT, resolved.getNamePosition());
		assertEquals(0.5f, resolved.getBreakpoints()[0], 1e-6f);
		assertNull(global.with(groupDefaults).getBreakpoints());
	}
}
