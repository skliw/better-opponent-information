package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * How a group member picks its opponents: by name, or by a rule.
 * <p>
 * When several groups could take an opponent, the most specific match wins: an exact name, then "name contains",
 * then "any boss", "any other NPC" or "any player". Within the same kind of match, the higher group wins.
 */
@Getter
@RequiredArgsConstructor
public enum MemberMatch
{
	NAME("Name", 0, true),
	CONTAINS("Name contains", 1, true),
	ANY_BOSS("Any boss", 2, false),
	ANY_OTHER("Any other NPC", 2, false),
	ANY_PLAYER("Any player", 2, false);

	private final String label;
	/** Lower is more specific. */
	private final int tier;
	/** True if the member's name text is used. */
	private final boolean usesText;

	/**
	 * @return true if this member takes an opponent with this name and kind
	 */
	boolean matches(String memberText, String opponentName, boolean boss, boolean player)
	{
		switch (this)
		{
			case ANY_BOSS:
				return boss;
			case ANY_OTHER:
				return !boss && !player;
			case ANY_PLAYER:
				return player;
			case CONTAINS:
			{
				String text = Breakpoints.normalizeName(memberText);
				return !text.isEmpty() && Breakpoints.normalizeName(opponentName).contains(text);
			}
			default:
			{
				String text = Breakpoints.normalizeName(memberText);
				return !text.isEmpty() && text.equals(Breakpoints.normalizeName(opponentName));
			}
		}
	}

	/**
	 * @return true if this member can take more than one kind of opponent, so its group may show several bars for it
	 */
	boolean isRule()
	{
		return this != NAME;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
