package com.betteropponentinfo;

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

/**
 * Keeps the set of NPCs the player is fighting, fed by the plugin's event handlers.
 * Accessed only from the client thread.
 */
@Singleton
class OpponentTracker
{
	private static final int NO_ANIMATION = -1;

	private final Client client;
	private final BossBar bossBar;

	// Insertion order is the order opponents were first fought
	private final Map<NPC, TrackedOpponent> opponents = new LinkedHashMap<>();

	@Getter
	private int tickCount;

	@Inject
	OpponentTracker(Client client, BossBar bossBar)
	{
		this.client = client;
		this.bossBar = bossBar;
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
	 * This only tracks the NPC; its bar shows once an attack actually happens.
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
			// Interacting also covers talking and following, so only attackable NPCs are tracked
			if (target instanceof NPC && isAttackable((NPC) target))
			{
				TrackedOpponent opponent = track((NPC) target);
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
		if (target == local && source instanceof NPC && isAttackable((NPC) source) && !bossBar.isBoss((NPC) source))
		{
			track((NPC) source).engage(tickCount);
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

		// A tracked NPC attacking the player. Bosses were never tracked as attackers, so this can't reveal focus.
		TrackedOpponent opponent = get(actor);
		if (opponent != null && actor.getInteracting() == local && !isBoss(actor))
		{
			opponent.markAttacked();
		}
	}

	void onHitsplat(Actor actor, boolean mine)
	{
		if (mine && actor instanceof NPC)
		{
			TrackedOpponent opponent = track((NPC) actor);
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

	void onDespawn(NPC npc)
	{
		opponents.remove(npc);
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

	private TrackedOpponent get(Actor actor)
	{
		return actor instanceof NPC ? opponents.get(actor) : null;
	}

	private TrackedOpponent track(NPC npc)
	{
		return opponents.computeIfAbsent(npc, n -> new TrackedOpponent(n, tickCount));
	}

	private boolean isBoss(Actor actor)
	{
		return actor instanceof NPC && bossBar.isBoss((NPC) actor);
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
