package com.betteropponentinfo;

import lombok.Value;

/**
 * A bar placed in a group, with the group member it matched (null in the default group).
 */
@Value
class PlacedBar
{
	BarData bar;
	GroupMember member;
	int memberIndex;
}
