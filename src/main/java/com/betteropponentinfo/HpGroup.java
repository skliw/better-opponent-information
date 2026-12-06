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
	static final int MIN_FADE_MS = 100;
	static final int MAX_FADE_MS = 5000;
	static final int DEFAULT_FADE_MS = 1000;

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
	/** Nameplates for this group's NPCs: follow the NPC nameplates card, always or never. */
	private GroupNameplates nameplates = GroupNameplates.DEFAULT;
	/** Nameplate style for this group's NPCs, on top of the NPC nameplates card's. */
	private BarOverrides nameplateStyle = new BarOverrides();
	/** False for a group that only styles nameplates: its opponents' bars stay in the HP bars card. */
	private boolean showFrame = true;
	/** Grow the frame while a bar's text wouldn't fit. */
	private boolean growToFit;
	/** Make text smaller when it wouldn't fit. */
	private boolean shrinkText;
	/** What a bar does when its opponent dies. */
	private DeathMode death = DeathMode.KEEP;
	/** How long the fade takes, in milliseconds. */
	private int fadeMs = DEFAULT_FADE_MS;
	/** Appearance defaults for every bar in the group. */
	private BarOverrides defaults = new BarOverrides();
}
