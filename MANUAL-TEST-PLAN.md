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
- [ ] RuneLite's settings for the plugin only show the two notes, Preview and Preview while sidebar is open.
      Nothing about colours, text, sizes, queued damage, keep time, party or players. (new) ★
- [ ] At the top of RuneLite's settings are two plain notes, wrapped to the panel width with no control next to
      them: where the sidebar is, and "Works best with" (Party plugin on, Opponent Information off, the game's
      boss health bar on). Nothing cut off. The panel's Reset button still works. (new)

## 1. Upgrading old settings (new)

Only testable on a profile that used the beta before this build.
- [ ] If you had changed "Hide after" (for example 8 ticks), the Default group card's Keep bars for shows the
      matching seconds (8 ticks → 5 s). Untouched settings show 5 s.
- [ ] If you had Party colors set to One color, Party damage in Defaults for all bars > Colours is ticked with
      your colour; if Per member, it's at Default.
- [ ] Your old colours, text positions, sizes, width, height and breakpoints still apply (they moved to the
      sidebar but kept their values). ★
- [ ] Custom groups from before are all still there with their settings.

## 2. Sidebar layout (new)

- [ ] The sidebar shows, top to bottom: title, Preview, a help line, Export / Import / Edit JSON, Add group, then
      the **Defaults for all bars** card, the **Default group** card, then custom groups. No Party card.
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
- [ ] In Preview, every frame has a dashed outline and its name above it ("Default group", or the group's name).
      Renaming a group updates its label.
- [ ] Until you first move or resize a frame, each frame shows "Hold Alt to move or resize" under it.
- [ ] Alt-drag a frame to move it: the hint disappears from all frames and doesn't come back after a restart.
- [ ] (Fresh profile) Alt-resize instead of moving also hides the hint.
- [ ] Check the label and hint aren't cut off at the top or bottom of the screen; note anything clipped.

## 4. Defaults for all bars (new) ★

- [ ] Sections: **Style**, **Colours**, **Text**. No Breakpoints section here.
- [ ] Dropdowns here have no "Default" choice, just the real values, showing what's in use. Picking the factory
      value clears the gold marker. Group and bar dropdowns still start with "Default (…)". (new)
- [ ] Change Shape to Modern: the row turns gold with a "•", a ↺ button appears, and the Style header reads
      "Style (1 changed)". Bars update right away.
- [ ] Press ↺: the row goes back to Default, the marker and count go away, bars go back.
- [ ] Colours: tick a colour's box: the colour picker opens; pick a colour, bars update. Untick: the swatch
      shows the default colour (with a diagonal line) and the bars go back right away, in Preview too. (new fix) ★
- [ ] Clicking a default swatch ticks the box and opens the picker. Unticking while the picker is open closes it.
- [ ] Reset all asks first; Yes puts every setting here back to factory defaults.
- [ ] Text shadow is in the Text section (Default / On / Off), at every level. (new)
- [ ] Breakpoint gap: in the Default group card under the breakpoints list, and as "Gap" in each group's and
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

## 6. Default group card (new)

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
      Default group. Turning Queued damage off in one group hides it only there. (new) ★
- [ ] Width %, Height %, Anchor, Show before fighting each work.
- [ ] "Bar settings" for a member has the same Style / Colours / Text / Breakpoints sections; Default choices show
      what the group gives it, e.g. "Default (Modern)" if the group is Modern. (new)
- [ ] A member with its own style says "Bar settings (styled)". (new)
- [ ] Removing a member with custom settings asks first; removing a plain one doesn't. (new)
- [ ] **⧉ Duplicate** makes "Name (copy)" right below, with the same members and style, and its own frame (moving
      one doesn't move the other). (new)
- [ ] Delete group asks first; its frame goes away.
- [ ] Disable a group with its checkbox: its opponents fall back to the Default group.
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
- [ ] PvP: player bars where you can attack players; Look up player HP (Default group card) shows exact HP when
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
