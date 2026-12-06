package com.betteropponentinfo;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * A custom HP group: a frame on screen holding bars for the opponents named in it, in order.
 * Saved as JSON in the plugin's config.
 */
@Data
class HpGroup
{
	static final int MIN_MAX_BARS = 1;
	static final int MAX_MAX_BARS = 20;
	static final int MIN_KEEP_BARS_SECONDS = 1;
	static final int MAX_KEEP_BARS_SECONDS = 60;
	static final int DEFAULT_KEEP_BARS_SECONDS = 5;

	/** Stable ID; also names the frame's saved position, so it never changes. */
	private String id;
	private String name = "New group";
	private boolean enabled = true;
	private List<GroupMember> members = new ArrayList<>();
	/** Order of bars for the same member, for example several crystals. */
	private SortMode sortMode = SortMode.MOST_RECENT;
	private int maxBars = 4;
	private GrowDirection growDirection = GrowDirection.DOWN;
	private int spacing = 2;
	private BarLayout layout = BarLayout.HORIZONTAL;
	private BarAlignment alignment = BarAlignment.CENTER;
	/** Frame width in pixels. */
	private int width = 200;
	/** Height of a 1x bar in pixels. */
	private int unitHeight = 20;
	/** Show the player's own queued damage on this group's bars. */
	private boolean showQueuedDamage = true;
	/** Show party members' queued damage on this group's bars. */
	private boolean showPartyDamage = true;
	/** How long a bar stays after the fight, in seconds. */
	private int keepBarsSeconds = DEFAULT_KEEP_BARS_SECONDS;
	/** Appearance defaults for every bar in the group. */
	private BarOverrides defaults = new BarOverrides();
}
