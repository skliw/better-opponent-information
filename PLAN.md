# Better Opponent Information: product plan

Status: **Version 1.0.0**, submitted to the Plugin Hub.
- **Stage 1 (built, tested in-game):** default group, Old School bar, text options, breakpoints (one global
  list for now), boss bar replacement, drag and settings resizing, Preview.
- **Stage 2 (built, awaiting in-game test):** custom HP groups, per-bar overrides (breakpoints move here), sidebar panel, bar alignment,
  text positions, the game's extra boss bar.

Build notes:
- The default group's bars are all 1x and full width; relative sizes are for custom-group bars.
- A custom group's frame reserves room for one bar per member (up to Max bars). If the group has a rule member
  (name contains, any boss, any other NPC), leftover room up to Max bars goes to the last rule member. Extra bars
  of an exact-name member draw past the frame's edge in its grow direction.
- The global breakpoints list stays: it applies to the default group, and to custom-group bars without their own.
- The extra boss bar is drawn in the bottom part of the boss bar's height, so frames don't change size. Its share
  of the height is a setting (**Extra bar height**, 10% to 60%, default 30%), also overridable per group or bar.
  Inside text is centred on the whole bar, extra bar included, so it doesn't move when an extra bar shows.
- Temporary: boss bar values are logged at debug level whenever they change, to learn what the threshold and split
  HP values hold. Remove once understood.

## Goal

One health bar plugin that fully replaces the built-in **Opponent Information** overlay and the game's
**boss health bar**. Users turn off Opponent Information and use this instead.

## Core ideas

- **Bar:** one opponent's health.
- **HP group:** a frame on screen that holds bars, laid out in order. Users can move it and resize it by
  dragging. Each group decides which opponents it takes in, how it orders them, and how its bars look.
- **Default group:** always there. Takes every opponent that no custom group claims. Out of the box, this is the
  only group, so a new user just sees a single bar.
- **Custom groups:** made by the user for specific encounters, for example a "Vasa" group with Vasa on top and the
  crystal under it.

## In scope for v1

### 1. Opponents
- Health for NPCs and bosses. Players and PvP are left for a later version.
- An opponent is an NPC you attack or hit, or one attacking you.
- A bar appears when an attack actually happens (your attack animation, the NPC's attack, or a hitsplat), not
  when you click. This covers ranged and magic before the projectile lands.
- Pets, followers and NPCs you are only talking to never get a bar.
- A bar stays for a set time after combat ends, then disappears. (Setting: **Hide after**, in ticks.)

### 2. Default group
- **Multi Combat Health Bars** checkbox, off by default.
  - **Off:** one bar for your current or most recent opponent.
  - **On:** one bar per tracked opponent.
- **Track** (multi mode): *Opponents I've hit* / *Opponents attacking me* / *Both*.
- **Sort by** (multi mode): *Bosses first* (default) / *Current target first* / *Most recent* / *Lowest HP* /
  *Highest HP*.

### 3. Custom HP groups
Each group has:
- **Name**, for example "Vasa".
- **Members**, in display order. Each member is one of:
  - **Name**: an exact opponent name, for example "Vasa Nistirio". Added by typing it, or with **+ Current**,
    which adds the opponent you are fighting (or last fought).
  - **Name contains**: any opponent whose name contains some text, for example "crystal".
  - **Any boss**: the NPC on the game's boss bar.
  - **Any other NPC**: anything that isn't a boss.
- An opponent matched by a group shows there instead of the default group. When several groups match, the most
  specific match wins (exact name, then name contains, then any boss / any other NPC), and the higher group wins
  between equal matches.
- "Boss" means the one NPC on the game's boss bar, so for example Olm's hands count as other NPCs unless named.
- **Sort by** for members with the same name, for example the four crystals.
- **Max bars** shown at once.
- **Grow direction** (down / up) and **Bar spacing** (pixels).
- Its own position and size on screen, saved between sessions.
- **Enabled** toggle, so groups for content you're not doing can be switched off without deleting them.

Example "Vasa" group:
```
Vasa Nistirio
Glowing crystal
```
Vasa's bar shows on top and the active crystal's bar sits under it, in their own frame, apart from the default
group.

### 4. Per-bar customization
Each member of a group can override the group's defaults:
- **Relative size:** width as a % of the frame (100% by default) and height as a % of a normal bar (100% by
  default, 200% is twice as tall). See section 8.
- **Anchor:** where a bar narrower than the frame sits (left, centre or right), or the group's alignment.
  Two narrower bars sharing one row is left for later.
- Colours (health, missing health, border)
- Text display (see section 5)
- Breakpoints, for example `75, 50, 25` on an Alchemical Hydra bar

Anything not overridden comes from the group, and the group's defaults come from the global settings.

### 5. Text on the bar
Choose any of these:
- **Name**
- **Combat level**
- **Engaged marker:** shows you've already hit this opponent (see open question 1)
- **HP:** flat (`250 / 500`), percentage (`50%`), both, or none
- Text colour and shadow

**Text positions.** Every text field (engaged marker, name, combat level, HP) has its own **Position** setting,
picked from nine anchors around the bar or **Hidden**. The Position setting replaces the on/off checkbox for each
field.

```
 Above left     Above centre     Above right
┌───────────────────────────────────────────┐
│ Inside left   Inside centre   Inside right │
└───────────────────────────────────────────┘
 Below left     Below centre     Below right
```

- Defaults (how stage 1 looks today):

  | Field          | Default position |
  |----------------|------------------|
  | Engaged marker | Hidden           |
  | Name           | Inside left      |
  | Combat level   | Hidden           |
  | HP             | Inside right     |

- **Above** and **Below** add a line of text to the bar's slot. The bar itself keeps the height from the frame
  (section 8), and the text line adds a fixed amount based on the font.
- Fields at the same anchor share one line, always in this order: marker, name, level, HP. For example
  `*Vasa (level-202)  250 / 500`.
- If a line doesn't fit, fields are hidden in this order until it does: level, marker, name, and HP last. Before
  the name is hidden, it is shortened with "..." (it keeps at least two letters).
- **Text sizes:** one size for HP text and one for the other fields (name, level, marker), 8 to 32. Both can be
  overridden per group or per bar. Text above or below a bar makes its row as tall as the biggest font in it; text
  inside a bar that is too big for the bar is hidden.
- Text at different anchors on the same row (for example Inside left and Inside right) that would overlap follows the
  same rule.
- Per-bar overrides (section 4) can change any field's position, for example HP above a big boss bar.

### 6. HP data
- **Bosses with a game boss bar:** exact HP from the game.
- **Other NPCs:** HP worked out from the bar over their head and the NPC's known max HP. Exact for most NPCs.
- The game's boss bar only ever covers one NPC. Other bars use the over-head method.
- **What counts as a boss:** the NPC currently on the game's boss bar, matched by ID or by name. (Some bosses, such
  as Tekton, change ID with each phase.)

### 7. Replacing the game's boss bar
- The plugin always overrides the game's boss bar: it hides the game's bar and draws its own.
- **Tested in-game:** with the game's boss bar turned off in its settings, boss HP is only approximate. So the
  setting must stay on. If it's off, the plugin posts a one-time chat message asking the player to turn it on, and
  uses the over-head method meanwhile.
- **Extras on the game's boss bar.** The game's bar can have more than HP, for example the yellow charge bars in
  the Fractured Archive. Hiding the game's bar currently hides these too. Plan:
  1. Temporary logging of the game's extra boss bar values (extra bar, thresholds, `HP_1` / `HP_2`), checked
     in-game against a boss with a charge bar and Tekton.
  2. Draw the game's extra bar as a thinner bar under the boss bar, with its own colour.
  3. If the thresholds turn out to be the game's phase markers, use them as automatic breakpoints (user
     breakpoints win).
- **Shared HP pools** (Dagonhai trio, maybe the Grotesque Guardians): parked until in-game testing shows how
  the game displays them.

### 8. Look and resizing
- **One style for v1: Old School.** Flat, crisp, similar to the Theatre of Blood bar.
- Styles live behind a small renderer interface, so new styles can be added later without changing the rest.
- **The frame sets the size; bars keep their ratios.**
  - A group stores its frame size in pixels. Dragging the frame and typing a size in the settings change the same
    value, so they always match.
  - Each bar stores a relative size: width as a % of the frame and height as a % of a normal bar (both 100% by
    default). A 200% boss bar is always twice as tall as a 100% bar.
  - The frame's height, minus spacing, is split between the bars by their weights. Shrinking or growing the frame
    scales every bar together.
  - Spacing stays a fixed number of pixels.
  - Bars narrower than the frame are aligned left, centre or right (a group setting, which each bar can override).
  - Bars stop shrinking at a minimum height (about 4 px). Text that no longer fits is hidden, not squashed.
- No animation: the bar jumps straight to the new value.

### 9. Preview
- A **Preview** toggle that fills every enabled group with sample bars (names from the group's members) so
  layout, order and per-bar settings can be tuned outside combat.

## How users set up groups

RuneLite's normal settings panel only supports a fixed list of options. It can't add or remove groups or
members. So v1 has two places for settings:
- **Settings panel (normal RuneLite config):** global defaults, the default group, Preview, Hide after.
- **Sidebar panel (new, opened from a toolbar icon):** create, rename, reorder, enable and delete custom groups,
  edit their members, and edit each bar's overrides. Saved in RuneLite's config as JSON, so it syncs like other
  settings.

## v1.1 plan

Agreed after the first round of in-game testing. Built in this order:

| Stage | Contents | Status |
|-------|----------|--------|
| 1 | Font setting, PvP (parity with Opponent Information), in-game check of AoE weapons | Font and AoE tested in-game; PvP built but untested |
| 2 | Queued damage (with bonus-XP table and learning), Show while nearby | Built, awaiting in-game test |
| 3 | Bar shapes and colour modes, themes, vertical layout | Built, awaiting in-game test |
| 4 | Party queued damage | Built, awaiting in-game test |
| 5 | Settings and UX polish (see UX-REVIEW.md), settings export / import / JSON editing | Built, awaiting in-game test |

### 10. Font
- **Font:** RuneScape Small (default), RuneScape, RuneScape Bold, or **Custom**: the name of any font installed on
  the PC. If the custom font isn't installed, RuneScape Small is used.
- Groups and single bars can override it, like text sizes.

### 11. Players and PvP
Goal: at least what Opponent Information offers, in single and multi mode.
- A player becomes an opponent the same way an NPC does: you attack or hit them, or (multi mode, **Track**
  allowing) they attack you.
- Players are only tracked where they can be attacked (the game offers "Attack" on players: Wilderness, PvP
  worlds, LMS, and so on), so following or trading someone never makes a bar.
- HP comes from the health bar over their head, shown as a percentage, since a player's max HP isn't known.
- **Look up player HP** (off by default): looks up the opponent's Hitpoints level on the hiscores through
  RuneLite's own hiscore client, so their HP shows as numbers. Only the player you're fighting is looked up.
- **Show players** (on by default) turns player bars off for people who only want NPCs.
- Custom groups get an **Any player** member type. "Any other NPC" never takes players.
- Hub rules: no opponent's opponent, no target scouting, no summaries of groups of players. Bars only ever show
  players you are fighting.

### 12. AoE and multi-hit weapons
Chinchompas, barrage, Venator bow bounces and Dinh's bulwark spec put your hitsplat on every target they hit, so
every one of them is tracked. With **Multi Combat Health Bars** on, each gets a bar; with it off, you see your
current target. Needs an in-game check; no changes planned.

### 13. Queued damage
Shows the damage your attack is about to do before the hitsplat lands, as a differently coloured part at the end
of the health fill.
- Worked out from your Hitpoints XP drop, which arrives as you attack: 1.33 XP per point of damage.
- Only for single-target attacks. AoE gives one XP drop for all targets, which can't be split.
- **Bonus XP:** some NPCs give extra XP, which would make the prediction too high.
  - A hardcoded table of NPCs with bonus XP and their multiplier makes the first hit right.
  - The plugin also learns each NPC's multiplier by comparing predictions with the hits that land. It only learns
    from clean cases (one target, one hit, big enough not to be thrown off by rounding), and saves what it learns,
    so it isn't redone each fight. A learned value beats the table, which also covers game modes with other XP
    rates (Leagues, Deadman).
- Settings: on/off, and the queued damage colour (global, per group, per bar).
- Build notes:
  - The bonus-XP table (`xp_multipliers.json`) ships empty for now, so until it is filled in, NPCs with bonus XP
    are slightly over-predicted on the first clean hit, then learned. Filling it needs a reliable data source.
  - Hitpoints XP comes in whole numbers, so a prediction can be 1 off.
  - Chinchompas, the Venator bow and the Dinh's bulwark special are skipped in multi-combat. Ancient burst and
    barrage aren't detected yet: their combined damage shows on the target until the hits land, then clears.
  - Leftover queued damage clears the tick after the last hitsplat, or after 10 ticks if nothing lands.

### 14. Show while nearby
A per-member option in custom groups. Members with it get a bar as soon as they are nearby, at full HP, and update
whenever anyone damages them. The game only sends health for NPCs someone has damaged, so an untouched NPC shows
as full. Example: the Archive Guardian's inert guardians. (Whether those share HP with the Archive Guardian is
still to be checked in-game.)

### 15. Bar shapes, colours and themes
Shape and colour are separate settings, so any shape works with any colour mode.
- **Shape:** Old School (current), Modern (rounded corners, soft shine), Slim (thin bar, text above or below),
  Segmented (the bar split into blocks, pairs with breakpoints).
- **Colour mode:** Solid (current), Gradient (green to yellow to red as HP drops).
- **Themes:** presets that set shape, colours, border and text shadow in one click.
  - Classic (the game's look), Dark (muted on near-black), Light (pale bar, dark text, no shadow), Blood (deep
    red gradient), Retro (Slim, bright colours, white 2px border), Ornate fantasy, and Sci-fi (violet to pink
    gradient, segmented).
  - The raid themes (CoX, ToB, ToA, Inferno, Colosseum) and Pixel retro were dropped after testing; Retro
    replaces Pixel retro. The themes still need more work: Classic is the only one liked so far.
- **Vertical layout:** a group setting. Bars stand upright side by side and fill from the bottom; works with any
  shape. Built last in this stage, since it changes frame layout and text placement.
- Build notes:
  - Applying a theme (a swatch in the sidebar) writes its values into the settings; they can be changed after.
  - Themes set: shape, colour mode, health, low health, missing health, border colour and width, queued damage,
    extra bar and text colour.
  - A vertical group is the horizontal layout turned a quarter left. Bars fill from the bottom; text reads
    upwards along the bar; "Above" text sits to the left of a bar and "Below" text to its right. Width is the
    bars' length and Normal bar height their thickness; New bars "Below / right" adds bars to the right. Align and
    Anchor work too: Left means the bottom.
  - The Boss + minions preset was removed (not useful in testing).

### 16. Party queued damage
Party members running the plugin share their own predicted hits, and everyone's bars show the total.
- Each predicted hit is tagged with the NPC's index, not its ID, so several NPCs with the same ID (crystals,
  identical minions) stay separate. The index is the same for everyone in the same world or instance.
- Only party members on the same world count.
- Builds on queued damage.
- **Colours:** your queued damage uses the queued damage colour. Party members get their own colour each (from a
  palette picked to stand out from the usual bar colours, kept for the session), or one shared **Party color**.
  RuneLite's Party plugin colours aren't used: reading them would lean on that plugin's internals.
- On the bar, your queued damage sits next to the missing health and party members' before it; together they
  never go past the health that's left.
- Settings: **Party queued damage** is a checkbox in each group's settings (and the Default group card).
  **Party damage** is a colour in the Colours section at every level: left at Default, each member gets their own
  colour; set, it's one colour for everyone. Queued damage is always shared with the party while in one; each
  group decides what it shows. Old "Party colors" settings are migrated (One color keeps its colour; Per member
  clears it).

### 17. Settings and UX polish
From [UX-REVIEW.md](UX-REVIEW.md); every finding there is built.
- **One home for visual settings:** the sidebar has a "Defaults for all bars" card, the Default group card, then
  custom groups. RuneLite's settings panel keeps behaviour only: two text notes at the top (where the sidebar is, and
  "works best with" Party on, Opponent Information off, the game's boss health bar on), then Preview and Preview
  while sidebar is open. Players (PvP) settings are in the Default group card. The notes are settings of type void, which RuneLite draws as a label only. The visual config keys are unchanged but hidden there.
- **Migration:** the old "Hide after" (ticks) becomes "Keep bars after combat for" (seconds), rounded, 1 to 60.
- **Per-group settings:** every group (and the Default group) has Keep bars for (seconds), Queued damage and Party
  queued damage. Opponents are kept for the longest time of any group; each group drops its own older bars,
  which don't fall back to the Default group. "Several bars" is now "Multi Opponent Information".
- **Style editor:** collapsible Style / Colours / Text / Breakpoints sections with "(n changed)" counts. Dropdowns
  list only real values, showing the inherited one until changed (no "Default" choice); ↺ resets a row. Changed rows are marked, with a reset per
  row and Reset all. Themes are clickable swatches.
- **Text position picker:** pick Name, HP, Lvl or *, then click one of nine spots on a drawn bar; Hide and Default
  buttons.
- **Preview:** a toggle in the sidebar header, and on automatically while the sidebar is open (setting). Frames
  are outlined and named, with a "Hold Alt to move or resize" hint until the first move or resize.
- **Plain labels:** "Show bars for", "New bars: Below / Above", "Normal bar height", "Hit marker (*)", "Show
  before fighting".
- **Safety nets:** member names suggest opponents seen recently, a tick shows members that matched in the last few
  minutes, removing a member with custom settings asks first, a one-time chat tip if Opponent Information is on,
  Duplicate group, and one-line summaries on collapsed cards.
- **Breakpoints:** the named list lives in the Default group card; bars and groups can still set their own.

- **Later polish (round 2):** "Extra bar" is called "Second boss bar" in the sidebar. Text shadow is a Text setting
  and breakpoint gap a Breakpoints setting, at every level; the global gap sits next to the breakpoints list in
  the Default group card. Dropdown and text rows put the label above a full-width control, and long labels or
  choices stack, so nothing is cut off. Colour swatches are drawn by hand so they always show the colour in use;
  unticking closes an open colour picker.
  The Defaults for all bars card has no "Default" choice in its dropdowns (there's no level above it); picking the
  factory value counts as unchanged.

### 18. Export, import and JSON editing
- **Export** copies every shared setting that isn't at its default, and all groups, to the clipboard as JSON.
- **Import** reads that JSON from the clipboard and, after a confirm, replaces the current setup. Settings left out
  go back to their defaults.
- **Edit JSON** opens the same JSON in a text box; Apply checks it and lists every problem without changing
  anything if it's wrong.
- Colours are written as "#AARRGGBB" (or "#RRGGBB") so they can be edited by hand.
- Not shared: Preview, frame positions on screen, learned XP bonuses, and "seen" hints.
- Clipboard only, so no file access is needed.

### 19. Nameplates and NPC lists (unreleased)
- **NPC lists** (`NpcFilter`): names, NPC IDs, `*` wildcards or `/regex/` (a regex takes its whole line, so it may
  contain commas). Case is ignored; a bad regex is listed under the box and skipped. Deny beats allow; an empty
  allow list allows all.
- **Default group lists:** "Only show bars for" and "Never show bars for" filter opponents not in a custom group.
  Custom groups already pick their own members, so the lists don't touch them.
- **Nameplates card:** off by default. Show on: opponents I'm fighting, NPCs that have been hit (the game has shown
  their health bar), or all attackable NPCs; then its own allow and deny lists, hide at full HP, hide when dead.
  Position: anchor (game's HP bar, above head, middle of body, feet), offset, width, height, stack on shared tiles.
  Style: its own Style / Colours / Text / Breakpoints, on top of a small preset (HP percentage and `*` above the
  bar), on top of Defaults for all bars.
- **Per group:** Nameplates Default / Always / Never in each group's Frame section. Always ignores Show on and the
  lists.
- **"Engaged"** is the existing `*` marker: NPCs you've hit. Nothing shows who an NPC is attacking (hub rule).
- **HP:** exact from the boss bar for the boss; else the game's overhead health bar as last seen, with RuneLite's
  known max HP. NPCs come from spawn and despawn events; nothing scans the scene.
- **Not done:** hiding the game's own overhead HP bar (no safe API). The HP bar anchor with a wide enough nameplate
  covers it.
- Export / Import / Edit JSON carry every nameplate and list setting, with the nameplate style as a
  `"nameplateStyle"` object.
- **Round 2:** a dying NPC's nameplate stays empty (it used to jump back to full and turn green); when it dies it
  fades out (default, with a fade time), hides at once, or stays at 0%. Show on me (exact HP). Hide the game's HP
  bars: swaps the game's StandardHealth sprites for invisible ones of the same size, only while nameplates are
  on, and removes only its own overrides. Groups get a Nameplate style section and a Show frame switch (off =
  nameplates-only group; its bars stay in the Default group). Nameplate text may run past the bar's ends.
- **Fitting text:** nameplates have Auto size (on by default): each grows to fit its inside text, never below the
  set size. Frames have two opt-in options, for the Default group and each group: Grow to fit text (the frame
  grows for drawing only, the saved size and dragging stay as set) and Shrink text to fit (text steps down in
  size, then shortens or hides as before).
- **Deaths and killing hits:** bars latch death like nameplates (a dying opponent never refills). The player's landed
  hits stay off the bar until the game's health bar changes (or 2 ticks), so a killing blow doesn't flicker back to the
  old HP between the queued damage clearing and the health bar updating (not for the boss bar, whose HP comes from
  the game's boss bar). The Default group and each group get When an opponent dies (Keep at 0%, the old behaviour
  and default; Fade out; Hide at once) and a fade time.
- **Queued attacks:** each XP drop is its own queued attack; hitsplats count against the oldest attack still to
  land, and only finished attacks are dropped (a tick after their last hitsplat). Before, all queued damage on an
  opponent shared one entry, so a fast weapon's next attack was dropped with the one before it. Safety timeout for
  a hit that never shows a hitsplat: 20 ticks (was 10).

### 20. Feature switches (unreleased)
- Four switches, shown in RuneLite's settings and the sidebar's Features card: Health bars (`showBars`),
  Replace the game's boss bar (`replaceBossBar`), Nameplates (`nameplates`, same key as before), Share queued
  damage with party (`shareQueuedDamage`). All on by default except nameplates.
- Bars off: frames draw nothing, the boss bar is handed back, and the Opponent Information tip and boss setting
  warning are skipped. Tracking keeps running for nameplates and sharing.
- Sharing off sends a final 0 for anything already sent, so members' bars clear, then sends nothing.

## Out of scope for v1 (maybe later)
- Animations: smooth drain, damage trail, hit flash, fade in and out
- DPS, fight timer, time-to-kill
- Sharing HP with friends or clan
- Importing and exporting groups to share setups

## Hub rules that shape this plan
- No attack counters, no next-attack prediction.
- **No showing which player an NPC is targeting** (boss focus). This affects the "attacking me" options (open
  question 1).
- No showing a PvP opponent's opponent, and no scouting PvP targets.

## Open questions
1. **"Attacking me" and the engaged marker vs. the boss focus rule.** In group content, a bar or marker that appears
   because a boss is targeting *you* tells you who the boss is focusing, and the hub rejects that. Proposal:
   - The **engaged marker** only means "you've hit it", never "it's attacking you".
   - **Track → Opponents attacking me** only applies to non-boss NPCs. For bosses (anything on the game's boss
     bar, or in a custom group) bars come from your own hits, or appear as soon as you're in the fight.
2. **Sidebar panel.** Is a sidebar panel for groups OK, or would you rather keep v1 to the normal settings panel
   with a fixed number of groups (for example, 3 group slots)? The sidebar is more flexible but more work.
