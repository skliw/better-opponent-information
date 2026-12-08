package com.opponenthealthbars;

import lombok.Data;

/**
 * One member of a custom group: an opponent name or a rule, with its bar settings.
 */
@Data
class GroupMember
{
	static final int MIN_WIDTH_PERCENT = 10;
	static final int MAX_WIDTH_PERCENT = 100;
	static final double MIN_HEIGHT_WEIGHT = 0.25;
	static final double MAX_HEIGHT_WEIGHT = 5;

	private MemberMatch match = MemberMatch.NAME;
	/** The opponent name, or the text for "name contains". Unused by the other rules. */
	private String name = "";
	/** Bar width as a share of the frame. */
	private int widthPercent = MAX_WIDTH_PERCENT;
	/** Bar height relative to a normal (100%) bar. Shown to users as a percentage. */
	private double heightWeight = 1;
	/** Where a bar narrower than the frame sits; null uses the group's alignment. */
	private BarAlignment anchor;
	/** Give this member a bar as soon as it is nearby, without fighting it. Only for name members. */
	private boolean showNearby;
	private BarOverrides overrides = new BarOverrides();

	/**
	 * @return a short description for preview bars and messages
	 */
	String label()
	{
		MemberMatch m = match != null ? match : MemberMatch.NAME;
		String text = name != null ? name.trim() : "";
		if (m.isUsesText())
		{
			return text;
		}
		return m.getLabel();
	}
}
