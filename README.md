# Better Opponent Information

**Version 1.0.0**

Customizable health bars for the NPCs, bosses and players you're fighting. Replaces both the built-in
**Opponent Information** overlay and the game's boss health bar. Turn off Opponent Information when using this.

## Features

- **One bar or many.** By default you get one bar for your current opponent. Turn on **Multi Opponent Information** in the
  Default group card for a bar per opponent, with options for which opponents to track and how to order them.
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
  drop, in its own colour.
- **Show while nearby:** custom-group members can get a bar as soon as they're nearby, without a fight.
- **Styles:** Old School, Modern, Slim or Segmented bars, solid or gradient colours, and one-click themes
  (Classic, Dark, Light, Blood, Retro, Ornate fantasy, Sci-fi). Groups can also stand their bars up side by side, with text
  reading up the bar.
- **Party queued damage:** see party members' queued damage too, each in their own colour, when they run the
  plugin.
- **Extra boss bars:** shows the second bar some bosses have under their HP, such as a charge bar. Its height is a
  setting (a share of the bar's height).
- **Breakpoints:** split the bar at phase thresholds, for example:

```
Alchemical Hydra: 75, 50, 25
Yama: 66, 33
```

- **Preview** shows sample bars, outlined and named per frame, so you can place and style them outside combat. It
  turns on by itself while the sidebar is open.
- **One place for styles:** everything visual is in the sidebar: Defaults for all bars, the Default group, and
  custom groups. Every setting shows what it inherits, changed settings are marked, and each can be reset.
- **Share your setup:** Export copies your settings and groups as JSON, Import loads someone else's, and Edit JSON
  lets you change everything as text.

See [PLAN.md](PLAN.md) for the full v1 plan, including custom HP groups.

## Credits

Hiding the game's boss bar was adapted from
[Better Boss Health Bar](https://github.com/DeviousChimp550/Better-Boss-Health-Bar) (BSD 2-Clause).
