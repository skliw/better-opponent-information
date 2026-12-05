package com.betteropponentinfo;

/**
 * Builds the text for each text field on a bar.
 */
final class BarText
{
	static final String ENGAGED_MARKER = "*";

	private BarText()
	{
	}

	/**
	 * The text fields, in the order they appear when they share an anchor.
	 */
	enum Field
	{
		MARKER, NAME, LEVEL, HP
	}

	/**
	 * When a line doesn't fit, fields are dropped in this order.
	 */
	static final Field[] DROP_ORDER = {Field.LEVEL, Field.MARKER, Field.NAME, Field.HP};

	/**
	 * @return the field's text for this bar, or an empty string if there is nothing to show
	 */
	static String text(Field field, BarData bar, HpDisplay hpDisplay)
	{
		switch (field)
		{
			case MARKER:
				return bar.isEngaged() ? ENGAGED_MARKER : "";
			case NAME:
				return bar.getName() == null ? "" : bar.getName();
			case LEVEL:
				return bar.getCombatLevel() > 0 ? "(level-" + bar.getCombatLevel() + ")" : "";
			default:
				return hitpoints(hpDisplay, bar.getCurrentHp(), bar.getMaxHp(), bar.isHitpointsKnown());
		}
	}

	/**
	 * @return the hitpoints text. Falls back to a percentage when hitpoints are unknown.
	 */
	static String hitpoints(HpDisplay display, int current, int max, boolean known)
	{
		if (max <= 0)
		{
			return "";
		}

		String percent = percent(current, max);
		if (!known || display == HpDisplay.PERCENTAGE)
		{
			return percent;
		}
		String flat = current + " / " + max;
		return display == HpDisplay.FLAT ? flat : flat + " (" + percent + ")";
	}

	/**
	 * Percentage with one decimal place, rounded down so a living opponent never shows 0%, and 100% only at full.
	 */
	static String percent(int current, int max)
	{
		long tenths = (long) current * 1000 / max;
		if (current > 0 && tenths == 0)
		{
			tenths = 1;
		}
		return (tenths / 10) + "." + (tenths % 10) + "%";
	}

	/**
	 * @return the spacing before a field that follows another at the same anchor. The marker sits directly against
	 * what follows it (*Vasa), and HP gets extra space.
	 */
	static String separator(Field previous, Field field)
	{
		if (previous == null || previous == Field.MARKER)
		{
			return "";
		}
		return field == Field.HP ? "  " : " ";
	}
}
