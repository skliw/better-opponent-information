package com.betteropponentinfo;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemManager;

/**
 * Works out the damage of the player's attacks from their Hitpoints XP drops, which arrive as the attack starts,
 * and keeps it queued on the target until the hitsplats land.
 * <p>
 * Only single-target attacks: an AoE attack gives one XP drop for every target together, which can't be split.
 * Accessed only from the client thread.
 */
@Singleton
class QueuedDamageTracker
{
	private final Client client;
	private final ItemManager itemManager;
	private final XpMultipliers multipliers;
	private final QueuedHits hits;
	private final PartyQueuedDamage party;

	// How many game ticks a landed hit stays off the bar while the game's health bar catches up
	private static final int LANDED_HOLD_TICKS = 2;

	/**
	 * The player's hits that have landed but that the game's health bar may not show yet.
	 */
	private static final class Landed
	{
		int damage;
		int ratio;
		int tick;
	}

	private final Map<Actor, Landed> landed = new HashMap<>();

	private int lastHitpointsXp = -1;
	private int lastSpecEnergy = -1;

	@Inject
	QueuedDamageTracker(Client client, ItemManager itemManager, XpMultipliers multipliers,
		PartyQueuedDamage party)
	{
		this.party = party;
		this.client = client;
		this.itemManager = itemManager;
		this.multipliers = multipliers;
		this.hits = new QueuedHits(multipliers);
	}

	void onStatChanged(Skill skill, int xp)
	{
		if (skill != Skill.HITPOINTS)
		{
			return;
		}
		int previous = lastHitpointsXp;
		lastHitpointsXp = xp;
		if (previous < 0 || xp <= previous)
		{
			return;
		}

		Player local = client.getLocalPlayer();
		Actor target = local != null ? local.getInteracting() : null;
		if (!(target instanceof NPC || target instanceof Player) || isAreaAttack(local, target))
		{
			return;
		}

		int raw = QueuedHits.damageFromXp(xp - previous);
		int npcId = -1;
		double multiplier = 1;
		if (target instanceof NPC)
		{
			npcId = ((NPC) target).getId();
			multiplier = multipliers.get(npcId);
		}
		hits.add(target, npcId, raw, (int) Math.round(raw / multiplier), client.getTickCount());
		shareWithParty();
	}

	/**
	 * The player started an animation. A burst or barrage cast can show up just after its XP drop on the same tick, so
	 * anything queued on that tick is dropped again.
	 */
	void onAnimationChanged(Actor actor)
	{
		Player local = client.getLocalPlayer();
		if (actor == null || actor != local || actor.getAnimation() != AnimationID.ZAROS_VERTICAL_CASTING || !inMulti())
		{
			return;
		}
		if (hits.removeQueuedAt(client.getTickCount()))
		{
			shareWithParty();
		}
	}

	void onHitsplat(Actor actor, boolean mine, int amount)
	{
		if (mine)
		{
			hits.onHitsplat(actor, amount, client.getTickCount());
			if (amount > 0)
			{
				Landed hit = landed.get(actor);
				if (hit == null || hit.ratio != actor.getHealthRatio())
				{
					hit = new Landed();
					landed.put(actor, hit);
				}
				hit.damage += amount;
				hit.ratio = actor.getHealthRatio();
				hit.tick = client.getTickCount();
			}
			shareWithParty();
		}
	}

	void onGameTick()
	{
		int tick = client.getTickCount();
		landed.values().removeIf(hit -> tick - hit.tick > LANDED_HOLD_TICKS);
		hits.onTick(client.getTickCount());
		lastSpecEnergy = client.getVarpValue(VarPlayerID.SA_ENERGY);
		shareWithParty();
	}

	void onDespawn(Actor actor)
	{
		hits.remove(actor);
		landed.remove(actor);
	}

	/**
	 * Tell the party about queued damage on NPCs (players are never shared).
	 */
	private void shareWithParty()
	{
		Map<Integer, Integer> byIndex = new HashMap<>();
		hits.forEach((key, damage) ->
		{
			if (key instanceof NPC)
			{
				byIndex.merge(((NPC) key).getIndex(), damage, Integer::sum);
			}
		});
		party.share(byIndex);
	}

	/**
	 * Forget everything, for example on logging out or hopping. XP is re-read on the next XP update.
	 */
	void reset()
	{
		hits.clear();
		lastHitpointsXp = -1;
		landed.clear();
		lastSpecEnergy = -1;
	}

	/**
	 * @return damage from the player's hits that have just landed on this opponent but that the game's health bar doesn't
	 * show yet. Taking it off the bar stops it jumping back up between the queued damage clearing and the health bar
	 * updating. Zero once the health bar changes, or after a couple of ticks.
	 */
	int getLanded(Actor actor)
	{
		Landed hit = landed.get(actor);
		if (hit == null)
		{
			return 0;
		}
		if (actor.getHealthRatio() != hit.ratio)
		{
			landed.remove(actor);
			return 0;
		}
		return hit.damage;
	}

	/**
	 * @return damage on its way to this opponent
	 */
	int getQueued(Actor actor)
	{
		return hits.get(actor);
	}

	/**
	 * @return true if this attack can hit several targets in a multi-combat area, so its one XP drop can't be put on
	 * the target: Ancient burst and barrage spells, chinchompas, Venator bow bounces, the obligator, the Scythe of vitur against a
	 * small target (a big one takes every hit itself), and the Dinh's bulwark and dragon 2h sword special attacks
	 */
	private boolean isAreaAttack(Player local, Actor target)
	{
		if (!inMulti())
		{
			return false;
		}
		if (local.getAnimation() == AnimationID.ZAROS_VERTICAL_CASTING)
		{
			return true;
		}
		String weapon = weaponName();
		if (weapon.contains("chinchompa") || weapon.contains("venator bow") || weapon.contains("obligator"))
		{
			return true;
		}
		if (weapon.contains("scythe of vitur") && isSmall(target))
		{
			return true;
		}
		boolean usedSpec = lastSpecEnergy >= 0 && client.getVarpValue(VarPlayerID.SA_ENERGY) < lastSpecEnergy;
		return usedSpec && (weapon.contains("dinh's bulwark") || weapon.contains("dragon 2h sword"));
	}

	private boolean inMulti()
	{
		return client.getVarbitValue(VarbitID.MULTIWAY_INDICATOR) == 1;
	}

	/**
	 * @return true for a target one tile big: players, and NPCs of size 1
	 */
	private static boolean isSmall(Actor target)
	{
		if (target instanceof NPC)
		{
			NPCComposition composition = ((NPC) target).getTransformedComposition();
			return composition == null || composition.getSize() <= 1;
		}
		return true;
	}

	private String weaponName()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		if (worn == null)
		{
			return "";
		}
		Item weapon = worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		if (weapon == null || weapon.getId() <= 0)
		{
			return "";
		}
		return itemManager.getItemComposition(weapon.getId()).getName().toLowerCase(Locale.ROOT);
	}
}
