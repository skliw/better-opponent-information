package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The shape of a bar. Any shape works with any {@link ColorMode}.
 */
@Getter
@RequiredArgsConstructor
public enum BarShape
{
	/** Flat and crisp, like the game's own health bars. */
	OLD_SCHOOL("Old School"),
	/** Rounded corners with a soft shine. */
	MODERN("Modern"),
	/** A thin bar; put text above or below it. */
	SLIM("Slim"),
	/** Split into ten blocks. */
	SEGMENTED("Segmented");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
