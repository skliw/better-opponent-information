package com.opponenthealthbars;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Draws a bar over NPCs in the game world, and optionally over the player. Keeps its own set of NPCs from spawn and
 * despawn events, and the last health the game showed for each, so it never scans the scene. Accessed only from the
 * client thread.
 */
class NameplateOverlay extends Overlay
{
	// Heights above the ground, in local units, matching where the game draws its overhead health bar and text
	private static final int HP_BAR_HEIGHT = 15;
	private static final int HEAD_HEIGHT = 40;
	private static final int STACK_GAP = 2;
	// The game draws overhead icons (protection prayers, skulls) in a column just above its HP bar. These are estimates.
	private static final int ICON_SIZE = 25;
	private static final int ICON_GAP = 5;

	private final OpponentHealthBarsPlugin plugin;
	private final OpponentHealthBarsConfig config;
	private final Client client;
	private final OpponentTracker tracker;
	private final BossBar bossBar;
	private final BarDataBuilder barDataBuilder;
	private final BarRenderer renderer;
	private final GameHealthBars gameHealthBars;

	/**
	 * What is known about one NPC: the last health the game showed, and when it died.
	 */
	private static final class State
	{
		int ratio = -1;
		int scale = -1;
		boolean dead;
		long diedAt;
	}

	// Every spawned NPC. A new spawn starts a fresh state, since the game can reuse an NPC for its respawn.
	private final Map<NPC, State> npcs = new HashMap<>();
	// Whether an NPC passes the lists and is attackable, by "id|name"; cleared when the lists change
	private final Map<String, Boolean> decisions = new HashMap<>();
	private Object decisionsFor;

	NameplateOverlay(OpponentHealthBarsPlugin plugin, OpponentHealthBarsConfig config, Client client,
		OpponentTracker tracker, BossBar bossBar, BarDataBuilder barDataBuilder, BarRenderer renderer,
		GameHealthBars gameHealthBars)
	{
		this.plugin = plugin;
		this.config = config;
		this.client = client;
		this.tracker = tracker;
		this.bossBar = bossBar;
		this.barDataBuilder = barDataBuilder;
		this.renderer = renderer;
		this.gameHealthBars = gameHealthBars;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	/**
	 * An NPC spawned: start fresh, even if the game reused the NPC from before it died.
	 */
	void add(NPC npc)
	{
		npcs.put(npc, new State());
	}

	/**
	 * An NPC that was already there when the plugin started.
	 */
	void addExisting(NPC npc)
	{
		npcs.putIfAbsent(npc, new State());
	}

	void remove(NPC npc)
	{
		npcs.remove(npc);
	}

	void clear()
	{
		npcs.clear();
		decisions.clear();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		// NPC nameplates and player nameplates are switched on separately
		boolean npcPlates = config.nameplates();
		boolean playerPlates = config.playerNameplates();
		if (!npcPlates && !plugin.playerNameplatesActive())
		{
			return null;
		}

		Frame frame = new Frame(false);
		NameplateTarget target = config.nameplateShowFor();
		DeathMode death = config.nameplateDeath();
		long now = System.currentTimeMillis();
		GroupAssigner.Index groups = plugin.getGroupIndex();
		NPC hovered = config.nameplateHover() ? hoveredNpc() : null;
		List<Plate> plates = new ArrayList<>();
		Set<NPC> shownNpcs = new HashSet<>();

		for (Map.Entry<NPC, State> entry : npcs.entrySet())
		{
			NPC npc = entry.getKey();
			State state = entry.getValue();
			sample(npc, state, now);
			if (!npcPlates)
			{
				// Still follow their health, so nothing is stale when NPC nameplates are turned back on
				continue;
			}

			float alpha = 1;
			if (state.dead)
			{
				if (death == DeathMode.HIDE)
				{
					continue;
				}
				if (death == DeathMode.FADE)
				{
					alpha = 1 - (now - state.diedAt) / (float) Math.max(1, config.nameplateFadeMs());
					if (alpha <= 0)
					{
						continue;
					}
				}
			}

			String name = BarDataBuilder.displayName(npc);
			if (name.isEmpty() || "null".equals(name))
			{
				continue;
			}
			boolean boss = bossBar.isShowing() && bossBar.isBoss(npc);
			// Bosses the game doesn't put on its boss bar still match "Any boss" group members, but only a boss bar fight
			// shows a nameplate on its own
			HpGroup group = groups.findGroup(BarData.builder().name(name).npcId(npc.getId())
				.boss(boss || KnownBosses.isBoss(npc)).build());
			// The NPC under the mouse shows even at full health, unless its group never shows nameplates
			boolean hover = npc == hovered && !state.dead && passesLists(npc, name)
				&& (group == null || group.getNameplates() != GroupNameplates.OFF);
			if (!hover && !shows(npc, name, boss, state, target, group))
			{
				continue;
			}

			BarData bar = barDataBuilder.buildNameplate(npc, state.ratio, state.scale, state.dead);
			if (!hover && config.nameplateHideFull() && !state.dead && bar.getCurrentHp() >= bar.getMaxHp()
				&& !inFight(bar))
			{
				continue;
			}
			plates.add(new Plate(frame, npc, bar, plugin.getNameplateAppearance(group), alpha, npc == hovered, npc.getIndex()));
			shownNpcs.add(npc);
		}

		Frame playerFrame = config.nameplateSelfOwnSize() ? new Frame(true) : frame;
		Player local = client.getLocalPlayer();
		if (local != null)
		{
			if (playerPlates && config.nameplateSelf())
			{
				BarData self = selfBar(local);
				if (plugin.isPreview() || showsSelf(local, self))
				{
					plates.add(new Plate(playerFrame, local, self,
						plugin.getSelfNameplateAppearance(), 1, false, Integer.MAX_VALUE));
				}
			}
			else if (npcPlates && plugin.isPreview())
			{
				// A sample over the player, so the nameplate can be styled anywhere
				plates.add(new Plate(frame, local, PreviewBars.sample(1, null), plugin.getNameplateAppearance(null), 1, false,
					Integer.MAX_VALUE));
			}
		}

		Set<Player> shownPlayers = new HashSet<>();
		if (playerPlates && config.nameplateOthers() != OtherPlayersMode.OFF && client.getTopLevelWorldView() != null)
		{
			addOtherPlayers(plates, shownPlayers, playerFrame, local);
		}

		drawGameBarCopies(graphics, local, shownPlayers, shownNpcs);
		drawPlates(graphics, frame, plates);
		return null;
	}

	/**
	 * One nameplate to draw this frame.
	 */
	private static final class Plate
	{
		final Frame frame;
		final Actor actor;
		final BarData bar;
		final BarAppearance appearance;
		final float alpha;
		final boolean hovered;
		// Orders plates on a shared tile; the same every frame, so stacked plates never swap places
		final int order;
		int row;

		Plate(Frame frame, Actor actor, BarData bar, BarAppearance appearance, float alpha, boolean hovered, int order)
		{
			this.frame = frame;
			this.actor = actor;
			this.bar = bar;
			this.appearance = appearance;
			this.alpha = alpha;
			this.hovered = hovered;
			this.order = order;
		}
	}

	private static final Comparator<Plate> STACK_ORDER = Comparator.<Plate, Boolean>comparing(p -> !p.hovered)
		.thenComparingInt(p -> p.order);

	/**
	 * Stacks plates that share a tile in a fixed order, with the hovered NPC's plate nearest the NPC, then draws them
	 * with the hovered plate last, so it is on top of any it overlaps.
	 */
	private void drawPlates(Graphics2D graphics, Frame frame, List<Plate> plates)
	{
		if (frame.stack)
		{
			plates.sort(STACK_ORDER);
			Map<WorldPoint, Integer> rows = new HashMap<>();
			for (Plate plate : plates)
			{
				plate.row = rows.merge(plate.actor.getWorldLocation(), 1, Integer::sum) - 1;
			}
		}
		Plate top = null;
		for (Plate plate : plates)
		{
			if (plate.hovered)
			{
				top = plate;
				continue;
			}
			draw(graphics, plate.frame, plate);
		}
		if (top != null)
		{
			draw(graphics, top.frame, top);
		}
	}

	/**
	 * @return the NPC whose option is highest in the game's mouse-over menu, the one a left click would act on or
	 * nearest to it; null if none or a menu is open
	 */
	private NPC hoveredNpc()
	{
		if (client.isMenuOpen())
		{
			return null;
		}
		MenuEntry[] entries = client.getMenu().getMenuEntries();
		// The last entry is the top option
		for (int i = entries.length - 1; i >= 0; i--)
		{
			NPC npc = entries[i].getNpc();
			if (npc != null)
			{
				return npc;
			}
		}
		return null;
	}

	/**
	 * Nameplates over other players, while the game shows their health bar. Only what that bar shows is known, a share
	 * of their health, and their combat level is never shown. Where players can be attacked, only party members get one,
	 * so nameplates never help pick out targets.
	 */
	private void addOtherPlayers(List<Plate> plates, Set<Player> shown, Frame playerFrame, Player local)
	{
		OtherPlayersMode mode = config.nameplateOthers();
		boolean partyOnly = mode == OtherPlayersMode.PARTY || tracker.canAttackPlayers();
		BarAppearance appearance = plugin.getOthersNameplateAppearance();
		for (Player player : client.getTopLevelWorldView().players())
		{
			if (player == null || player == local)
			{
				continue;
			}
			int ratio = player.getHealthRatio();
			int scale = player.getHealthScale();
			if (ratio < 0 || scale <= 0)
			{
				continue;
			}
			String name = BarDataBuilder.playerName(player);
			if (partyOnly && !plugin.isPartyMember(name))
			{
				continue;
			}
			BarData bar = BarData.builder()
				.key(player)
				.name(name)
				.currentHp(ratio)
				.maxHp(scale)
				.hitpointsKnown(false)
				.player(true)
				.build();
			plates.add(new Plate(playerFrame, player, bar, appearance, 1, false, Integer.MAX_VALUE - 1));
			shown.add(player);
		}
	}

	/**
	 * While the game's health bars are hidden, draws copies of them, from the game's own images: over the player and
	 * other players if those settings are on, and over everyone else when only My nameplate is on.
	 * They show only while the game itself would show the bar.
	 */
	private void drawGameBarCopies(Graphics2D graphics, Player local, Set<Player> shownPlayers, Set<NPC> shownNpcs)
	{
		if (!gameHealthBars.isHidden())
		{
			return;
		}
		boolean npcPlates = config.nameplates();
		if (local != null && config.keepMyGameHpBar() && !(config.playerNameplates() && config.nameplateSelf()))
		{
			drawGameBar(graphics, local);
		}
		// With NPC nameplates off, everyone without a nameplate keeps the game's look
		if ((config.keepPlayersGameHpBars() || !npcPlates) && client.getTopLevelWorldView() != null)
		{
			for (Player player : client.getTopLevelWorldView().players())
			{
				if (player != null && player != local && !shownPlayers.contains(player))
				{
					drawGameBar(graphics, player);
				}
			}
		}
		// NPCs without a nameplate, such as ones other players are fighting, keep the game's look too
		boolean keepNpcs = !npcPlates || config.keepNpcGameHpBars();
		if (keepNpcs)
		{
			for (Map.Entry<NPC, State> entry : npcs.entrySet())
			{
				NPC npc = entry.getKey();
				if (!npcPlates || (!shownNpcs.contains(npc) && !entry.getValue().dead))
				{
					drawGameBar(graphics, npc);
				}
			}
		}
	}

	private void drawGameBar(Graphics2D graphics, Actor actor)
	{
		int ratio = actor.getHealthRatio();
		int scale = actor.getHealthScale();
		LocalPoint local = actor.getLocalLocation();
		if (ratio < 0 || scale <= 0 || local == null || actor.getWorldView() == null)
		{
			return;
		}
		GameHealthBars.BarImages images = gameHealthBars.imagesFor(actor instanceof Player ? 30 : scale);
		if (images == null)
		{
			return;
		}
		BufferedImage front = images.front;
		BufferedImage back = images.back;
		Point point = Perspective.localToCanvas(client, local, actor.getWorldView().getPlane(),
			actor.getLogicalHeight() + HP_BAR_HEIGHT);
		if (point == null)
		{
			return;
		}
		int width = back.getWidth();
		int height = back.getHeight();
		// Where the game puts it: centred across, just above the point
		int x = point.getX() - width / 2;
		int y = point.getY() - height / 2 - 1;
		graphics.drawImage(back, x, y, null);
		int filled = Math.min(width, ratio * width / scale);
		if (filled == 0 && ratio > 0)
		{
			filled = 1;
		}
		if (filled > 0)
		{
			graphics.drawImage(front, x, y, x + filled, y + height, 0, 0, filled, height, null);
		}
	}

	/**
	 * Remember the game's health bar while it shows, and when the NPC died. Once dead, later health is ignored, so a
	 * dying NPC never jumps back to full.
	 */
	private static void sample(NPC npc, State state, long now)
	{
		if (state.dead)
		{
			return;
		}
		int scale = npc.getHealthScale();
		int ratio = npc.getHealthRatio();
		if (scale > 0 && ratio >= 0)
		{
			state.ratio = ratio;
			state.scale = scale;
		}
		if (npc.isDead() || state.scale > 0 && state.ratio == 0)
		{
			state.dead = true;
			state.diedAt = now;
		}
	}

	private boolean shows(NPC npc, String name, boolean boss, State state, NameplateTarget target, HpGroup group)
	{
		if (group != null && group.getNameplates() == GroupNameplates.ON)
		{
			return true;
		}
		if (group != null && group.getNameplates() == GroupNameplates.OFF)
		{
			return false;
		}
		if (!passesLists(npc, name))
		{
			return false;
		}
		TrackedOpponent opponent = tracker.get(npc);
		if (opponent != null && !opponent.isMine())
		{
			// Only a party member is fighting it, which doesn't make it an NPC fighting the player
			opponent = null;
		}
		switch (target)
		{
			case ALL:
				return true;
			case DAMAGED:
				return state.scale > 0 || boss || opponent != null;
			case OPPONENTS:
				return boss || opponent != null;
			case TARGET:
			{
				Player local = client.getLocalPlayer();
				return local != null && local.getInteracting() == npc;
			}
			default:
				// Fighting: an attack has happened between the player and this NPC, either way. An NPC that is only
				// walking over (aggressive, but not attacking yet) doesn't count.
				return boss || opponent != null && opponent.isShowable();
		}
	}

	/**
	 * @return true if the NPC is attackable, passes the allow list and isn't on the deny list. Cached per NPC kind,
	 * since lists may hold regexes.
	 */
	private boolean passesLists(NPC npc, String name)
	{
		Object lists = plugin.getNameplateLists();
		if (lists != decisionsFor)
		{
			decisions.clear();
			decisionsFor = lists;
		}
		String key = npc.getId() + "|" + name;
		Boolean cached = decisions.get(key);
		if (cached == null)
		{
			cached = OpponentTracker.isAttackable(npc)
				&& NpcFilter.allows(plugin.getNameplateAllow(), plugin.getNameplateDeny(), name, npc.getId());
			if (decisions.size() > 2000)
			{
				decisions.clear();
			}
			decisions.put(key, cached);
		}
		return cached;
	}

	/**
	 * @return true if damage is on its way to this NPC, or it is the player's target: it counts as damaged already, so
	 * its nameplate shows as soon as the attack starts rather than when the hitsplat lands
	 */
	private static boolean inFight(BarData bar)
	{
		return bar.isTarget() || bar.getQueuedDamage() > 0 || !bar.getPartyQueued().isEmpty();
	}

	/**
	 * @return true if the player's own nameplate shows now, by its own Show setting
	 */
	private boolean showsSelf(Player local, BarData self)
	{
		switch (config.nameplateSelfShow())
		{
			case ALWAYS:
				return true;
			case DAMAGED:
				return self.getCurrentHp() < self.getMaxHp();
			default:
				// The game keeps the player's health bar up for a while after each hit, even while it's hidden
				return local.getHealthRatio() >= 0 && local.getHealthScale() > 0;
		}
	}

	/**
	 * The player's own bar, with exact hitpoints.
	 */
	private BarData selfBar(Player local)
	{
		return BarData.builder()
			.key(local)
			.name(BarDataBuilder.playerName(local))
			.combatLevel(local.getCombatLevel())
			.currentHp(client.getBoostedSkillLevel(Skill.HITPOINTS))
			.maxHp(Math.max(1, client.getRealSkillLevel(Skill.HITPOINTS)))
			.hitpointsKnown(true)
			.player(true)
			.build();
	}

	private void draw(Graphics2D graphics, Frame frame, Plate plate)
	{
		Actor actor = plate.actor;
		BarData bar = plate.bar;
		BarAppearance appearance = plate.appearance;
		float alpha = plate.alpha;
		LocalPoint local = actor.getLocalLocation();
		if (local == null || actor.getWorldView() == null)
		{
			return;
		}
		NameplateAnchor anchor = frame.anchor;
		int height = actor.getLogicalHeight();
		int z;
		switch (anchor)
		{
			case HEAD:
				z = height + HEAD_HEIGHT;
				break;
			case BODY:
				z = height / 2;
				break;
			case FEET:
				z = 0;
				break;
			default:
				z = height + HP_BAR_HEIGHT;
				break;
		}
		Point point = Perspective.localToCanvas(client, local, actor.getWorldView().getPlane(), z);
		if (point == null)
		{
			return;
		}

		int[] rows = frame.rows(graphics, appearance);
		int above = rows[0];
		int below = rows[1];
		int width = frame.width;
		int barHeight = frame.height;
		if (frame.autoSize)
		{
			// Grow to fit the text inside the bar; text above and below already runs past the ends
			Dimension fit = BarTextPainter.fitSize(graphics, bar, appearance, false);
			width = Math.max(width, fit.width);
			barHeight = Math.max(barHeight, fit.height);
		}
		int x = point.getX() - width / 2;
		int y;
		switch (anchor)
		{
			case HEAD:
				y = point.getY() - barHeight - below;
				break;
			case FEET:
				y = point.getY() + above;
				break;
			default:
				y = point.getY() - barHeight / 2;
				break;
		}
		y -= frame.offset;
		if (frame.clearIcons)
		{
			y = clearOfIcons(actor, local, point, anchor, y, barHeight, above, below);
		}
		y -= plate.row * (barHeight + above + below + STACK_GAP);

		Composite before = graphics.getComposite();
		if (alpha < 1)
		{
			graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, alpha)));
		}
		try
		{
			Rectangle bounds = new Rectangle(x, y, width, barHeight);
			renderer.render(graphics, bounds, bar, appearance, plugin.getBreakpoints(bar.getName(), appearance));
			BarTextPainter.paint(graphics, bounds, bar, appearance, true);
		}
		finally
		{
			graphics.setComposite(before);
		}
	}

	/**
	 * Settings read once per frame, and the text rows each appearance needs above and below its bar.
	 */
	/**
	 * Move a nameplate that would cover the actor's overhead icons just clear of them, up or down, whichever is the
	 * smaller move. A nameplate with text above it, on the game's HP bar, usually only needs to move down a little.
	 *
	 * @return the nameplate's new top
	 */
	private int clearOfIcons(Actor actor, LocalPoint local, Point point, NameplateAnchor anchor, int y, int barHeight,
		int above, int below)
	{
		int icons = overheadIcons(actor);
		if (icons == 0)
		{
			return y;
		}
		Point bar = anchor == NameplateAnchor.HP_BAR ? point : Perspective.localToCanvas(client, local,
			actor.getWorldView().getPlane(), actor.getLogicalHeight() + HP_BAR_HEIGHT);
		if (bar == null)
		{
			return y;
		}
		int iconBottom = bar.getY() - ICON_GAP;
		int iconTop = iconBottom - icons * ICON_SIZE;
		int top = y - above;
		int bottom = y + barHeight + below;
		if (top >= iconBottom || bottom <= iconTop)
		{
			return y;
		}
		int down = iconBottom - top;
		int up = bottom - iconTop;
		return down <= up ? y + down : y - up;
	}

	/**
	 * @return how many overhead icons the game is drawing over this actor: a prayer and a skull for players, and
	 * any NPC overhead icons
	 */
	private static int overheadIcons(Actor actor)
	{
		int count = 0;
		if (actor instanceof Player)
		{
			Player player = (Player) actor;
			if (player.getOverheadIcon() != null)
			{
				count++;
			}
			if (player.getSkullIcon() >= 0)
			{
				count++;
			}
		}
		else if (actor instanceof NPC)
		{
			short[] sprites = ((NPC) actor).getOverheadSpriteIds();
			if (sprites != null)
			{
				for (short sprite : sprites)
				{
					if (sprite >= 0)
					{
						count++;
					}
				}
			}
		}
		return count;
	}

	private final class Frame
	{
		final int width;
		final int height;
		final int offset;
		final NameplateAnchor anchor;
		final boolean autoSize;
		final boolean stack = config.nameplateStack();
		final boolean clearIcons = config.nameplateClearIcons();

		/**
		 * @param self the player's own nameplate, which can have its own position and size
		 */
		Frame(boolean self)
		{
			boolean own = self && config.nameplateSelfOwnSize();
			width = own ? config.nameplateSelfWidth() : config.nameplateWidth();
			height = own ? config.nameplateSelfHeight() : config.nameplateHeight();
			offset = own ? config.nameplateSelfOffset() : config.nameplateOffset();
			anchor = own ? config.nameplateSelfAnchor() : config.nameplateAnchor();
			autoSize = own ? config.nameplateSelfAutoSize() : config.nameplateAutoSize();
		}
		private final Map<BarAppearance, int[]> rows = new IdentityHashMap<>();

		int[] rows(Graphics2D graphics, BarAppearance appearance)
		{
			return rows.computeIfAbsent(appearance, a -> new int[]{
				BarTextPainter.rowHeight(graphics, a, TextPosition.Row.ABOVE),
				BarTextPainter.rowHeight(graphics, a, TextPosition.Row.BELOW)});
		}
	}
}
