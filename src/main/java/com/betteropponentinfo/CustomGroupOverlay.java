package com.betteropponentinfo;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * A custom group's frame. Its settings live in the group, edited from the sidebar panel.
 */
class CustomGroupOverlay extends HpGroupOverlay
{
	private static final String OVERLAY_NAME_PREFIX = "betteropponentinfo.group.";

	private final GroupStore store;
	@Getter
	private final String groupId;

	CustomGroupOverlay(String groupId, BetterOpponentInfoPlugin plugin, GroupStore store, OverlayManager overlayManager,
		BarRenderer renderer)
	{
		// Key for the frame's saved position and size; the group ID never changes
		super(OVERLAY_NAME_PREFIX + groupId, plugin, overlayManager, renderer);
		this.groupId = groupId;
		this.store = store;
	}

	private HpGroup group()
	{
		return store.find(groupId);
	}

	@Override
	String frameLabel()
	{
		HpGroup group = group();
		return group == null || group.getName().trim().isEmpty() ? "Custom group" : group.getName();
	}

	@Override
	boolean isActive()
	{
		HpGroup group = group();
		return group != null && group.isEnabled() && group.isShowFrame();
	}

	@Override
	DeathMode deathMode()
	{
		HpGroup group = group();
		return group != null ? group.getDeath() : DeathMode.KEEP;
	}

	@Override
	int fadeMs()
	{
		HpGroup group = group();
		return group != null ? group.getFadeMs() : HpGroup.DEFAULT_FADE_MS;
	}

	@Override
	boolean growToFit()
	{
		HpGroup group = group();
		return group != null && group.isGrowToFit();
	}

	@Override
	boolean shrinkText()
	{
		HpGroup group = group();
		return group != null && group.isShrinkText();
	}

	@Override
	int configuredWidth()
	{
		HpGroup group = group();
		return group != null ? group.getWidth() : FrameLayout.MIN_BAR_WIDTH;
	}

	@Override
	int configuredUnitHeight()
	{
		HpGroup group = group();
		return group != null ? group.getUnitHeight() : FrameLayout.MIN_BAR_HEIGHT;
	}

	@Override
	void saveSize(int width, int unitHeight)
	{
		store.updateGroup(groupId, GroupStore.Change.SIZE, this, g ->
		{
			g.setWidth(width);
			g.setUnitHeight(unitHeight);
		});
	}

	@Override
	int spacing()
	{
		HpGroup group = group();
		return group != null ? group.getSpacing() : 0;
	}

	@Override
	GrowDirection growDirection()
	{
		HpGroup group = group();
		return group != null ? group.getGrowDirection() : GrowDirection.DOWN;
	}

	@Override
	BarAlignment alignment()
	{
		HpGroup group = group();
		return group != null ? group.getAlignment() : BarAlignment.CENTER;
	}

	@Override
	BarLayout layout()
	{
		HpGroup group = group();
		return group != null ? group.getLayout() : BarLayout.HORIZONTAL;
	}

	@Override
	List<FrameLayout.SlotSpec> reservedSlots(Graphics2D graphics)
	{
		HpGroup group = group();
		if (group == null || group.getMembers().isEmpty())
		{
			return Collections.singletonList(FrameLayout.SlotSpec.FULL_WIDTH);
		}

		List<GroupMember> members = slotMembers(group);
		List<FrameLayout.SlotSpec> slots = new ArrayList<>(members.size());
		for (GroupMember member : members)
		{
			slots.add(slotSpec(graphics, member, plugin.getAppearance(group, member)));
		}
		return slots;
	}

	/**
	 * The member each reserved slot is for: one slot per member, up to the group's max bars. A rule member (such as
	 * "Any other NPC") can match several opponents, so leftover slots go to the last rule member.
	 */
	static List<GroupMember> slotMembers(HpGroup group)
	{
		List<GroupMember> members = group.getMembers();
		int max = group.getMaxBars();
		List<GroupMember> slots = new ArrayList<>(members.subList(0, Math.min(members.size(), max)));
		GroupMember lastRule = null;
		for (GroupMember member : members)
		{
			if (member.getMatch().isRule())
			{
				lastRule = member;
			}
		}
		while (lastRule != null && slots.size() < max)
		{
			slots.add(lastRule);
		}
		return slots;
	}

	@Override
	List<PlacedBar> bars(boolean preview)
	{
		HpGroup group = group();
		if (group == null)
		{
			return Collections.emptyList();
		}
		if (!preview)
		{
			return plugin.getCustomGroupBars(groupId);
		}

		// One sample bar per slot, named after its member
		List<GroupMember> members = slotMembers(group);
		if (members.isEmpty())
		{
			return Collections.singletonList(new PlacedBar(PreviewBars.sample(0, group.getName()), null, 0));
		}
		List<PlacedBar> bars = new ArrayList<>(members.size());
		for (int i = 0; i < members.size(); i++)
		{
			GroupMember member = members.get(i);
			String name = member.label().isEmpty() ? group.getName() : member.label();
			bars.add(new PlacedBar(PreviewBars.sample(i, name), member, group.getMembers().indexOf(member)));
		}
		return bars;
	}

	@Override
	BarAppearance appearance(PlacedBar bar)
	{
		HpGroup group = group();
		return group != null ? plugin.getAppearance(group, bar.getMember()) : plugin.getBarsAppearance();
	}
}
