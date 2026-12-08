# Opponent Health Bars

**Version 2.0.0 (in development)**

Customizable health bars for the NPCs, bosses and players you're fighting. Replaces both the built-in
**Opponent Information** overlay and the game's boss health bar. Turn off Opponent Information when using this.

## Features

- **One bar or many.** By default you get a bar per opponent (**Multi Opponent Bars**); turn it off for one bar for
  your current opponent. There are options for which opponents to track and how to order them.
- **Replaces the game's boss bar**, using the game's exact hitpoints.
- **HP for everything else:** worked out from the health bar over the NPC's head and its known max HP, allowing
  for raid scaling where it can be known.
- **Players (PvP):** bars for players you fight in the Wilderness, on PvP worlds, in LMS and so on. Optionally
  looks up their Hitpoints level on the hiscores to show exact HP.
- **Keep the game's boss health bar setting on.** The plugin hides the game's bar, but needs it on for exact boss HP.
- **Settings for behaviour, a side panel for looks:** RuneLite's settings hold which opponents get bars, queued
  damage and breakpoints. The side panel (health bar icon) holds themes, colours and shape, a click-to-place text
  picker, size and layout, and queued damage colours. Both have Preview, which follows every change live.
- **Resizable frame.** Hold Alt and drag the frame to move it, or its edge to resize; every bar scales together.
- **Styles:** Old School, Modern, Slim or Segmented bars, solid or gradient colours, and bars across or upright.
- **Text positions:** put the `*` hit marker, name, combat level and HP above, inside or below the bar, on the
  left, centre or right, or hide them. The game's fonts or any installed font, with separate sizes for HP and the
  rest. Names that don't fit are shortened with "...", or the frame can grow or the text shrink to fit.
- **Queued damage:** see the damage your attack is about to do before the hitsplat lands, worked out from your XP
  drop, in its own colour. Allows for each monster's bonus XP (from the OSRS Wiki's monster data), raid scaling in
  the Chambers of Xeric, Theatre of Blood, Tombs of Amascut and Fractured Archive, and bonus XP for hitting players.
- **Party queued damage:** see party members' queued damage too, each in their own colour, when they run the
  plugin. Queued damage can also show as a number anywhere around the bar.
- **Extra boss bars:** shows the second bar some bosses have under their HP, such as a charge bar.
- **Breakpoints:** split the bar at phase thresholds. Use an NPC ID instead of a name to give one phase of a boss its
  own:

```
Alchemical Hydra: 75, 50, 25
Yama: 66, 33
12345: 50
```

- **NPC lists:** only show, or never show, bars for listed NPCs. Type names, NPC IDs, `*` wildcards (`Vasa*`) or
  `/regex/`, one per line or comma separated.
- **Preview** shows sample bars so you can place and style them outside combat.

## Credits

Bonus XP rules for raids and players were ported from
[Customizable XP Drops](https://github.com/l2-/template-plugin) by l2- (BSD 2-Clause), whose credits include De0,
Bogi153, craigobaker, Ogkek, Machtigeman and In Africa for the Chambers of Xeric formulas and Koekepan for the Tombs of
Amascut formulas. Monster bonus XP comes from the [OSRS Wiki](https://oldschool.runescape.wiki/) (CC BY-NC-SA 3.0).

Hiding the game's boss bar was adapted from
[Better Boss Health Bar](https://github.com/DeviousChimp550/Better-Boss-Health-Bar) (BSD 2-Clause).
