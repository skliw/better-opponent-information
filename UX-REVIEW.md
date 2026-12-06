# UX review: settings and overall feel

> **Status:** all ten findings and the smaller polish items are built (see PLAN.md section 17), plus settings
> export / import / JSON editing. Not built: "Copy style from..." for bars (Duplicate group covers most of it) and
> the RuneLite settings section order (those sections are now in the sidebar). Awaiting in-game testing.

A review of the plugin's settings and setup, from a product design point of view, before the polish pass.
Findings are ranked by how much they would help.

## What works well

- **The first run is right.** A new user gets one bar that looks like Opponent Information, with nothing to set up.
- **The three-level model is sound:** global settings → group → bar. Every setting can say "Default".
- **Real-world helpers:** "+ Current", Preview, and text that shortens instead of vanishing all remove guesswork.

## Main problems

### 1. Settings live in two places with different rules (biggest issue)
The default group, look and text are in RuneLite's settings panel. Custom groups are in the sidebar. The two panels
look different, use different words and work differently. Users have to learn that the default group is "a group"
even though it isn't edited like one.

**Recommendation:** make the sidebar the one home for everything visual.
- Show the **default group as the first card** in the sidebar, which can't be deleted or renamed, with the same
  Frame and Appearance sections as custom groups.
- Show the **global look** as a "Defaults for all bars" card at the top.
- Keep RuneLite's settings panel for things that aren't per-group: Preview, Hide after, Queued damage, Players,
  Party, and a line saying "Groups and styles are in the sidebar (icon)".

### 2. The overrides editor is a wall of 25 rows
Every bar and group shows the same long list: theme, shape, colours, positions, sizes, font, breakpoints. Most rows
say "Default", so it's hard to see what this bar actually changes.

**Recommendation:**
- Split it into collapsible sub-sections: **Style** (theme, shape, colour mode), **Colours**, **Text**,
  **Breakpoints**. Open only the ones the user touches.
- Show the inherited value in the "Default" choice, for example "Default (Inside left)", so users know what they get.
- Mark changed rows (a dot or bold label) and add a **Reset** per row and a **Reset all** per bar.
- Show a count on collapsed sections, for example "Text (2 changed)".

### 3. Text positions are four dropdowns of ten options
Placing name, level, marker and HP means opening four menus and picturing nine anchors.

**Recommendation:** a small visual picker in the sidebar: a drawn bar with a 3×3 grid of spots. Click a field chip
(Name, HP, Level, *) and then a spot. One control replaces four, and the result is visible.

### 4. Preview is hidden and global
Preview is a checkbox in RuneLite's settings, far from the sidebar where groups are edited. Users editing a group
don't see what they change until they find it.

**Recommendation:**
- A **Preview** toggle in the sidebar header.
- Turn Preview on automatically while the sidebar is open, and off when it's closed (with a setting to keep it).
- In Preview, outline frames and label them with their group name, so users know which frame is which.

### 5. Resizing and moving aren't discoverable
Frames move and resize with Alt-drag, which is a RuneLite habit that new users don't know.

**Recommendation:** in Preview, show a one-line hint on the frame ("Hold Alt to move or resize") until the first
drag.

### 6. Words that need decoding
"Track", "Engaged marker", "Grow: Down / right", "Bar height" (meaning 100% height), "Hide after (ticks)",
"Show nearby".

**Recommendation:** plain labels with units, for example:
- "Show bars for: opponents I hit / opponents attacking me / both"
- "Hit marker (*)"
- "New bars appear: below / above"
- "Normal bar height (px)"
- "Keep bars after combat for (seconds)", converted to ticks under the hood
- "Show before fighting"

### 7. Name members fail silently
A typo in a member name ("Vasa Nistiro") never matches and nothing says so.

**Recommendation:**
- Autocomplete member names from opponents seen this session.
- Show a small "matched recently" tick next to members that matched in the last fight.

### 8. Two breakpoint lists
There's a global "Name: 75, 50, 25" list in settings and a per-bar breakpoints field in the sidebar.

**Recommendation:** one place. Per-bar breakpoints in the sidebar; the global list becomes "Breakpoints for
opponents not in a group", or moves into the default group card.

### 9. Themes are a dropdown that resets itself
"Apply theme" works, but a dropdown that snaps back is unusual.

**Recommendation:** in the sidebar, show themes as small swatch previews (a mini bar for each) that you click to
apply. In RuneLite's settings panel, keep the dropdown as is.

### 10. Opponent Information conflicts
Users who forget to turn off Opponent Information get two overlays.

**Recommendation:** detect it on startup and post a one-time chat tip, like the boss bar setting warning.

## Smaller polish

- Group cards: show a one-line summary when collapsed, for example "3 members · vertical · Modern".
- "+ Add" member could open with the name field focused.
- Confirm before deleting a member that has custom settings.
- A "Duplicate group" button, and "Copy style from…" for bars.
- Order RuneLite settings sections by how often they're used: Default group, Bar, Text, then Players, Party,
  Breakpoints (closed).
- Group Bar section items as: Theme → Shape → Colour mode → colours → border → extra bar → queued damage.

## How I'd validate it

Five short sessions with players new to the plugin, each doing the same tasks without help:
1. Make HP show above the bar.
2. Make a Vasa group with the crystal under Vasa, at half width, on the left.
3. Switch to a raid theme, then make only the boss bar Modern.
4. Move and resize a frame.

Time on task and where people hesitate will show which of the above matters most. Re-test after the polish.
