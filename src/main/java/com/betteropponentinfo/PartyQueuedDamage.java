package com.betteropponentinfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.util.Text;

/**
 * Shares the player's queued damage with their party, and keeps what party members share.
 * Only party members running this plugin, on the same world, take part. Accessed only from the client thread.
 */
@Singleton
class PartyQueuedDamage
{
	private final Client client;
	private final PartyService partyService;
	// Off when the player turns sharing off; what was sent is then cleared
	private volatile boolean sharing = true;

	// What was last sent, by NPC index, so only changes are sent
	private final Map<Integer, Integer> sent = new HashMap<>();
	// Party member ID to NPC index to their queued damage
	private final Map<Long, Map<Integer, Remote>> received = new HashMap<>();
	// Colour slot per party member, in the order they were first seen, so colours don't change mid-fight
	private final Map<Long, Integer> slots = new HashMap<>();

	private static final class Remote
	{
		final int damage;
		final int tick;

		Remote(int damage, int tick)
		{
			this.damage = damage;
			this.tick = tick;
		}
	}

	@Inject
	PartyQueuedDamage(Client client, PartyService partyService)
	{
		this.client = client;
		this.partyService = partyService;
	}

	/**
	 * Send what changed in the player's own queued damage on NPCs.
	 *
	 * @param current queued damage by NPC index, right now
	 */
	void setSharing(boolean sharing)
	{
		this.sharing = sharing;
	}

	void share(Map<Integer, Integer> current)
	{
		if (!sharing)
		{
			// Tells members the damage is gone, then sends nothing more
			current = java.util.Collections.emptyMap();
		}
		if (!partyService.isInParty())
		{
			sent.clear();
			return;
		}
		int world = client.getWorld();
		for (Map.Entry<Integer, Integer> entry : current.entrySet())
		{
			if (!entry.getValue().equals(sent.get(entry.getKey())))
			{
				partyService.send(new QueuedHitUpdate(world, entry.getKey(), entry.getValue()));
				sent.put(entry.getKey(), entry.getValue());
			}
		}
		for (Iterator<Map.Entry<Integer, Integer>> it = sent.entrySet().iterator(); it.hasNext(); )
		{
			Map.Entry<Integer, Integer> entry = it.next();
			if (!current.containsKey(entry.getKey()))
			{
				// All landed
				partyService.send(new QueuedHitUpdate(world, entry.getKey(), 0));
				it.remove();
			}
		}
	}

	/**
	 * @return true if this was another member's damage on an NPC on this world, still on its way
	 */
	boolean onUpdate(QueuedHitUpdate update)
	{
		PartyMember local = partyService.getLocalMember();
		if (local != null && local.getMemberId() == update.getMemberId())
		{
			return false;
		}
		if (update.getWorld() != client.getWorld())
		{
			return false;
		}
		Map<Integer, Remote> member = received.computeIfAbsent(update.getMemberId(), id -> new HashMap<>());
		if (update.getDamage() <= 0)
		{
			member.remove(update.getNpcIndex());
		}
		else
		{
			member.put(update.getNpcIndex(), new Remote(update.getDamage(), client.getTickCount()));
			slots.computeIfAbsent(update.getMemberId(), id -> slots.size());
		}
		return update.getDamage() > 0;
	}

	/**
	 * Drop shared damage that stopped being updated, in case a "landed" message was missed.
	 */
	void onGameTick()
	{
		int tick = client.getTickCount();
		for (Map<Integer, Remote> member : received.values())
		{
			member.values().removeIf(remote -> tick - remote.tick > QueuedHits.TIMEOUT_TICKS);
		}
		if (!partyService.isInParty())
		{
			received.clear();
			slots.clear();
		}
	}

	void onDespawn(NPC npc)
	{
		for (Map<Integer, Remote> member : received.values())
		{
			member.remove(npc.getIndex());
		}
	}

	void clear()
	{
		sent.clear();
		received.clear();
		slots.clear();
	}

	/**
	 * @return party members' queued damage on this NPC, one part per member
	 */
	List<BarData.QueuedPart> partsFor(NPC npc)
	{
		if (received.isEmpty())
		{
			return Collections.emptyList();
		}
		List<BarData.QueuedPart> parts = new ArrayList<>(2);
		for (Map.Entry<Long, Map<Integer, Remote>> member : received.entrySet())
		{
			Remote remote = member.getValue().get(npc.getIndex());
			if (remote != null)
			{
				parts.add(new BarData.QueuedPart(remote.damage, slots.getOrDefault(member.getKey(), 0)));
			}
		}
		return parts;
	}

	boolean isInParty()
	{
		return partyService.isInParty();
	}

	/**
	 * @return true if a player with this name is in the RuneLite party
	 */
	boolean isMember(String name)
	{
		if (name == null || !partyService.isInParty())
		{
			return false;
		}
		String wanted = Text.toJagexName(name);
		for (PartyMember member : partyService.getMembers())
		{
			String display = member.getDisplayName();
			if (display != null && Text.toJagexName(display).equalsIgnoreCase(wanted))
			{
				return true;
			}
		}
		return false;
	}
}
