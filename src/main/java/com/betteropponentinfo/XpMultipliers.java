package com.betteropponentinfo;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.gameval.NpcID;
import net.runelite.client.config.ConfigManager;

/**
 * Bonus XP multipliers per NPC ID, so damage worked out from XP isn't too high on NPCs that give extra XP.
 * <p>
 * Comes from a bundled table, made from the OSRS Wiki's monster data, and for NPCs it doesn't cover, from what the
 * plugin learns by comparing XP drops with the hits that land. Learned values are saved. NPCs whose bonus XP scales
 * with a raid are worked out by {@link ScaledXpBonus} instead.
 */
@Slf4j
@Singleton
class XpMultipliers implements QueuedHits.Learner
{
	static final String CONFIG_KEY = "learnedXpMultipliers";
	private static final String TABLE = "xp_multipliers.json";
	// Bonus XP comes in steps of 2.5%
	private static final double STEP = 0.025;
	private static final double MIN_SAMPLE = 0.9;
	private static final double MAX_SAMPLE = 4;
	// After this many samples, older ones count for less, so a changed XP rate is picked up
	private static final int MAX_WEIGHT = 20;
	// Awakened Desert Treasure II bosses share their normal IDs but give more bonus XP; they are told apart by
	// their combat level, which is over this
	private static final int AWAKENED_COMBAT = 1000;
	private static final Map<Integer, Double> AWAKENED = new HashMap<>();

	static
	{
		AWAKENED.put(NpcID.LEVIATHAN, 2.875);
		AWAKENED.put(NpcID.VARDORVIS, 1.95);
		AWAKENED.put(NpcID.VARDORVIS_BASE_POSTQUEST, 1.95);
	}

	private final ConfigManager configManager;
	private final Gson gson;

	private Map<Integer, Double> table = Collections.emptyMap();
	/** NPC ID to {sum of samples, number of samples}. */
	private final Map<Integer, double[]> learned = new HashMap<>();

	@Inject
	XpMultipliers(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	void load()
	{
		table = loadTable();
		learned.clear();
		String json = configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, CONFIG_KEY);
		if (json != null && !json.isEmpty())
		{
			try
			{
				JsonObject saved = gson.fromJson(json, JsonObject.class);
				if (saved != null)
				{
					for (Map.Entry<String, JsonElement> e : saved.entrySet())
					{
						JsonArray pair = e.getValue().getAsJsonArray();
						double count = pair.get(1).getAsDouble();
						if (pair.size() == 2 && count > 0)
						{
							learned.put(Integer.parseInt(e.getKey()), new double[]{pair.get(0).getAsDouble(), count});
						}
					}
				}
			}
			catch (RuntimeException e)
			{
				log.debug("Could not read learned XP multipliers", e);
			}
		}
	}

	private Map<Integer, Double> loadTable()
	{
		try (InputStream in = XpMultipliers.class.getResourceAsStream(TABLE))
		{
			if (in == null)
			{
				return Collections.emptyMap();
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
			{
				JsonObject object = gson.fromJson(reader, JsonObject.class);
				Map<Integer, Double> map = new HashMap<>();
				if (object != null)
				{
					for (Map.Entry<String, JsonElement> e : object.entrySet())
					{
						map.put(Integer.parseInt(e.getKey()), e.getValue().getAsDouble());
					}
				}
				return map;
			}
		}
		catch (Exception e)
		{
			log.debug("Could not read the XP multiplier table", e);
			return Collections.emptyMap();
		}
	}

	/**
	 * @return the NPC's bonus XP multiplier from the table, or null if the table doesn't have it
	 */
	Double known(int npcId, int combatLevel)
	{
		if (combatLevel > AWAKENED_COMBAT && AWAKENED.containsKey(npcId))
		{
			return AWAKENED.get(npcId);
		}
		Double fromTable = table.get(npcId);
		return fromTable != null && fromTable > 0 ? fromTable : null;
	}

	/**
	 * @return the bonus XP multiplier learned for this NPC, or 1 if nothing has been learned
	 */
	double learned(int npcId)
	{
		double[] sample = learned.get(npcId);
		return sample != null ? snap(sample[0] / sample[1]) : 1;
	}

	@Override
	public void learn(int npcId, int damageFromXp, int damageLanded)
	{
		double ratio = sample(damageFromXp, damageLanded);
		if (Double.isNaN(ratio))
		{
			return;
		}
		double[] sample = learned.computeIfAbsent(npcId, id -> new double[2]);
		if (sample[1] >= MAX_WEIGHT)
		{
			sample[0] = sample[0] / sample[1] * (MAX_WEIGHT - 1);
			sample[1] = MAX_WEIGHT - 1;
		}
		sample[0] += ratio;
		sample[1]++;
		configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, CONFIG_KEY, gson.toJson(learned));
	}

	/**
	 * @return the multiplier one hit suggests, or NaN if the hit doesn't make sense (another target was probably hit)
	 */
	static double sample(int damageFromXp, int damageLanded)
	{
		if (damageLanded <= 0)
		{
			return Double.NaN;
		}
		double ratio = damageFromXp / (double) damageLanded;
		return ratio < MIN_SAMPLE || ratio > MAX_SAMPLE ? Double.NaN : Math.max(1, ratio);
	}

	static double snap(double multiplier)
	{
		return Math.max(1, Math.round(multiplier / STEP) * STEP);
	}

	void forgetLearned()
	{
		learned.clear();
		configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, CONFIG_KEY);
	}
}
