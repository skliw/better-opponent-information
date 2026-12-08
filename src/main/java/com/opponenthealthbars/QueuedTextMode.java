package com.opponenthealthbars;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * What the Queued text field shows.
 */
@Getter
@RequiredArgsConstructor
public enum QueuedTextMode
{
	MINE("Mine"),
	PARTY("Party"),
	COMBINED("Combined total"),
	SEPARATE("Separate");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
