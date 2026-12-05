package com.betteropponentinfo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Where a text field sits relative to its bar.
 */
@Getter
@RequiredArgsConstructor
public enum TextPosition
{
	HIDDEN("Hidden", Row.NONE, Column.NONE),
	ABOVE_LEFT("Above left", Row.ABOVE, Column.LEFT),
	ABOVE_CENTER("Above centre", Row.ABOVE, Column.CENTER),
	ABOVE_RIGHT("Above right", Row.ABOVE, Column.RIGHT),
	INSIDE_LEFT("Inside left", Row.INSIDE, Column.LEFT),
	INSIDE_CENTER("Inside centre", Row.INSIDE, Column.CENTER),
	INSIDE_RIGHT("Inside right", Row.INSIDE, Column.RIGHT),
	BELOW_LEFT("Below left", Row.BELOW, Column.LEFT),
	BELOW_CENTER("Below centre", Row.BELOW, Column.CENTER),
	BELOW_RIGHT("Below right", Row.BELOW, Column.RIGHT);

	enum Row
	{
		NONE, ABOVE, INSIDE, BELOW
	}

	enum Column
	{
		NONE, LEFT, CENTER, RIGHT
	}

	private final String name;
	private final Row row;
	private final Column column;

	@Override
	public String toString()
	{
		return name;
	}
}
