package com.betteropponentinfo;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Holds the custom HP groups and saves them to the plugin's config as JSON.
 * <p>
 * Readers get an immutable snapshot that is never changed after it is published, so the client thread can draw
 * while the sidebar panel edits. Every change makes a fresh copy, applies it, saves it and publishes it.
 */
@Slf4j
@Singleton
class GroupStore
{
	static final String CONFIG_KEY = "groups";

	enum Change
	{
		/** Groups were added, removed, reordered or edited. */
		STRUCTURE,
		/** Only a frame size changed, from dragging. */
		SIZE
	}

	interface Listener
	{
		void groupsChanged(Change change, Object source);
	}

	private final ConfigManager configManager;
	private final Gson gson;
	private final List<Listener> listeners = new CopyOnWriteArrayList<>();

	private volatile List<HpGroup> groups = Collections.emptyList();
	private String lastJson;

	@Inject
	GroupStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	void addListener(Listener listener)
	{
		listeners.add(listener);
	}

	void removeListener(Listener listener)
	{
		listeners.remove(listener);
	}

	/**
	 * Load from config. Does nothing if the config still holds what this store last saved.
	 */
	synchronized void load()
	{
		String json = configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, CONFIG_KEY);
		if (Objects.equals(json, lastJson))
		{
			return;
		}
		lastJson = json;
		groups = Collections.unmodifiableList(parse(json));
		notifyListeners(Change.STRUCTURE, null);
	}

	/**
	 * @return the current groups. Treat as read-only.
	 */
	List<HpGroup> getGroups()
	{
		return groups;
	}

	HpGroup find(String id)
	{
		for (HpGroup group : groups)
		{
			if (group.getId().equals(id))
			{
				return group;
			}
		}
		return null;
	}

	/**
	 * Apply a change to a copy of the groups, save it and publish it.
	 *
	 * @param source passed to listeners so the editor can skip its own changes
	 */
	synchronized void update(Change change, Object source, Consumer<List<HpGroup>> mutator)
	{
		List<HpGroup> copy = parse(gson.toJson(groups.toArray(new HpGroup[0])));
		mutator.accept(copy);
		sanitize(copy);
		String json = gson.toJson(copy.toArray(new HpGroup[0]));
		lastJson = json;
		groups = Collections.unmodifiableList(copy);
		configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, CONFIG_KEY, json);
		notifyListeners(change, source);
	}

	/**
	 * Apply a change to one group, by ID.
	 */
	void updateGroup(String id, Change change, Object source, Consumer<HpGroup> mutator)
	{
		update(change, source, list ->
		{
			for (HpGroup group : list)
			{
				if (group.getId().equals(id))
				{
					mutator.accept(group);
					return;
				}
			}
		});
	}

	/**
	 * @return a deep copy of a group with a new ID, so it gets its own frame
	 */
	HpGroup duplicate(HpGroup group)
	{
		HpGroup copy = gson.fromJson(gson.toJson(group), HpGroup.class);
		copy.setId(UUID.randomUUID().toString());
		return copy;
	}

	static HpGroup newGroup()
	{
		HpGroup group = new HpGroup();
		group.setId(UUID.randomUUID().toString());
		return group;
	}

	private List<HpGroup> parse(String json)
	{
		if (json == null || json.isEmpty())
		{
			return new ArrayList<>();
		}
		try
		{
			HpGroup[] parsed = gson.fromJson(json, HpGroup[].class);
			List<HpGroup> result = parsed == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(parsed));
			sanitize(result);
			return result;
		}
		catch (JsonParseException e)
		{
			log.warn("Could not read HP groups, starting with none", e);
			return new ArrayList<>();
		}
	}

	/**
	 * Fill in anything missing or out of range, so the rest of the plugin can trust the data.
	 */
	static void sanitize(List<HpGroup> groups)
	{
		groups.removeIf(Objects::isNull);
		for (HpGroup group : groups)
		{
			if (group.getId() == null || group.getId().isEmpty())
			{
				group.setId(UUID.randomUUID().toString());
			}
			if (group.getName() == null)
			{
				group.setName("");
			}
			if (group.getMembers() == null)
			{
				group.setMembers(new ArrayList<>());
			}
			group.getMembers().removeIf(Objects::isNull);
			if (group.getSortMode() == null)
			{
				group.setSortMode(SortMode.MOST_RECENT);
			}
			if (group.getGrowDirection() == null)
			{
				group.setGrowDirection(GrowDirection.DOWN);
			}
			if (group.getLayout() == null)
			{
				group.setLayout(BarLayout.HORIZONTAL);
			}
			if (group.getAlignment() == null)
			{
				group.setAlignment(BarAlignment.CENTER);
			}
			if (group.getDeath() == null)
			{
				group.setDeath(DeathMode.KEEP);
			}
			if (group.getFadeMs() == 0)
			{
				group.setFadeMs(HpGroup.DEFAULT_FADE_MS);
			}
			group.setFadeMs(clamp(group.getFadeMs(), HpGroup.MIN_FADE_MS, HpGroup.MAX_FADE_MS));
			if (group.getNameplateStyle() == null)
			{
				group.setNameplateStyle(new BarOverrides());
			}
			if (group.getNameplates() == null)
			{
				group.setNameplates(GroupNameplates.DEFAULT);
			}
			if (group.getDefaults() == null)
			{
				group.setDefaults(new BarOverrides());
			}
			group.setMaxBars(clamp(group.getMaxBars(), HpGroup.MIN_MAX_BARS, HpGroup.MAX_MAX_BARS));
			group.setSpacing(clamp(group.getSpacing(), 0, 20));
			group.setKeepBarsSeconds(clamp(group.getKeepBarsSeconds(), HpGroup.MIN_KEEP_BARS_SECONDS, HpGroup.MAX_KEEP_BARS_SECONDS));
			group.setWidth(clamp(group.getWidth(), FrameLayout.MIN_BAR_WIDTH, FrameLayout.MAX_BAR_WIDTH));
			group.setUnitHeight(clamp(group.getUnitHeight(), FrameLayout.MIN_BAR_HEIGHT, FrameLayout.MAX_BAR_HEIGHT));

			for (GroupMember member : group.getMembers())
			{
				if (member.getName() == null)
				{
					member.setName("");
				}
				if (member.getMatch() == null)
				{
					member.setMatch(MemberMatch.NAME);
				}
				if (member.getOverrides() == null)
				{
					member.setOverrides(new BarOverrides());
				}
				member.setWidthPercent(clamp(member.getWidthPercent(), GroupMember.MIN_WIDTH_PERCENT, GroupMember.MAX_WIDTH_PERCENT));
				double weight = member.getHeightWeight();
				if (Double.isNaN(weight))
				{
					weight = 1;
				}
				member.setHeightWeight(Math.max(GroupMember.MIN_HEIGHT_WEIGHT, Math.min(GroupMember.MAX_HEIGHT_WEIGHT, weight)));
			}
		}
	}

	private void notifyListeners(Change change, Object source)
	{
		for (Listener listener : listeners)
		{
			listener.groupsChanged(change, source);
		}
	}

	private static int clamp(int value, int min, int max)
	{
		return Math.max(min, Math.min(max, value));
	}
}
