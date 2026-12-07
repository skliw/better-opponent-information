# Better Opponent Information

**Version 1.0.0**

Customizable health bars for the NPCs, bosses and players you're fighting. Replaces both the built-in
**Opponent Information** overlay and the game's boss health bar. Turn off Opponent Information when using this.

## Features

- **One bar or many.** By default you get one bar for your current opponent. Turn on **Multi Opponent Information** in the
  HP bars card for a bar per opponent, with options for which opponents to track and how to order them.
- **Replaces the game's boss bar**, using the game's exact hitpoints.
- **HP for everything else:** worked out from the health bar over the NPC's head and its known max HP.
- **Players (PvP):** bars for players you fight in the Wilderness, on PvP worlds, in LMS and so on. Optionally
  looks up their Hitpoints level on the hiscores to show exact HP.
- **Keep the game's boss health bar setting on.** The plugin hides the game's bar, but needs it on for exact boss HP.
- **Resizable frame.** Hold Alt and drag the frame's edge to resize; every bar scales together. Width and height
  can also be typed in the sidebar.
- **Custom HP groups** (sidebar panel): give an encounter its own frame, list opponents in the order their bars
  show, and set each bar's size, anchor, colours, text and breakpoints. Members can be exact names, part of a
  name, any boss, any other NPC, or any player.
- **Text positions:** put the `*` hit marker, name, combat level and HP above, inside or below the bar, on the
  left, centre or right, or hide them. Names that don't fit are shortened with "...".
- **Font:** the game's fonts (small, regular, bold) or any font installed on your PC, globally or per bar.
- **Text sizes:** separate sizes for the HP text and for the other text (name, level, marker), globally or per bar.
- **Queued damage:** see the damage your attack is about to do before the hitsplat lands, worked out from your XP
  drop, in its own colour. Allows for each monster's bonus XP (from the OSRS Wiki's monster data), raid scaling in
  the Chambers of Xeric, Theatre of Blood, Tombs of Amascut and Fractured Archive, and bonus XP for hitting players.
- **Show while nearby:** custom-group members can get a bar as soon as they're nearby, without a fight.
- **Styles:** Old School, Modern, Slim or Segmented bars, solid or gradient colours, and one-click themes
  (Classic, Dark, Light, Blood, Retro, Ornate fantasy, Sci-fi). Groups can also stand their bars up side by side, with text
  reading up the bar.
- **Party queued damage:** see party members' queued damage too, each in their own colour, when they run the
  plugin.
- **Queued damage as text:** place your, your party's, or the combined queued damage as a number anywhere around a bar
  or nameplate, in the damage colours or the text colour.
- **Extra boss bars:** shows the second bar some bosses have under their HP, such as a charge bar. Its height is a
  setting (a share of the bar's height).
- **Breakpoints:** split the bar at phase thresholds, for example:

```
Alchemical Hydra: 75, 50, 25
Yama: 66, 33
```

- **Preview** shows sample bars, outlined and named per frame, so you can place and style them outside combat. It
  turns on by itself while the sidebar is open.
- **One place for styles:** everything visual is in the sidebar. Shared style is the starting look; the HP bars, NPC
  nameplates and Player nameplates cards each have their own Style on top of it, and custom groups build on those. Every
  setting shows what it inherits, changed settings are marked, and each can be reset.
- **Share your setup:** Export copies your settings and groups as JSON, Import loads someone else's, and Edit JSON
  lets you change everything as text.

See [PLAN.md](PLAN.md) for the full v1 plan, including custom HP groups.
- **Nameplates:** bars over NPCs in the game world, on the game's HP bar, above the head, mid-body or at the feet,
  with their own style (name, HP, level and `*` marker positions, colours, shape). Show them on your target only, on NPCs
  fighting you (or also ones coming for you), on NPCs that have been hit, or on every attackable NPC; stack them on shared tiles; hide at full HP or on death.
  They fade out when an NPC dies. Each group can always or never show them, and give them its own style. Optionally
  show one over yourself (always, in combat or below full HP, with its own style) and over party members or
  other players (party members only where players can be attacked), also show one on the NPC under your mouse, and hide the game's own overhead HP bars
  while keeping the game's bar over you (and, if you like, other players).
- **Text that fits:** nameplates grow to fit their text; frames can grow to fit text or shrink text to fit,
  instead of shortening it with "...".
- **Use only the parts you want:** switch health bars, boss bar replacement, nameplates and party sharing on or
  off separately, in RuneLite's settings or the sidebar's Features card. For example nameplates only, alongside
  Opponent Information; or no visuals at all, just sharing queued damage with your party.
- **NPC lists:** only show, or never show, bars in the HP bars card and nameplates for listed NPCs. Type names,
  NPC IDs, `*` wildcards (`Vasa*`) or `/regex/`, one per line or comma separated.

## Credits

Bonus XP rules for raids and players were ported from
[Customizable XP Drops](https://github.com/l2-/template-plugin) by l2- (BSD 2-Clause), whose credits include De0,
Bogi153, craigobaker, Ogkek, Machtigeman and In Africa for the Chambers of Xeric formulas and Koekepan for the Tombs of
Amascut formulas. Monster bonus XP comes from the [OSRS Wiki](https://oldschool.runescape.wiki/) (CC BY-NC-SA 3.0).

Hiding the game's boss bar was adapted from
[Better Boss Health Bar](https://github.com/DeviousChimp550/Better-Boss-Health-Bar) (BSD 2-Clause).
