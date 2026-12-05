# Better Opponent Information: v1 product plan

Status: **Version 1: Beta** (1.0.0-beta). All of v1 is built; in-game testing is ongoing.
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
- A **Boss + minions** button adds two ready-made groups: "Bosses" (Any boss) and "Minions" (Any other NPC).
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

## Out of scope for v1 (maybe later)
- Players and PvP: player health bars, hiscore HP lookup
- Animations: smooth drain, damage trail, hit flash, fade in and out
- Extra styles (Modern and so on)
- DPS, fight timer, time-to-kill
- Sharing HP with friends or clan
- Bars drawn above opponents in the game world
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
