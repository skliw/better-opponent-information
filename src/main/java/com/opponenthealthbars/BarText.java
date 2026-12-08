package com.opponenthealthbars;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
		MARKER, NAME, LEVEL, HP, QUEUED
	}

	/**
	 * When a line doesn't fit, fields are dropped in this order.
	 */
	static final Field[] DROP_ORDER = {Field.QUEUED, Field.LEVEL, Field.MARKER, Field.NAME, Field.HP};

	/**
	 * @return the field's text for this bar with these settings, or an empty string if there is nothing to show
	 */
	static String text(Field field, BarData bar, BarAppearance appearance)
	{
		if (field != Field.QUEUED)
		{
			return text(field, bar, appearance.getHpDisplay());
		}
		StringBuilder text = new StringBuilder();
		for (Part part : queuedParts(bar, appearance))
		{
			text.append(part.text);
		}
		return text.toString();
	}

	/**
	 * A piece of text in its own colour.
	 */
	static final class Part
	{
		final String text;
		final Color color;

		Part(String text, Color color)
		{
			this.text = text;
			this.color = color;
		}
	}

	/**
	 * The queued damage text, split into coloured parts: yours in the queued damage colour, party members' in the
	 * party colour (or each member's own). Only damage this bar shows counts. Empty when nothing is queued.
	 */
	static List<Part> queuedParts(BarData bar, BarAppearance appearance)
	{
		int mine = appearance.isShowQueued() ? Math.max(0, bar.getQueuedDamage()) : 0;
		List<BarData.QueuedPart> party = new ArrayList<>();
		int partyTotal = 0;
		if (appearance.isShowParty())
		{
			for (BarData.QueuedPart part : bar.getPartyQueued())
			{
				if (part.getDamage() > 0)
				{
					party.add(part);
					partyTotal += part.getDamage();
				}
			}
		}
		QueuedTextMode mode = appearance.getQueuedText() == null ? QueuedTextMode.COMBINED : appearance.getQueuedText();
		boolean colored = appearance.isQueuedTextColored();
		Color text = appearance.getTextColor();
		Color own = colored ? appearance.getQueuedColor() : text;
		Color partyColor = colored ? partyTotalColor(party, appearance) : text;

		switch (mode)
		{
			case MINE:
				return mine > 0 ? Collections.singletonList(new Part("-" + mine, own)) : Collections.emptyList();
			case PARTY:
				return partyTotal > 0 ? Collections.singletonList(new Part("-" + partyTotal, partyColor))
					: Collections.emptyList();
			case SEPARATE:
			{
				List<Part> parts = new ArrayList<>();
				if (mine > 0)
				{
					parts.add(new Part("-" + mine, own));
				}
				for (BarData.QueuedPart part : party)
				{
					String gap = parts.isEmpty() ? "" : " ";
					parts.add(new Part(gap + "-" + part.getDamage(), colored ? appearance.partyColor(part.getSlot()) : text));
				}
				return parts;
			}
			default:
			{
				int total = mine + partyTotal;
				if (total <= 0)
				{
					return Collections.emptyList();
				}
				// Only one source: its colour. Both: yours, as the total includes your damage.
				return Collections.singletonList(new Part("-" + total, mine > 0 ? own : partyColor));
			}
		}
	}

	/**
	 * @return the colour of the party's damage shown as one number: the party colour if one is set, else the colour of
	 * the member with the most damage queued
	 */
	private static Color partyTotalColor(List<BarData.QueuedPart> party, BarAppearance appearance)
	{
		if (appearance.getPartyColor() != null || party.isEmpty())
		{
			return appearance.partyColor(0);
		}
		BarData.QueuedPart most = party.get(0);
		for (BarData.QueuedPart part : party)
		{
			if (part.getDamage() > most.getDamage())
			{
				most = part;
			}
		}
		return appearance.partyColor(most.getSlot());
	}

	/**
	 * @return the field's text for this bar, or an empty string if there is nothing to show. Not for queued damage,
	 * which needs the bar's settings.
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
			case QUEUED:
				return "";
			default:
				String hp = hitpoints(hpDisplay, bar.getCurrentHp(), bar.getMaxHp(), bar.isHitpointsKnown());
				// Estimated numbers are marked as approximate; a percentage is the game's own
				return bar.isHitpointsEstimated() && hpDisplay != HpDisplay.PERCENTAGE && !hp.isEmpty() ? "~" + hp : hp;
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
