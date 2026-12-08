# Manual test plan

In-game checks for version 2. Run the dev client with `.\gradlew.bat run` and log in with the
[Jagex account steps](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

Tick each box as it passes. If something fails, write down what you did and what you saw next to it. The dev client
runs with debug logging; boss bar details are logged as lines starting `Boss bar:` in `.runelite/logs/client.log`.

**Legend:** ★ = most important, (new) = new or changed in version 2 and not tested yet.

## 1. Settings and upgrading (new) ★

- [ ] RuneLite's settings for the plugin show Replace game's boss bar and Preview (no
      separate Health bars switch), then the sections Styling, Which opponents, Queued damage and Breakpoints (closed).
      Every setting name fits without being cut off.
- [ ] Styling holds only a note pointing to the side panel. Queued damage has only the three on/off settings;
      Breakpoints has only the list.
- [ ] The sidebar has a health bar icon. Its panel has Preview, Reset style, and the sections Theme, Shape, size
      and colours (which includes width, height, spacing, layout and new bars), Text (with the click-to-place picker)
      and Queued damage. ★
- [ ] Every control in the panel changes the bars straight away. Themes set the shape, colours and border. Reset
      style puts the panel's settings back after asking; Preview isn't reset.
- [ ] Preview ticked in the panel shows as ticked in the settings, and the other way round.
- [ ] With Preview on, every panel change shows on the sample bars at once: the boss sample has a second bar and phase
      markers, two samples show queued damage (the boss with party damage too), and "Preview Shield" (4th bar, needs
      Max bars of 4 or more) is blue. Unticking Game's special colours turns Preview Shield to your health colour;
      unticking Game's phase markers removes the boss sample's markers.
- [ ] Party colour: unticked gives each member their own colour; ticking and picking one uses it for everyone.
- [ ] Coming from version 1: your colours, text positions, sizes, width, height, keep time, lists and breakpoints are
      unchanged, and the frame is where you left it. ★
- [ ] Coming from version 1 with a style set in the old HP bars card (for example a different shape or colour): the
      bars still look the same, and the matching settings now show those values.
- [ ] Changing any setting updates the bars straight away.
- [ ] Turn **Opponent Information** on, then start the plugin: one chat tip says both are on. Log out and in: it
      doesn't show again this session. Turn it off for the rest of the tests.
- [ ] Turn off the game's **boss health bar** setting: a chat warning says to turn it on. Turn it back on.

## 2. Preview and the frame

- [ ] **Preview** shows sample bars (one, or Max bars with Multi Opponent Bars on) with a dashed outline.
- [ ] With the side panel closed, Preview shows a blue note under the frame saying to change the look in the side
      panel. Opening the panel removes it; closing the panel brings it back.
- [ ] Until you first move or resize the frame, "Hold Alt to move or resize" shows under it. Alt-drag to move it: the
      hint goes and doesn't come back after a restart.
- [ ] With the game's boss health bar setting off, Preview shows a red-orange note under the frame saying boss HP is
      approximate; turning the game setting on removes it at once. Turning Opponent Information on or off in the
      plugin list adds or removes a second note at once.
- [ ] Alt-resize the frame: Width and Height in the panel change to match. Typing a Width or Height resizes
      the frame.
- [ ] Layout Vertical: bars stand side by side and fill from the bottom; text reads upwards. New bars, Spacing,
      Grow to fit text and Shrink text to fit all work.

## 3. Boss bars: second bar, colours and markers (new) ★

- [ ] Ocellus phase 1, the Dagon'hai trio and other bosses whose game bar has a second bar under the HP: our bar shows
      the second bar too, at the Second boss bar height, and it moves as the game's does. ★
- [ ] Ezekiel's swords (no HP, only a bar to charge): a bar shows the charge filling up, in the Second boss bar colour.
      It doesn't disappear while empty, even with On death set to Hide at once. ★
- [ ] Ezekiel while stunned: the bar stays (or comes back as soon as the game shows his health again). ★
- [ ] Shields: the Archive Guardian, Ocellus phase 2, the Nightmare and Phosani's Nightmare. While the shield is up the
      bar turns blue like the game's; it goes back to your health colour once the shield breaks. Note which bosses do
      and don't turn blue, and paste their `Boss bar:` log lines. ★
- [ ] Shielded Dagon'hai and Archive Guardian without the game's boss bar: their overhead shield shows blue, as a
      percentage.
- [ ] Untick **Game's special colours**: every bar uses your own colours.
- [ ] Bosses whose game bar shows dividers: our bar shows them too as breakpoints, unless you've set breakpoints for
      that boss. Untick **Game's phase markers**: they go.
- [ ] The HP text stays centred on the whole bar when the second bar shows.

## 4. Special overhead bars (new)

- [ ] Smorks (Fractured Archive): the bar is orange, like the game's heat bar.
- [ ] Chambers of Xeric ice demon, while frozen: the bar is pale blue, like the game's ice bar, and shows a percentage
      (not HP numbers). Once it's thawed and fighting, it's a normal health bar.
- [ ] Doom of Mokhaiotl with its demonic shield up: the bar is blue (the wiki says the game's boss bar turns blue too).
- [ ] Desert Treasure II's Ancient Guardian: blue while its shield is up, as a percentage, and doesn't vanish when the
      shield breaks.
- [ ] Kephri (Tombs of Amascut) while shielded: blue. This one is a guess from the game's internal name; say if it
      looks wrong.
- [ ] Any other NPC whose overhead bar isn't green: note its name so it can be added.

## 4b. Fractured Archive encounters (new) ★

- [ ] Bork and Smork: two bars, Bork and Smork (orange), each with exact HP from the game's boss bar. No third
      combined bar.
- [ ] Ocellus phase 2: one bar only, named after the blade. It drops only about a tenth (5250 to about 4725): phase 3
      carries on from the same HP. Compare it with the game's own bar (turn off Replace game's boss bar).
- [ ] The Dagon'hai: no separate Ritual Stability bar. Ritual Stability shows as the second bar (yellow with game
      colours on) on the Elder's and both Monks' bars, shielded or not, and fills 0 to 100 with the game's.
- [ ] Ezekiel's swords: the yellow bar fills with every hit from the first one, before the sword swings (120 damage
      fills it). `Charge hit:` lines in the log show each hit and the total.
- [ ] Leave the Archive, and Phosani's Nightmare, after a fight: no bar is left behind at 0 HP, ours or the game's
      (such as "Ocellus 0/1" in Phosani's lobby).
- [ ] The Nightmare and Phosani's Nightmare totems: each totem you charge gets a yellow bar that starts empty (even
      before the first hit lands) and fills with the game's bar
      over it, as a percentage, and stays at 100% once charged. Paste the `Overhead bar:` lines for the totems if the
      bar runs the wrong way (empties instead of filling).
- [ ] Ocellus phase 1 and the Archive Guardian's shield show the game's teal, not your health colour; normal
      bosses use your health colour.

## 5. Fractured Archive practice mode (new) ★

- [ ] Fight a boss in practice mode from the start: bars behave as in a normal run.
- [ ] Skip to a later phase: the bar keeps showing the boss. If it disappears, note the boss and phase and paste the
      `Boss bar:` log lines from around then.

## 6. Breakpoints (new)

- [ ] `Vorkath: 50` splits Vorkath's bar at 50%.
- [ ] An NPC ID line (for example one phase of a multi-phase boss) wins over a name line for that phase only; other
      phases use the name line. ★
- [ ] Breakpoint width changes the line thickness; 0 hides them.
- [ ] Breakpoint colour fully see-through (the default) splits the bar into pieces in every shape (Old School pieces
      each keep their border). Any other colour draws a solid line of that colour; half see-through tints the gap.
      Check Old School, Modern, Slim and Segmented.

## 6a. Party queued damage (needs a party member running this plugin)

- [ ] On a boss with the game's boss bar, a member's queued damage shows on it even before you've hit it.
- [ ] Ranged and magic attacks show party queued damage on bosses and minions; melee hits land too fast to show much.
- [ ] If a member's damage never shows, check the client log on both sides for `Party queued: sent` and
      `Party queued: received` lines, and note what weapon they used.

## 6b. Estimated max HP (new) ★

- [ ] Fight an NPC RuneLite has no HP for (for example a Chambers of Xeric add, or a new NPC with a percentage-only bar):
      after a hit or two its HP turns into numbers starting with ~ (for example ~31 / 60), and queued damage shows on
      its bar. The client log has a `Max HP estimate:` line with the NPC, its ID and the range.
- [ ] Other NPCs of the same kind start with numbers straight away.
- [ ] Compare a few estimates with the wiki's HP: they should be within about 10%.
- [ ] HP format Percentage shows no ~.

## 7. Bars and HP (regression)

- [ ] One bar by default, looks like Opponent Information. ★
- [ ] Multi Opponent Bars (on by default): one per opponent, Max bars respected, Show bars for and Sort by work, bars leave after
      Keep bars for.
- [ ] Keep bars for defaults to 3 seconds, also on a profile upgraded from V1 still on V1's 5. A value changed by hand
      (anything but 5) is kept, and setting 5 again after the upgrade stays 5.
- [ ] Boss: the game's boss bar is hidden and ours shows exact HP. Replace the game's boss bar off: the game's bar
      shows, and ours still shows the boss.
- [ ] Long names shorten with "…"; name and HP sizes and fonts (game fonts and an installed font) work.
- [ ] NPCs without known max HP show a percentage.
- [ ] On death: Keep at 0% keeps the empty bar until it times out; Fade out fades it over Fade time;
      Hide at once removes it. A dead opponent's bar never refills.
- [ ] Shapes: Old School, Modern, Slim, Segmented. Colour mode Gradient shifts towards Low health as HP drops.

## 8. NPC lists (regression)

- [ ] `Goblin` in **Never show bars for**: no bar for goblins; other NPCs still get bars.
- [ ] **Never show bars for** starts with `Jewelled Crab*`, also on a profile upgraded from V1 (added to the end of
      any list already there). Mining a Jewelled Crab shows no bar. Remove it, restart: it stays removed.
- [ ] `*Giant` in **Only show bars for**: only giants get bars. An NPC ID matches that NPC. Clear both: everything
      shows again.

## 9. Queued damage (regression)

- [ ] Hit something: the queued part shows in the queued colour before the hitsplat, and goes when it lands. ★
- [ ] Multi-hit specs (e.g. dragon claws) show the total and clear after the last hitsplat.
- [ ] Fast weapons (blowpipe, Tumeken's shadow): each attack's queued damage stays until its own hitsplat lands.
- [ ] Kill an NPC with queued damage showing: the queued part turns into missing health without flickering back up.
- [ ] Queued text: Mine, Party, Total and Separate show the right numbers; Coloured queued text off uses the
      text colour.
- [ ] Show my queued damage off hides it on the bars; it's still shared with the party.

### Area attacks
1. In multi-combat, burst or barrage a group: no queued damage shows, and nothing is shared. Rush or blitz: it shows.
2. Burst or barrage in single combat: it shows.
3. Chinchompas, Venator bow, obligator on either Thrust style: none in multi. Obligator on Smash: it shows.
4. Scythe of vitur on small NPCs in multi: none. On a big NPC: it shows.
5. Dragon 2h sword or Dinh's bulwark special attack in multi: none.

### Accuracy
Compare the queued number with the hitsplat that lands:
1. Monsters with bonus XP (God Wars generals, Nex, Vorkath, DT2 bosses, slayer bosses): matches from the first hit.
2. Theatre of Blood, Chambers of Xeric, Tombs of Amascut, Fractured Archive and the Doom of Mokhaiotl: matches.
3. PvP: queued damage on a high-level player matches the hit.
4. A monster the wiki data doesn't cover: learns its bonus XP after a few hits.

## 10. Instant HP updates (regression)

1. Hit an NPC with known HP: the bar drops as your hitsplat appears, not a moment later.
2. Someone else's hitsplat on the same NPC: the bar drops with it too. A heal hitsplat raises it, never past max.
3. Theatre of Blood boss: HP follows the Theatre's HUD and doesn't double count hits.

## 11. Party (needs two accounts in a RuneLite party, same world)

- [ ] Party colour unset: each member's queued damage in their own colour. Set: one colour for everyone.
- [ ] Share my queued damage off: the other account stops seeing yours, straight away.
- [ ] **Party's opponents** (on by default, with Multi Opponent Bars on): an NPC a member attacks gets a bar once its health
      shows, even with Show bars for set to Ones I hit. In PvP areas, their player opponents never get bars.

## 12. Raids and God Wars (regression)

- [ ] Theatre of Blood: the Theatre's own boss bar never shows in a boss room; a team of 1-3 shows 75% boss HP, 4
      shows 87.5%, 5 full. Entry mode shows percentages.
- [ ] Chambers of Xeric: bosses on the game's boss bar show exact HP; others show a percentage.
- [ ] Tombs of Amascut and Fractured Archive: scaling NPCs show a max HP worked out from party size and levels.
- [ ] God Wars generals come first, ahead of their bodyguards, in any sort order. Being attacked by a general doesn't
      give it a bar on its own.

## 13. Hub rules (check by looking)

- [ ] Nothing shows who an NPC is attacking other than you (no NPC focus info).
- [ ] Nothing shows a player's opponent, or counts or summaries of players.
- [ ] No attack timers, prayer hints or predictions.

## 14. Shutting down

- [ ] Turn the plugin off: the frame vanishes and the game's boss bar comes back. Turn it back on: everything returns.
- [ ] Hop worlds and log out / in: no stale bars or queued damage.
