# Manual test plan

In-game checks for everything built so far. Run the dev client with `.\gradlew.bat run` and log in with the
[Jagex account steps](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

Tick each box as it passes. If something fails, write down what you did and what you saw next to it.

**Legend:** ★ = most important, (new) = built in the latest round and not tested yet.

## 0. Before you start

- [ ] Turn **Opponent Information** on, then start the plugin. One chat tip says both are on. (new)
- [ ] Log out and back in. The tip doesn't show again this session. (new)
- [ ] Turn Opponent Information off for the rest of the tests.
- [ ] Turn off the game's **boss health bar** setting. A chat warning says to turn it on. Turn it back on.
- [ ] RuneLite's settings for the plugin show the two notes, the four feature switches (Health bars, Replace the
      game's boss bar, Nameplates, Share queued damage with party), Preview and Preview while sidebar is open.
      Nothing about colours, text, sizes, keep time or players. (new) ★
- [ ] At the top of RuneLite's settings are two plain notes, wrapped to the panel width with no control next to
      them: where the sidebar is, and "Works best with" (Party plugin on, Opponent Information off, the game's
      boss health bar on). Nothing cut off. The panel's Reset button still works. (new)

## 1. Upgrading old settings (new)

Only testable on a profile that used the beta before this build.
- [ ] If you had changed "Hide after" (for example 8 ticks), the HP bars card's Keep bars for shows the
      matching seconds (8 ticks → 5 s). Untouched settings show 5 s.
- [ ] If you had Party colors set to One color, Party damage in Shared style > Colours is ticked with
      your colour; if Per member, it's at Default.
- [ ] Your old colours, text positions, sizes, width, height and breakpoints still apply (they moved to the
      sidebar but kept their values). ★
- [ ] Custom groups from before are all still there with their settings.

## 2. Sidebar layout (new)

- [ ] The sidebar shows, top to bottom: title, Preview, a help line, Export / Import / Edit JSON, Add group, then
      the **Shared style** card, the **HP bars** card, **NPC nameplates**, **Player nameplates**, then the **Groups** heading and groups. No Party card.
- [ ] Collapsed cards show a one-line summary: "Old School · Solid", "One bar · Horizontal",
      "3 members · Vertical · Modern" (and "· off" for a disabled group).
- [ ] Expanding and collapsing cards and sections is remembered while you edit.

## 3. Preview (new) ★

- [ ] Opening the sidebar turns on sample bars in every frame; closing it (switching to another sidebar panel)
      turns them off.
- [ ] Untick "Preview while sidebar is open" in RuneLite's settings: opening the sidebar no longer shows samples.
      The note next to Preview disappears.
- [ ] The **Preview** checkbox in the sidebar header keeps samples on with the sidebar closed. It stays in step
      with the Preview setting in RuneLite's settings, both ways.
- [ ] In Preview, every frame has a dashed outline and its name above it ("HP bars", or the group's name).
      Renaming a group updates its label.
- [ ] Until you first move or resize a frame, each frame shows "Hold Alt to move or resize" under it.
- [ ] Alt-drag a frame to move it: the hint disappears from all frames and doesn't come back after a restart.
- [ ] (Fresh profile) Alt-resize instead of moving also hides the hint.
- [ ] Check the label and hint aren't cut off at the top or bottom of the screen; note anything clipped.

## 4. Shared style (new) ★

- [ ] Sections: **Style**, **Colours**, **Text**. No Breakpoints section here.
- [ ] No style dropdown anywhere (here, groups, bars, nameplates) has a "Default" choice: each lists real values and
      shows what's in use. Picking the inherited value clears the gold marker; ↺ resets a row. (new)
- [ ] Change Shape to Modern: the row turns gold with a "•", a ↺ button appears, and the Style header reads
      "Style (1 changed)". Bars update right away.
- [ ] Press ↺: the row goes back to Default, the marker and count go away, bars go back.
- [ ] Colours: tick a colour's box: the colour picker opens; pick a colour, bars update. Untick: the swatch
      shows the default colour (with a diagonal line) and the bars go back right away, in Preview too. (new fix) ★
- [ ] Clicking a default swatch ticks the box and opens the picker. Unticking while the picker is open closes it.
- [ ] Reset all asks first; Yes puts every setting here back to factory defaults.
- [ ] Text shadow is in the Text section (Default / On / Off), at every level. (new)
- [ ] Breakpoint gap: in the HP bars card under the breakpoints list, and as "Gap" in each group's and
      bar's Breakpoints section. (new)
- [ ] Restart the client: changes are kept.

### Themes
- [ ] Style shows seven theme swatches: Classic, Dark, Light, Blood, Retro, Ornate, Sci-fi, each a mini bar in its
      colours (Retro drawn thin). Hover shows the full name. (new)
- [ ] Retro is Slim; Sci-fi is violet fading to pink; Light has dark text with no shadow. Note what you'd change.
- [ ] Text and labels across the sidebar aren't cut off with "...": dropdowns show their label above them, group
      buttons sit on their own line under the name, the picker's status line has its own line. Note any left. (new) ★
- [ ] Clicking one applies its shape, colour mode, colours and border; the changed counts go up. Colours can be
      tweaked after.
- [ ] Applying a theme to a group or a single bar only changes that group or bar.

## 5. Text position picker (new) ★

- [ ] The Text section shows chips **Name / HP / Lvl / \*** above a drawn bar with nine spots.
- [ ] Choose HP, click "Above right": HP moves above the bar on the right in game. The chip turns gold; Text
      shows "(1 changed)".
- [ ] Labels in the spots show where every field is now (inherited ones too); the chosen one is gold.
- [ ] Two fields in the same spot both show ("Name Lvl").
- [ ] **Hide** hides the chosen field; **Default** puts it back to the inherited position (greyed out when it is
      already Default). The line under the bar says e.g. "HP: Above right (default)".
- [ ] Put the hit marker (*) somewhere, hit an NPC: the * shows there.

## 6. HP bars card (new)

- [ ] Multi Opponent Information, Show bars for (Opponents I hit / Opponents attacking me / Both), Sort by, Max bars, Layout,
      New bars (Below / right, Above / left), Spacing, Width, Normal bar height all work and are kept after a
      restart.
- [ ] Keep bars for (s), Queued damage and Party queued damage are in the card and work for opponents not in a
      group. (new) ★
- [ ] Alt-resize the default frame: Width and Normal bar height in the card update while you drag, without the
      sidebar jumping.
- [ ] Players (PvP) in the card: Show players and Look up player HP, kept after a restart. (new)
- [ ] Breakpoints list: type `Hill Giant: 50` on its own line, fight a Hill Giant: the bar splits at 50%.

## 7. Custom groups ★

- [ ] Add group, name it, add members with **+ Add** and **+ Current** (after attacking something).
- [ ] Member name box: open its dropdown, it lists opponents you've fought recently, newest first. Picking one
      fills the name. Typing still works. (new)
- [ ] After fighting a member, a green ✓ shows next to it within a few seconds; a misspelled name never gets one.
      (new)
- [ ] Member rules: Name, Name contains, Any boss, Any other NPC, Any player. An exact name beats a rule; earlier
      groups win over later ones.
- [ ] Each group's Frame section has Keep bars for (s), Queued damage and Party queued damage. Set one group to 2 s
      and another to 20 s: each group's bars leave on their own time, and an expired bar doesn't jump to the
      HP bars card. Turning Queued damage off in one group hides it only there. (new) ★
- [ ] Width %, Height %, Anchor, Show before fighting each work.
- [ ] "Bar settings" for a member has the same Style / Colours / Text / Breakpoints sections; dropdowns show
      what the group gives it, e.g. Modern if the group is Modern, until changed. (new)
- [ ] A member with its own style says "Bar settings (styled)". (new)
- [ ] Removing a member with custom settings asks first; removing a plain one doesn't. (new)
- [ ] **⧉ Duplicate** makes "Name (copy)" right below, with the same members and style, and its own frame (moving
      one doesn't move the other). (new)
- [ ] Delete group asks first; its frame goes away.
- [ ] Disable a group with its checkbox: its opponents fall back to the HP bars card.
- [ ] Move groups and members up and down: order on screen follows.
- [ ] Per-bar breakpoints ("Split at %") override the Breakpoints list.

## 8. Export, import and JSON (new) ★

- [ ] **Export** says the settings are copied. Paste into a text editor: readable JSON with "format", "settings"
      (only changed settings) and "groups". Colours look like "#E6009236".
- [ ] Change some settings, then **Import** (with the exported text still on the clipboard): it asks to replace,
      then puts everything back as exported, groups included.
- [ ] Import with something else on the clipboard (e.g. a sentence): a clear "isn't valid / isn't exported
      settings" message, nothing changes.
- [ ] **Edit JSON**: change a colour and a shape name, Apply: bars update and the sidebar shows the new values.
- [ ] Edit JSON with a mistake (e.g. "shape": "ROUND", "maxBars": "lots"): a message lists both problems and says
      nothing changed; the editor reopens with your text.
- [ ] Remove a setting from the JSON and Apply: that setting goes back to its default.
- [ ] Share with a friend (or a second profile): their import gives the same look. Frame positions on screen aren't
      shared (expected).

## 9. Bars and HP (regression)

- [ ] One bar by default, looks like Opponent Information. ★
- [ ] Multi opponent information: one per opponent, max bars respected, sort orders work, bars leave after the Keep bars time.
- [ ] Boss: the game's boss bar is hidden and ours shows exact HP. Bosses with a second bar (shield or charge) show
      it, at the Second boss bar height. ★
- [ ] HP text stays centred on the whole bar when the second boss bar shows.
- [ ] Long names shorten with "…" instead of disappearing; name and HP sizes and fonts (game fonts and a custom
      installed font) work.
- [ ] NPCs without known max HP show a percentage.

## 10. Styles and layout (regression)

- [ ] Shapes: Old School, Modern, Slim, Segmented. Colour modes: Solid, Gradient (shifts towards Low health as HP
      drops).
- [ ] Vertical layout in a group: bars stand side by side and fill from the bottom; Width is length, Normal bar
      height is thickness; New bars Above / left fills from the right.
- [ ] Vertical text (new) ★: Inside name and HP read upwards along each bar and fit a normal thickness. Above text
      sits to the left of a bar, Below text to its right, and the frame makes room for it. Long names shorten
      with "…".
- [ ] Vertical Align / Anchor (new): Left puts shorter bars at the bottom, Right at the top.
- [ ] Switch a group between Horizontal and Vertical: the frame turns without jumping to a strange size, and
      Alt-resizing a vertical frame changes length (height) and thickness (width) as expected.

## 11. Queued damage (regression)

- [ ] Hit something: the queued part shows in the queued colour before the hitsplat, and goes when it lands. ★
- [ ] Multi-hit specs (e.g. dragon claws) show the total and clear after the last hitsplat.
- [ ] AoE weapons (chinchompas, Venator bow, Dinh's spec in multi) don't show queued damage.
- [ ] On an NPC with bonus XP, queued damage is too high at first and gets right after a few big hits (learning).
- [ ] Turning Queued damage off for a group hides it on that group's bars only.

## 12. Party (regression; needs two accounts in a RuneLite party, same world)

- [ ] With Party damage at Default (Colours section), each member's queued damage shows in their own colour.
      Setting Party damage to a colour (globally, for a group or a bar) uses that one colour there. (new)
- [ ] Several NPCs with the same name keep their queued damage separate.
- [ ] Turning Party queued damage off for a group hides party damage on that group's bars; your own queued damage
      is still shared with the party. (new)

## 13. Show before fighting, PvP (regression)

- [ ] A member with Show before fighting gets a full bar as soon as it's nearby (e.g. inactive guardians).
- [ ] PvP: player bars where you can attack players; Look up player HP (HP bars card) shows exact HP when
      on. (Optional; skipped
      so far.)

## 14. Hub rules (check by looking)

- [ ] Nothing shows who an NPC is attacking other than you (no NPC focus info).
- [ ] Nothing shows a player's opponent, or counts or summaries of players.
- [ ] No attack timers, prayer hints or predictions.

## 15. Shutting down

- [ ] Turn the plugin off: all frames vanish, the game's boss bar comes back, the sidebar icon goes.
- [ ] Turn it back on: everything returns as it was.
- [ ] Hop worlds and log out / in: no stale bars or queued damage.

## 16. NPC lists and nameplates (new, unreleased) ★

NPC lists accept names, NPC IDs, `*` wildcards (`Vasa*`) and `/regex/`, one per line or comma separated.

### HP bars lists
- [ ] HP bars card > Which opponents: type `Goblin` in **Never show bars for**, fight a goblin: no bar. Other
      NPCs still get bars.
- [ ] Type `*Giant` in **Only show bars for**: only giants get bars in the HP bars card. A custom group's members
      still show in their own frame.
- [ ] Type an NPC ID (from an NPC ID plugin or the wiki): that NPC matches.
- [ ] Type `/(unclosed/`: a red line under the box says it isn't a valid regex; the rest of the list still works.
- [ ] Clear both boxes: everything shows again.

### Nameplates
- [ ] NPC nameplates card (after HP bars): collapsed it says "Off". Tick **Show nameplates**:
      it says "On · Opponents I'm fighting".
- [ ] With the sidebar open (Preview), a sample nameplate shows over your character; changing style, size and
      anchor updates it right away.
- [ ] Attack an NPC: a nameplate appears on it at the game's HP bar, with the HP % and `*` above it.
      Kill it: the bar empties (never turns green) and fades out over the Fade time. (new fix)
- [ ] When an NPC dies: Hide at once removes it straight away; Keep at 0% keeps an empty bar until the NPC
      disappears. Fade time changes how long the fade takes. (new)
- [ ] Long text above a narrow nameplate (show the name and HP together): it runs past the bar's ends, centred,
      instead of being cut or hidden. Inside text on a thin bar still shows. (new)
- [ ] **Show on me**: a nameplate over your character with your exact HP; it drops when you take damage and
      replaces the Preview sample. (new)
- [ ] **Hide the game's HP bars** (on by default; acts only while nameplates are on): the game's overhead HP bars vanish over NPCs, players and you;
      only ours show. Untick it, or turn nameplates off: the game's bars come back right away. With Interface
      Styles' health bar option on too, note what happens. Note any special HP bar (a boss) that still shows. (new)
- [ ] Show on **NPCs that have been hit**: NPCs other players are fighting get nameplates once their health bar has
      shown. **All attackable NPCs**: every NPC with an Attack option, full HP ones included; pets and bankers don't.
- [ ] Hide at full HP: undamaged NPCs lose their nameplate.
- [ ] Anchor Above head / Middle of body / Feet, and Offset: the nameplate moves as expected, on small and large
      NPCs. Note anything that looks off, especially the Game's HP bar position.
- [ ] Width wide enough and Game's HP bar anchor: the game's own HP bar is covered. Note the width that does it.
- [ ] Several NPCs on one tile (e.g. a stack of goblins): with Stack on, nameplates sit above each other; off,
      they overlap.
- [ ] Only show for / Never show for on the card filter nameplates the same way as the HP bars card lists.
- [ ] Style section: change shape, colours, text positions (show the name, the level), HP format: nameplates
      follow. Dropdowns start on the preset (e.g. HP Above centre).
- [ ] A boss with the game's boss bar shows exact HP on its nameplate.
- [ ] Queued damage shows on nameplates of NPCs you hit.
- [ ] Group > **Nameplate style for this group**: give a group bigger red nameplates; only its NPCs change. (new)
- [ ] Group > Frame > **Show frame** off: the group's frame (and its Preview sample) disappears, its NPCs' bars show
      in the HP bars card, and its nameplate style still applies. The collapsed card says "nameplates only". (new)
- [ ] Group > Frame > Nameplates: **Always** shows nameplates for that group's NPCs even when Show on or the lists
      leave them out; **Never** hides them.
- [ ] Export, change nameplate settings, Import: everything comes back, including the style.
- [ ] Hop worlds: no nameplates left on NPCs from the old world. Performance stays smooth with All attackable NPCs in
      a busy area.

## 17. Turning parts off (new, unreleased) ★

The four switches are in RuneLite's settings and in the sidebar's **Features** card (top). Each change shows in
the other place.
- [ ] Features card collapsed shows what's on, e.g. "Bars + boss bar · Party sharing".
- [ ] **Health bars** off: every frame disappears, Preview included, and the game's boss bar comes back. Turn
      Opponent Information on: no "both are on" chat tip. Nameplates still work.
- [ ] **Replace the game's boss bar** off (bars on): the game's boss bar shows, and our bars still show the boss with
      exact HP. Turning it back on hides the game's bar again.
- [ ] **Nameplates** off: no nameplates. The switch matches the Show nameplates box in the NPC nameplates card.
- [ ] **Share queued damage with party** off (two accounts in a party): the other account stops seeing your queued
      damage, and any shown clears straight away. Your own bars still show it. On again: sharing resumes.
- [ ] Everything off except sharing: nothing is drawn, the game's boss bar is normal, and your party still sees your
      queued damage.
- [ ] Export / Import carries the switches.

## 18. Fitting text (new, unreleased)

- [ ] NPC nameplates card > Position > **Auto size** (on by default): put Name and HP inside a thin, narrow nameplate.
      The nameplate grows wider and taller to fit them; nothing shows "..." or disappears. Untick it: the set
      Width and Height are used again, and inside text that doesn't fit is hidden.
- [ ] HP bars card > **Grow to fit text**: make the frame narrow and short, then fight something with a long
      name. The frame grows until the name and HP fit, then goes back to its set size when that bar leaves.
      Alt-dragging still changes the set size. Note if the jumping size is annoying in a real fight.
- [ ] **Shrink text to fit**: with a narrow frame, long text gets smaller instead of shortening with "...". It only
      shortens or hides once even the smallest size doesn't fit. Try it with a game font and an installed font.
- [ ] Both options in a custom group's Frame section work for that group only.
- [ ] Export / Import carries the three options.

## 19. Deaths and killing hits (new, unreleased) ★

- [ ] Kill an NPC with a hit that has queued damage showing (bar and nameplate): the queued part turns into missing
      health without the bar flickering back up to its old HP first. Try melee, ranged and magic (hitsplats land
      later), and a multi-hit special. (new fix)
- [ ] A small hit that doesn't move the game's health bar: the bar drops by the hit, and doesn't jump back up a moment
      later by more than a sliver. Note it if it does.
- [ ] HP bars card > **When an opponent dies**: Keep at 0% (default) keeps the empty bar until Keep bars for
      ends; Fade out fades it over Fade time and the bars below move up after; Hide at once removes it straight
      away. (new)
- [ ] The same settings in a custom group's Frame section apply to that group only. (new)
- [ ] A dead opponent's bar never turns green or refills, in any mode. (new fix)
- [ ] Attack a fresh NPC from range (bow or spell), with Show on set to **NPCs that have been hit** and with
      **Hide at full HP** on: the nameplate appears as the attack starts, with the queued damage, not when the
      projectile lands. (new fix)
- [ ] Fast weapons (blowpipe, Tumeken's shadow, darts): each attack's queued damage stays on the bar until its own
      hitsplat lands, even while the attack before it is landing. It never disappears early, then lands. (new fix)

## 20. Queued damage as text (new, unreleased) ★

- [ ] In the Shared style card's Text section, pick the **-Q** chip and click a spot (e.g. inside right). Attack: a
  `-25` style number appears there while damage is queued and disappears when the hitsplat lands.
- [ ] **Queued text**: Mine shows only yours; Party only party members'; Combined total adds them; Separate shows
  `-25 -12` one number per player.
- [ ] **Queued colours**: Damage colours draws your number in the Queued damage colour and party numbers in the Party
  damage colour (or each member's own); Same as text uses the Text colour.
- [ ] Turning a group's Queued damage or Party queued damage off removes those numbers from the text too.
- [ ] The text follows HP size, font and shadow. On a crowded bar it's the first text dropped. With Shrink text to
  fit / Auto size on, the bar or nameplate makes room for it.
- [ ] Set it on the NPC nameplates card, a group, and a single bar: each level's choice wins over the one above; ↺ resets.
- [ ] Export, then import: the queued text position, mode and colours come back.

## 21. Your own game HP bar, hover and stacking (new, unreleased) ★

- [ ] Nameplates on, Hide the game's HP bars on, Show on me off, **Keep my game HP bar** on: take damage. The game-style
  bar appears over you when the game would show it and disappears after the usual delay. Check it sits where the game
  puts it (tell me if it's a pixel or two off) and the fill matches your HP.
- [ ] Turn Show on me on: the copy goes away and your nameplate shows instead. Turn Keep my game HP bar off: no bar on you.
- [ ] **Keep other players' game HP bars** (now on by default): other players' bars show when they're hit (e.g. in a team fight or by
  NPCs). Off: hidden.
- [ ] **Also show on hover** on, Show on set to Opponents: hover an attackable NPC you haven't hit. Its nameplate shows,
  even at full HP, and goes away when the mouse moves off. Non-attackable NPCs, NPCs on the Never list, and NPCs in a
  group set to Never don't show. With the right-click menu open, hover doesn't change.
- [ ] **Stacking:** with several NPCs on one tile (e.g. stacked chickens or a multi-combat pile), the nameplates keep the
  same order and don't swap when NPCs spawn or die. The hovered NPC's nameplate moves to the bottom of its stack, nearest
  the NPC, and is drawn on top.

## 22. My nameplate (new, unreleased) ★

The **Player nameplates** card has Show on me, Show, Keep my game HP bar and Style.

- [ ] Show on me on, **Show: In combat** (default): your nameplate appears when you're hit and goes away when the game
  would drop your HP bar, a few seconds after combat. It no longer stays up out of combat.
- [ ] **Show: Below full HP**: it stays until you've healed to full. **Always**: it never goes away.
- [ ] Hide at full HP (above, for NPCs) no longer affects your nameplate.
- [ ] **Style for my nameplate**: change a colour, text position or size. Only your nameplate changes; NPC nameplates
  don't. Changes on the main nameplate Style carry through to yours unless you've set that value on yours. ↺ resets.
- [ ] With Preview on, your nameplate shows even out of combat so you can style it.
- [ ] Export, then import: your nameplate's Show setting and style come back.

## 23. Side panel layout (new, unreleased)

- [ ] Card order: Features, Shared style, HP bars, NPC nameplates, Player nameplates, then a **Groups** heading with a line
  explaining groups, then the groups (or "No groups yet").
- [ ] Turn Health bars off in Features: the collapsed HP bars card says "Off". Turn Nameplates off: NPC nameplates says
  "Off" and My nameplate says "Off (nameplates are off)". With Show on me off, My nameplate says "Off".
- [ ] NPC nameplates: settings first, then Position, Game HP bars, and a collapsed **Style**. My nameplate: its Style is
  collapsed too. Open/closed state survives switching cards.
- [ ] A group's Nameplates choice reads "Same as NPC nameplates card". No text anywhere still says "Default group",
  "Defaults for all bars" or "Nameplates card".
- [ ] In Preview, the default frame's label reads "HP bars".

## 24. Which settings follow Shared style (new, unreleased)

- [ ] Every style editor starts with a line: "Nothing set here: everything follows …" or "N settings set here (marked •).
  These don't follow …; the rest do." It names the level above: built-in defaults (Shared style), Shared style and the
  nameplate defaults (NPC nameplates), the NPC nameplates style (My nameplate, a group's nameplate style), Shared style
  (a group's bar style), this group's style (a member).
- [ ] Collapsed style sections show the count, e.g. "Style (12 set here)".
- [ ] NPC nameplates explains the built-in nameplate changes (name and level hidden, HP % above, size 12, border 1).
- [ ] The theme label says applying one sets shape, colours and border here.
- [ ] Your My nameplate style should show about 12 set here (from the theme you applied). Press Reset all: the count goes to
  nothing, and changing Shape in Shared style now changes your nameplate too.

## 25. Separate nameplate switches and stricter Show on (new, unreleased) ★

- [ ] Features has separate **NPC nameplates** and **My nameplate** switches. Turn NPC nameplates off with My nameplate
  on: your nameplate still shows (by its Show setting) and NPCs get none. The reverse works too.
- [ ] With NPC nameplates off, the game's HP bars are no longer hidden (that setting belongs to NPC nameplates).
- [ ] NPC nameplates > Show on now defaults to **Fighting me**: walk into an area with aggressive NPCs. Ones walking over
  to you don't get a nameplate until they attack you (an attack animation, hit or miss) or you attack them.
- [ ] **My target only**: only the NPC you're attacking has a nameplate; it moves when you switch targets.
- [ ] **Fighting or coming for me**: the old behaviour, aggressive NPCs show as soon as they head for you.
- [ ] Bosses on the boss bar still get a nameplate in Fighting me and Fighting or coming for me.

## 26. My nameplate position and size (new, unreleased)

- [ ] My nameplate > Position and size: with **Own position and size** off, your nameplate uses the NPC nameplates
  card's anchor, offset, width, height and auto size.
- [ ] Turn it on and change Width, Height, Offset and Anchor: only your nameplate changes; NPC nameplates stay put.
- [ ] Auto size on/off works for your nameplate on its own.
- [ ] Export, then import: these come back.

## 27. Only My nameplate on (new, unreleased) ★

- [ ] Features: NPC nameplates off, My nameplate on, Hide the game's HP bars on (NPC nameplates card). Fight something:
  your own nameplate shows over you, with no game HP bar under it.
- [ ] The NPC you fight shows a game-style HP bar (a copy of the game's), at the right size and place, filling like the
  game's. Try a small NPC and a big one (e.g. a boss with a wide bar): tell me if any bar is the wrong width.
- [ ] Other players being hit also keep a game-style bar.
- [ ] Turn My nameplate off too: the game's real bars come back everywhere.
- [ ] Turn NPC nameplates back on: NPCs get nameplates again, and only the usual copies (yours when Show on me is off,
  other players unless Keep other players' game HP bars is off) are drawn.

## 28. Player nameplates (new, unreleased) ★

The My nameplate card is now **Player nameplates**, with **Me** and **Other players** sections. Features has a
**Player nameplates** switch (on by default) next to NPC nameplates.

- [ ] Me works as before: Show on me, Show, Keep my game HP bar, Style for me.
- [ ] Other players > **Show for: Party members**: in a RuneLite party, party members who get hit show a nameplate
  (percentage only, no combat level) while the game shows their bar. Non-members don't.
- [ ] **All players**: in a normal area, any player who gets hit shows a nameplate. In the Wilderness / a PvP world /
  LMS, only party members do.
- [ ] A player with a nameplate doesn't also get a copy of the game's bar; players without one keep the copy (Keep other
  players' game HP bars, now in this card).
- [ ] **Style for other players** changes only their nameplates. Position and size apply to yours and theirs.
- [ ] Turn **Player nameplates** off in Features: no nameplate on you or others; NPC nameplates unaffected.
- [ ] Export, then import: Show for and the other players' style come back.

## 29. Game HP bars on other NPCs

1. Turn on NPC nameplates and "Hide the game's HP bars". Leave "Keep game HP bars on other NPCs" ticked (the default).
2. Fight an NPC next to another player fighting their own. Yours gets a nameplate; theirs shows the game's normal bar, the right width.
3. When your NPC dies, it shows no game bar copy (only the nameplate's death behaviour).
4. Untick the setting: the other player's NPC shows no bar at all.
5. Turn NPC nameplates off: every NPC shows the game's bar, whatever the setting.

## 30. Keep clear of overhead icons

1. NPC nameplates on, anchored to the game's HP bar, with HP text above the bar (the default style). Fight an NPC that
   shows a protection prayer icon (for example a demonic gorilla) or use one of your own with My nameplate on.
2. The nameplate's text doesn't cover the icon: the nameplate sits a little lower (or above the icons if that's the
   smaller move).
3. Turn a protection prayer on and off on yourself: your nameplate moves clear, then back.
4. Skulled with a prayer on (two icons): still clear.
5. Untick **Keep clear of overhead icons** (NPC nameplates or Player nameplates card): nameplates stay put again.
6. Feet or Middle of body anchors don't move.

## 31. Show what my party is fighting

1. Join a RuneLite party with someone near you. They don't need this plugin.
2. In the HP bars card, tick **Show what my party is fighting** (off by default) and turn on Multi Opponent Information.
3. They attack an NPC you aren't fighting: it gets a bar once its health shows. It stays while they keep fighting and
   goes after Keep bars for.
4. With "Show bars for" set to Opponents I hit or Opponents attacking me, their NPC still gets a bar.
5. NPC nameplates on "Fighting me": their NPC does not get a nameplate just because they're fighting it.
6. Untick the option: no new bars for their fights.
7. In PvP areas, party members' player opponents never get bars from this.
8. Party queued damage (a member running this plugin with sharing on): their damage shows on your bar in their colour.

## 32. HP bars style

1. Open the HP bars card: it ends with a collapsible **Style** ("N settings set here" once changed).
2. Change the health colour there: HP bars change; NPC and player nameplates don't.
3. Change the health colour in Shared style: HP bars keep the HP bars colour; nameplates without their own colour change.
4. A custom group's "Style for all bars in this group" starts from the HP bars style (says so in its inherit note), and
   its bars follow HP bars style changes it doesn't set itself.
5. Reset all in the HP bars Style: bars follow Shared style again.
6. Export, then import: the HP bars style comes back. Importing a file without one clears it.

## 33. No queued damage for area attacks

1. In a multi-combat area, burst or barrage a group of NPCs (cast manually and autocast): no queued damage shows on
   your target, and nothing is shared with the party. Hitsplats and HP still update.
2. Rush or blitz (single-target) in multi: queued damage shows as normal.
3. Burst or barrage in a single-combat area: queued damage shows (only one target can be hit).
4. Chinchompas, Venator bow, obligator on either Thrust style: none in multi. Obligator on Smash: queued damage shows.
5. Scythe of vitur on small NPCs in multi: none. On a big NPC (such as a ToB boss): queued damage shows.
6. Dragon 2h sword or Dinh's bulwark special attack in multi: none.

## 34. Theatre of Blood boss bar

1. With "Replace the game's boss bar" on, the Theatre's own boss health bar at the top never shows in a boss room:
   not on entering, not before you hit the boss, not between phases (such as Bloat walking), not after the kill.
2. Your HP bar shows the boss once you fight it.
3. Nylocas waves: the wave progress bar is never hidden.
4. Turn off "Replace the game's boss bar" or HP bars: the Theatre's bar comes straight back.
5. Leaving the Theatre, then coming back: its bar works as normal.

## 35. Raid HP scaling

1. Theatre of Blood, normal or hard mode, in a team of 1-3: a boss's max HP on your bar is 75% of its full HP (Maiden
   2625 instead of 3500); in a team of 4, 87.5% (Maiden 3062). In a team of 5, full HP.
2. ToB boss current HP follows the Theatre's HUD percentage closely (it matches the HUD to a tenth of a percent).
3. Entry mode ToB (every NPC, since all of their HP scales with the team in an unpublished way): bars show a
   percentage, the boss's from the Theatre's HUD. Queued damage isn't drawn on these bars (the number still shows as
   text, if Queued text is on).
4. ToB non-boss NPCs (crabs, nylos): unchanged.
5. Chambers of Xeric: bosses on the game's boss bar show exact HP; other NPCs show a percentage (no made-up max
   HP), in bars and nameplates, with no queued damage drawn. Tombs of Amascut and Fractured Archive: NPCs that scale
   (baboons, scarabs, Akkha's shadows, obelisk, Archive bosses) show a max HP worked out from party size, raid level
   and path level.
6. Outside raids: HP numbers as before.

## 36. God Wars bosses

1. Fight Commander Zilyana, K'ril Tsutsaroth, Kree'arra, General Graardor or Nex with Multi Opponent Information on:
   the boss's bar comes first, ahead of its bodyguards, whatever the sort order.
2. With Multi Opponent Information off (one bar), the boss's bar wins over a bodyguard.
3. A group member set to "Any boss" picks up the general (bar and nameplate style).
4. The general attacking you doesn't give it a bar or keep its bar alive on its own (bosses never show focus); hitting
   it does. "Show bars for: Opponents attacking me" still shows it, as a boss.
5. Bodyguards behave as before.

## 37. Queued damage accuracy

Compare the queued number with the hitsplat that lands (Customizable XP Drops' predicted hit, if installed, should agree):

1. Monsters with bonus XP: Commander Zilyana, Kree'arra, Graardor, K'ril, Nex, Vorkath, DT2 bosses (and Awakened
   Leviathan and Vardorvis), slayer bosses. Queued damage matches the hit, from the first hit (nothing to learn).
2. Theatre of Blood, each mode and team size: Bloat, Nylocas Vasilias, Sotetseg and Verzik phases match.
3. Chambers of Xeric, normal and challenge mode, different team sizes: Tekton, vanguards, Vasa, mystics etc. match
   (assumes a max-combat team; small errors with low-level members are expected). Olm hands and head match.
4. Tombs of Amascut at different raid levels and path levels: Akkha, Ba-Ba, Kephri, Zebak, scarabs, baboons match,
   and their bars' max HP is right (check against the wiki's HP calculator).
5. Fractured Archive and the Doom of Mokhaiotl (deeper levels): match.
6. PvP or a duel: queued damage on a high-level player matches the hit (they give up to 12.5% bonus XP).
7. A monster the wiki data doesn't cover: the plugin still learns its bonus XP after a few hits.

## 38. Instant HP updates

1. Hit an NPC with known HP: the bar and nameplate HP drop as your hitsplat appears, not a moment later.
2. A party member, another player, a thrall or recoil hits the same NPC: the bar drops with their hitsplat too.
3. An NPC heals (e.g. a heal hitsplat): the bar goes up with it, never past max HP.
4. Small hits that don't move the game's own health bar: the bar may step back after about a second (expected; the
   game's bar is then the truth again).
5. Theatre of Blood boss: HP still follows the Theatre's HUD and doesn't double count hits.
6. NPCs whose max HP is unknown (percentage bars): unchanged; they still follow the game's health bar.
