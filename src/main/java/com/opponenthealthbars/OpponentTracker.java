package com.opponenthealthbars;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.client.util.Text;

/**
 * Keeps the set of NPCs, and players in PvP, the player is fighting, fed by the plugin's event handlers.
 * Accessed only from the client thread.
 */
@Singleton
class OpponentTracker
{
	private static final int NO_ANIMATION = -1;

	private final Client client;
	private final BossBar bossBar;
	private final OpponentHealthBarsConfig config;

	// Insertion order is the order opponents were first fought
	private final Map<Actor, TrackedOpponent> opponents = new LinkedHashMap<>();

	@Getter
	private int tickCount;

	@Inject
	OpponentTracker(Client client, BossBar bossBar, OpponentHealthBarsConfig config)
	{
		this.client = client;
		this.bossBar = bossBar;
		this.config = config;
	}

	Collection<TrackedOpponent> getOpponents()
	{
		return Collections.unmodifiableCollection(opponents.values());
	}

	void clear()
	{
		opponents.clear();
	}

	/**
	 * The player started interacting with something, or something started interacting with the player.
	 * This only tracks the opponent; its bar shows once an attack actually happens.
	 */
	void onInteractingChanged(Actor source, Actor target)
	{
		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}

		if (source == local)
		{
			// Interacting also covers talking, trading and following, so only attackable opponents are tracked
			if (isAttackable(target))
			{
				TrackedOpponent opponent = track(target);
				opponent.engage(tickCount);
				if (local.getAnimation() != NO_ANIMATION)
				{
					// Already adjacent and swinging
					opponent.markAttacked();
				}
			}
			return;
		}

		// Something is coming for the player. Bosses are never tracked this way: in group content that would show
		// who the boss is focusing, which the plugin hub does not allow.
		if (target == local && isAttackable(source) && !isBoss(source))
		{
			track(source).engage(tickCount);
		}
	}

	/**
	 * An actor started an animation. An animation while targeting an opponent is an attack, which covers melee,
	 * ranged and magic alike, before any projectile lands.
	 */
	void onAnimationChanged(Actor actor)
	{
		Player local = client.getLocalPlayer();
		if (local == null || actor == null || actor.getAnimation() == NO_ANIMATION)
		{
			return;
		}

		if (actor == local)
		{
			TrackedOpponent opponent = get(local.getInteracting());
			if (opponent != null)
			{
				opponent.markAttacked();
				opponent.engage(tickCount);
			}
			return;
		}

		// A tracked opponent attacking the player. Bosses were never tracked as attackers, so this can't reveal focus.
		TrackedOpponent opponent = get(actor);
		if (opponent != null && actor.getInteracting() == local && !isBoss(actor))
		{
			opponent.markAttacked();
		}
	}

	void onHitsplat(Actor actor, boolean mine)
	{
		if (mine && isAttackable(actor))
		{
			TrackedOpponent opponent = track(actor);
			opponent.markHitByMe();
			opponent.markAttacked();
			opponent.engage(tickCount);
		}
	}

	void onGameTick(int hideAfterTicks)
	{
		tickCount++;

		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}

		Actor target = local.getInteracting();
		for (Iterator<TrackedOpponent> it = opponents.values().iterator(); it.hasNext(); )
		{
			TrackedOpponent opponent = it.next();
			Actor actor = opponent.getActor();
			if (actor instanceof Player && !config.showPlayers())
			{
				it.remove();
				continue;
			}
			if (target == actor)
			{
				opponent.engage(tickCount);
				if (local.getAnimation() != NO_ANIMATION)
				{
					// Catches attacks whose animation started before the NPC was tracked
					opponent.markAttacked();
				}
			}
			else if (actor.getInteracting() == local && !isBoss(actor))
			{
				// Being attacked by a boss never keeps its bar alive: how long the bar stayed would show who the
				// boss is focusing
				opponent.engage(tickCount);
			}
			else if (opponent.isNearby())
			{
				// Shown while nearby: stays until it despawns
				continue;
			}
			else if (tickCount - opponent.getLastEngagedTick() > hideAfterTicks)
			{
				it.remove();
			}
		}
	}

	void onClientTick()
	{
		for (TrackedOpponent opponent : opponents.values())
		{
			opponent.sampleHealth();
		}
	}

	/**
	 * Mark an NPC as shown while nearby (named in a group with that option), or no longer. One that stops being
	 * nearby-shown times out like any other opponent.
	 */
	void setNearby(NPC npc, boolean nearby)
	{
		TrackedOpponent opponent = nearby ? track(npc) : opponents.get(npc);
		if (opponent != null && opponent.isNearby() != nearby)
		{
			opponent.setNearby(nearby);
			opponent.engage(tickCount);
		}
	}

	/**
	 * A party member is fighting this NPC: their character is attacking it, or their plugin shared damage on it. It gets
	 * a bar like the player's own opponents, once the game shows its health. Only NPCs, never players.
	 */
	void onPartyFighting(NPC npc)
	{
		if (npc == null || !isAttackable(npc))
		{
			return;
		}
		TrackedOpponent opponent = opponents.computeIfAbsent(npc, a -> new TrackedOpponent(a, tickCount));
		opponent.markPartyFighting();
		opponent.engage(tickCount);
	}

	void onDespawn(Actor actor)
	{
		opponents.remove(actor);
	}

	boolean isAttackingMe(TrackedOpponent opponent)
	{
		Player local = client.getLocalPlayer();
		return local != null && opponent.getActor().getInteracting() == local;
	}

	boolean isCurrentTarget(Actor actor)
	{
		Player local = client.getLocalPlayer();
		return local != null && local.getInteracting() == actor;
	}

	TrackedOpponent get(Actor actor)
	{
		return actor == null ? null : opponents.get(actor);
	}

	private TrackedOpponent track(Actor actor)
	{
		TrackedOpponent opponent = opponents.computeIfAbsent(actor, a -> new TrackedOpponent(a, tickCount));
		opponent.markMine();
		return opponent;
	}

	private boolean isBoss(Actor actor)
	{
		return actor instanceof NPC && (bossBar.isBoss((NPC) actor) || KnownBosses.isBoss((NPC) actor));
	}

	/**
	 * @return true if this actor can be fought: an attackable NPC, or another player where the game lets you attack
	 * players (and player bars are turned on)
	 */
	private boolean isAttackable(Actor actor)
	{
		if (actor instanceof NPC)
		{
			return isAttackable((NPC) actor);
		}
		if (actor instanceof Player)
		{
			return actor != client.getLocalPlayer() && config.showPlayers() && canAttackPlayers();
		}
		return false;
	}

	/**
	 * @return true where the game offers "Attack" on players: the Wilderness, PvP worlds, LMS and so on. Elsewhere,
	 * interacting with a player is following or trading, never a fight.
	 */
	boolean canAttackPlayers()
	{
		String[] options = client.getPlayerOptions();
		if (options == null)
		{
			return false;
		}
		for (String option : options)
		{
			if (option != null && "Attack".equalsIgnoreCase(Text.removeTags(option)))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * Filters out followers like pets, which interact with the player but cannot be fought.
	 */
	static boolean isAttackable(NPC npc)
	{
		NPCComposition composition = npc.getTransformedComposition();
		if (composition == null)
		{
			return false;
		}
		for (String action : composition.getActions())
		{
			if ("Attack".equals(action))
			{
				return true;
			}
		}
		return false;
	}
}
