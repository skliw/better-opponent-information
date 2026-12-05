# Better Opponent Information

**Version 1: Beta** (1.0.0-beta). Built and being tested in-game; expect bugs and changes.

Customizable health bars for the NPCs and bosses you're fighting. Replaces both the built-in
**Opponent Information** overlay and the game's boss health bar. Turn off Opponent Information when using this.

## Features

- **One bar or many.** By default you get one bar for your current opponent. Turn on **Multi Combat Health Bars**
  for a bar per opponent, with options for which opponents to track and how to order them.
- **Replaces the game's boss bar**, using the game's exact hitpoints.
- **HP for everything else:** worked out from the health bar over the NPC's head and its known max HP.
- **Keep the game's boss health bar setting on.** The plugin hides the game's bar, but needs it on for exact boss HP.
- **Resizable frame.** Hold Alt and drag the frame's edge to resize; every bar scales together. Width and height
  can also be typed in the settings.
- **Custom HP groups** (sidebar panel): give an encounter its own frame, list opponents in the order their bars
  show, and set each bar's size, anchor, colours, text and breakpoints. Members can be exact names, part of a
  name, any boss, or any other NPC. **Boss + minions** sets up a frame for each in one click.
- **Text positions:** put the `*` engaged marker, name, combat level and HP above, inside or below the bar, on the
  left, centre or right, or hide them. Names that don't fit are shortened with "...".
- **Text sizes:** separate sizes for the HP text and for the other text (name, level, marker), globally or per bar.
- **Extra boss bars:** shows the second bar some bosses have under their HP, such as a charge bar. Its height is a
  setting (a share of the bar's height).
- **Breakpoints:** split the bar at phase thresholds, for example:

```
Alchemical Hydra: 75, 50, 25
Yama: 66, 33
```

- **Preview** shows sample bars so you can position and style them outside combat.

See [PLAN.md](PLAN.md) for the full v1 plan, including custom HP groups.

## Credits

Hiding the game's boss bar was adapted from
[Better Boss Health Bar](https://github.com/DeviousChimp550/Better-Boss-Health-Bar) (BSD 2-Clause).
