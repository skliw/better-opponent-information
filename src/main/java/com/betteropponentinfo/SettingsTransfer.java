package com.betteropponentinfo;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;

/**
 * Turns the plugin's settings and groups into JSON to share or edit, and back. Colours are written as "#AARRGGBB"
 * so they can be edited by hand. Settings left out of an import go back to their defaults, so an import always gives
 * exactly the shared setup.
 * <p>
 * Things that only make sense on one PC aren't included: Preview, frame positions, and learned XP bonuses.
 */
@Singleton
class SettingsTransfer
{
	static final String FORMAT = "better-opponent-information";
	static final int VERSION = 1;

	private static final List<String> COLOR_FIELDS = Arrays.asList("lowHealthColor", "healthColor", "backgroundColor",
		"borderColor", "extraBarColor", "textColor", "queuedColor");

	/** Shared config keys and their types, in the order they are written. */
	private static final Map<String, Class<?>> KEYS = new LinkedHashMap<>();

	static
	{
		// Behaviour
		KEYS.put("autoPreview", Boolean.class);
		KEYS.put("showBars", Boolean.class);
		KEYS.put("replaceBossBar", Boolean.class);
		KEYS.put("shareQueuedDamage", Boolean.class);
		KEYS.put(BetterOpponentInfoConfig.KEEP_BARS_KEY, Integer.class);
		KEYS.put("queuedDamage", Boolean.class);
		KEYS.put("showPlayers", Boolean.class);
		KEYS.put("lookupPlayerHp", Boolean.class);
		KEYS.put("partyQueuedDamage", Boolean.class);
		KEYS.put("showPartyTargets", Boolean.class);
		KEYS.put("partyColor", Color.class);
		// Default group
		KEYS.put("multiCombat", Boolean.class);
		KEYS.put("trackMode", TrackMode.class);
		KEYS.put("sortMode", SortMode.class);
		KEYS.put("maxBars", Integer.class);
		KEYS.put("layout", BarLayout.class);
		KEYS.put("growDirection", GrowDirection.class);
		KEYS.put("barSpacing", Integer.class);
		KEYS.put(BetterOpponentInfoConfig.BAR_WIDTH_KEY, Integer.class);
		KEYS.put(BetterOpponentInfoConfig.BAR_HEIGHT_KEY, Integer.class);
		KEYS.put(BetterOpponentInfoConfig.BREAKPOINTS_KEY, String.class);
		// Defaults for all bars
		KEYS.put("shape", BarShape.class);
		KEYS.put("colorMode", ColorMode.class);
		KEYS.put("borderWidth", Integer.class);
		KEYS.put("healthColor", Color.class);
		KEYS.put("lowHealthColor", Color.class);
		KEYS.put("backgroundColor", Color.class);
		KEYS.put("borderColor", Color.class);
		KEYS.put("queuedDamageColor", Color.class);
		KEYS.put("extraBarColor", Color.class);
		KEYS.put("extraBarHeight", Integer.class);
		KEYS.put("textColor", Color.class);
		KEYS.put("textShadow", Boolean.class);
		KEYS.put("breakpointGap", Integer.class);
		KEYS.put("markerPosition", TextPosition.class);
		KEYS.put("namePosition", TextPosition.class);
		KEYS.put("levelPosition", TextPosition.class);
		KEYS.put("hpPosition", TextPosition.class);
		KEYS.put("queuedPosition", TextPosition.class);
		KEYS.put("queuedText", QueuedTextMode.class);
		KEYS.put("queuedTextColored", Boolean.class);
		KEYS.put("hpDisplay", HpDisplay.class);
		KEYS.put("font", BarFont.class);
		KEYS.put("customFont", String.class);
		KEYS.put("nameTextSize", Integer.class);
		KEYS.put("hpTextSize", Integer.class);

		KEYS.put(BetterOpponentInfoConfig.BAR_ALLOW_KEY, String.class);
		KEYS.put(BetterOpponentInfoConfig.BAR_DENY_KEY, String.class);

		KEYS.put("nameplates", Boolean.class);
		KEYS.put("nameplateShowFor", NameplateTarget.class);
		KEYS.put(BetterOpponentInfoConfig.NAMEPLATE_ALLOW_KEY, String.class);
		KEYS.put(BetterOpponentInfoConfig.NAMEPLATE_DENY_KEY, String.class);
		KEYS.put("nameplateHideFull", Boolean.class);
		KEYS.put("nameplateHover", Boolean.class);
		KEYS.put("nameplateSelfShow", SelfNameplateMode.class);
		KEYS.put("playerNameplates", Boolean.class);
		KEYS.put("nameplateOthers", OtherPlayersMode.class);
		KEYS.put("nameplateSelfOwnSize", Boolean.class);
		KEYS.put("nameplateSelfAnchor", NameplateAnchor.class);
		KEYS.put("nameplateSelfOffset", Integer.class);
		KEYS.put("nameplateSelfWidth", Integer.class);
		KEYS.put("nameplateSelfHeight", Integer.class);
		KEYS.put("nameplateSelfAutoSize", Boolean.class);
		KEYS.put("keepMyGameHpBar", Boolean.class);
		KEYS.put("keepPlayersGameHpBars", Boolean.class);
		KEYS.put("keepNpcGameHpBars", Boolean.class);
		KEYS.put("nameplateDeath", DeathMode.class);
		KEYS.put("nameplateFadeMs", Integer.class);
		KEYS.put("nameplateSelf", Boolean.class);
		KEYS.put("hideGameHpBars", Boolean.class);
		KEYS.put("nameplateAnchor", NameplateAnchor.class);
		KEYS.put("nameplateOffset", Integer.class);
		KEYS.put("nameplateWidth", Integer.class);
		KEYS.put("nameplateHeight", Integer.class);
		KEYS.put("nameplateStack", Boolean.class);
		KEYS.put("nameplateClearIcons", Boolean.class);
		KEYS.put("nameplateAutoSize", Boolean.class);
		KEYS.put("growToFit", Boolean.class);
		KEYS.put("barDeath", DeathMode.class);
		KEYS.put("barFadeMs", Integer.class);
		KEYS.put("shrinkText", Boolean.class);
	}

	/** An import that couldn't be read; the message says why, in plain words. */
	static class ImportException extends Exception
	{
		ImportException(String message)
		{
			super(message);
		}
	}

	private void exportStyle(JsonObject root, String name, String key)
	{
		BarOverrides style = BetterOpponentInfoPlugin.parseNameplateStyle(compactGson,
			configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, key));
		if (!style.isEmpty())
		{
			JsonObject styleJson = gson.toJsonTree(style).getAsJsonObject();
			convertOverrideColors(styleJson, true);
			root.add(name, styleJson);
		}
	}

	/**
	 * @return the style object called name in an import, null if there is none, adding to problems if it can't be read
	 */
	private BarOverrides parseStyle(JsonObject root, String name, String what, List<String> problems)
	{
		JsonElement styleJson = root.get(name);
		if (styleJson == null || styleJson.isJsonNull())
		{
			return null;
		}
		if (!styleJson.isJsonObject())
		{
			problems.add("\"" + name + "\" must be an object: { ... }");
			return null;
		}
		try
		{
			JsonObject copy = styleJson.deepCopy().getAsJsonObject();
			convertOverrideColors(copy, false);
			return gson.fromJson(copy, BarOverrides.class);
		}
		catch (JsonParseException | IllegalArgumentException | IllegalStateException e)
		{
			problems.add(what + " couldn't be read: " + shortMessage(e));
			return null;
		}
	}

	private void applyStyle(String key, BarOverrides style)
	{
		if (style == null || style.isEmpty())
		{
			configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, key);
		}
		else
		{
			configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, key, compactGson.toJson(style));
		}
	}

	/** A checked import, ready to apply. */
	static final class Parsed
	{
		final Map<String, Object> settings;
		final List<HpGroup> groups;
		/** The nameplate style, or null for none. */
		final BarOverrides nameplateStyle;
		/** The style of the player's own nameplate, or null for none. */
		final BarOverrides selfStyle;
		/** The style of other players' nameplates, or null for none. */
		final BarOverrides othersStyle;
		/** The HP bars card's style, or null for none. */
		final BarOverrides barsStyle;

		Parsed(Map<String, Object> settings, List<HpGroup> groups, BarOverrides nameplateStyle, BarOverrides selfStyle,
			BarOverrides othersStyle, BarOverrides barsStyle)
		{
			this.barsStyle = barsStyle;
			this.othersStyle = othersStyle;
			this.nameplateStyle = nameplateStyle;
			this.selfStyle = selfStyle;
			this.settings = settings;
			this.groups = groups;
		}
	}

	private final ConfigManager configManager;
	private final GroupStore groupStore;
	private final Gson gson;
	// For saving to config, without line breaks
	private final Gson compactGson;

	@Inject
	SettingsTransfer(ConfigManager configManager, GroupStore groupStore, Gson gson)
	{
		this.configManager = configManager;
		this.groupStore = groupStore;
		this.gson = gson.newBuilder().setPrettyPrinting().disableHtmlEscaping().create();
		this.compactGson = gson;
	}

	/**
	 * @return every shared setting that isn't at its default, and all groups, as readable JSON
	 */
	String export()
	{
		JsonObject root = new JsonObject();
		root.addProperty("format", FORMAT);
		root.addProperty("version", VERSION);

		JsonObject settings = new JsonObject();
		for (Map.Entry<String, Class<?>> entry : KEYS.entrySet())
		{
			String key = entry.getKey();
			if (configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, key) == null)
			{
				continue;
			}
			Object value = configManager.getConfiguration(BetterOpponentInfoConfig.GROUP, key, entry.getValue());
			JsonElement json = toJson(value);
			if (json != null)
			{
				settings.add(key, json);
			}
		}
		root.add("settings", settings);

		exportStyle(root, "nameplateStyle", BetterOpponentInfoConfig.NAMEPLATE_STYLE_KEY);
		exportStyle(root, "nameplateSelfStyle", BetterOpponentInfoConfig.SELF_STYLE_KEY);
		exportStyle(root, "nameplateOthersStyle", BetterOpponentInfoConfig.OTHERS_STYLE_KEY);
		exportStyle(root, "barsStyle", BetterOpponentInfoConfig.BARS_STYLE_KEY);

		JsonArray groups = gson.toJsonTree(groupStore.getGroups().toArray(new HpGroup[0])).getAsJsonArray();
		for (JsonElement group : groups)
		{
			convertGroupColors(group.getAsJsonObject(), true);
		}
		root.add("groups", groups);
		return gson.toJson(root);
	}

	/**
	 * Read and check JSON from {@link #export()}, without changing anything.
	 */
	Parsed parse(String text) throws ImportException
	{
		if (text == null || text.trim().isEmpty())
		{
			throw new ImportException("There's nothing to import. Copy some exported settings first.");
		}
		JsonObject root;
		try
		{
			JsonElement element = new JsonParser().parse(text.trim());
			if (!element.isJsonObject())
			{
				throw new ImportException("This isn't exported Better Opponent Information settings.");
			}
			root = element.getAsJsonObject();
		}
		catch (JsonParseException | IllegalStateException e)
		{
			throw new ImportException("The text isn't valid JSON: " + shortMessage(e));
		}

		JsonElement format = root.get("format");
		if (format == null || !format.isJsonPrimitive() || !FORMAT.equals(format.getAsString()))
		{
			throw new ImportException("This isn't exported Better Opponent Information settings (\"format\" is missing"
				+ " or wrong).");
		}
		JsonElement version = root.get("version");
		if (version != null && version.isJsonPrimitive() && version.getAsInt() > VERSION)
		{
			throw new ImportException("These settings come from a newer version of the plugin. Update the plugin first.");
		}

		List<String> problems = new ArrayList<>();
		Map<String, Object> settings = new LinkedHashMap<>();
		JsonElement settingsJson = root.get("settings");
		if (settingsJson != null && settingsJson.isJsonObject())
		{
			for (Map.Entry<String, JsonElement> entry : settingsJson.getAsJsonObject().entrySet())
			{
				Class<?> type = KEYS.get(entry.getKey());
				if (type == null)
				{
					problems.add("Unknown setting \"" + entry.getKey() + "\"");
					continue;
				}
				try
				{
					settings.put(entry.getKey(), fromJson(entry.getValue(), type));
				}
				catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e)
				{
					problems.add("\"" + entry.getKey() + "\": " + describe(type));
				}
			}
		}

		List<HpGroup> groups = new ArrayList<>();
		JsonElement groupsJson = root.get("groups");
		if (groupsJson != null && !groupsJson.isJsonNull())
		{
			if (!groupsJson.isJsonArray())
			{
				problems.add("\"groups\" must be a list: [ ... ]");
			}
			else
			{
				JsonArray copy = groupsJson.deepCopy().getAsJsonArray();
				try
				{
					for (JsonElement group : copy)
					{
						if (group.isJsonObject())
						{
							convertGroupColors(group.getAsJsonObject(), false);
						}
					}
					HpGroup[] parsed = gson.fromJson(copy, HpGroup[].class);
					if (parsed != null)
					{
						groups.addAll(Arrays.asList(parsed));
					}
				}
				catch (JsonParseException | IllegalArgumentException | IllegalStateException e)
				{
					problems.add("A group couldn't be read: " + shortMessage(e));
				}
			}
		}

		BarOverrides nameplateStyle = parseStyle(root, "nameplateStyle", "The nameplate style", problems);
		BarOverrides selfStyle = parseStyle(root, "nameplateSelfStyle", "Your nameplate's style", problems);
		BarOverrides othersStyle = parseStyle(root, "nameplateOthersStyle", "Other players' nameplate style", problems);
		BarOverrides barsStyle = parseStyle(root, "barsStyle", "The HP bars style", problems);

		if (!problems.isEmpty())
		{
			throw new ImportException("Nothing was changed. Fix these and try again:\n- " + String.join("\n- ", problems));
		}

		GroupStore.sanitize(groups);
		// Unknown enum names read as null; sanitize fills those in. Two groups can't share a frame.
		Set<String> ids = new HashSet<>();
		for (HpGroup group : groups)
		{
			if (!ids.add(group.getId()))
			{
				group.setId(UUID.randomUUID().toString());
				ids.add(group.getId());
			}
		}
		return new Parsed(settings, groups, nameplateStyle, selfStyle, othersStyle, barsStyle);
	}

	/**
	 * Replace the current settings and groups with an import.
	 */
	void apply(Parsed parsed, Object source)
	{
		for (Map.Entry<String, Class<?>> entry : KEYS.entrySet())
		{
			Object value = parsed.settings.get(entry.getKey());
			if (value == null)
			{
				configManager.unsetConfiguration(BetterOpponentInfoConfig.GROUP, entry.getKey());
			}
			else
			{
				configManager.setConfiguration(BetterOpponentInfoConfig.GROUP, entry.getKey(), value);
			}
		}
		applyStyle(BetterOpponentInfoConfig.NAMEPLATE_STYLE_KEY, parsed.nameplateStyle);
		applyStyle(BetterOpponentInfoConfig.SELF_STYLE_KEY, parsed.selfStyle);
		applyStyle(BetterOpponentInfoConfig.OTHERS_STYLE_KEY, parsed.othersStyle);
		applyStyle(BetterOpponentInfoConfig.BARS_STYLE_KEY, parsed.barsStyle);
		groupStore.update(GroupStore.Change.STRUCTURE, source, list ->
		{
			list.clear();
			list.addAll(parsed.groups);
		});
	}

	// Values

	private static JsonElement toJson(Object value)
	{
		if (value == null)
		{
			return null;
		}
		if (value instanceof Color)
		{
			return new JsonPrimitive(hex(((Color) value).getRGB()));
		}
		if (value instanceof Enum)
		{
			return new JsonPrimitive(((Enum<?>) value).name());
		}
		if (value instanceof Boolean)
		{
			return new JsonPrimitive((Boolean) value);
		}
		if (value instanceof Number)
		{
			return new JsonPrimitive((Number) value);
		}
		return new JsonPrimitive(value.toString());
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Object fromJson(JsonElement json, Class<?> type)
	{
		if (json == null || json.isJsonNull())
		{
			return null;
		}
		if (!json.isJsonPrimitive())
		{
			throw new IllegalArgumentException();
		}
		JsonPrimitive p = json.getAsJsonPrimitive();
		if (type == Boolean.class)
		{
			if (!p.isBoolean())
			{
				throw new IllegalArgumentException();
			}
			return p.getAsBoolean();
		}
		if (type == Integer.class)
		{
			if (!p.isNumber())
			{
				throw new IllegalArgumentException();
			}
			return p.getAsInt();
		}
		if (type == Color.class)
		{
			return new Color(parseColor(p.getAsString()), true);
		}
		if (type.isEnum())
		{
			return Enum.valueOf((Class<? extends Enum>) type, p.getAsString().trim().toUpperCase());
		}
		return p.getAsString();
	}

	private static String describe(Class<?> type)
	{
		if (type == Boolean.class)
		{
			return "must be true or false";
		}
		if (type == Integer.class)
		{
			return "must be a whole number";
		}
		if (type == Color.class)
		{
			return "must be a colour like \"#FF00A050\" (alpha, red, green, blue) or \"#00A050\"";
		}
		if (type.isEnum())
		{
			List<String> names = new ArrayList<>();
			for (Object constant : type.getEnumConstants())
			{
				names.add(((Enum<?>) constant).name());
			}
			return "must be one of " + String.join(", ", names);
		}
		return "must be text";
	}

	static String hex(int argb)
	{
		return String.format("#%08X", argb);
	}

	/**
	 * @return ARGB from "#AARRGGBB" or "#RRGGBB" (opaque)
	 */
	static int parseColor(String text)
	{
		String s = text.trim();
		if (s.startsWith("#"))
		{
			s = s.substring(1);
		}
		if (s.length() == 6)
		{
			return 0xFF000000 | Integer.parseInt(s, 16);
		}
		if (s.length() == 8)
		{
			return (int) Long.parseLong(s, 16);
		}
		throw new IllegalArgumentException("Bad colour " + text);
	}

	/**
	 * Group colours are saved as numbers; show them as hex in exports, and read either back.
	 */
	private static void convertGroupColors(JsonObject group, boolean toHex)
	{
		List<JsonObject> overrides = new ArrayList<>();
		addObject(overrides, group.get("defaults"));
		addObject(overrides, group.get("nameplateStyle"));
		JsonElement members = group.get("members");
		if (members != null && members.isJsonArray())
		{
			for (JsonElement member : members.getAsJsonArray())
			{
				if (member.isJsonObject())
				{
					addObject(overrides, member.getAsJsonObject().get("overrides"));
				}
			}
		}
		for (JsonObject o : overrides)
		{
			convertOverrideColors(o, toHex);
		}
	}

	/**
	 * Colours in one set of overrides: numbers in config, hex in exports.
	 */
	private static void convertOverrideColors(JsonObject o, boolean toHex)
	{
		for (String field : COLOR_FIELDS)
		{
			JsonElement value = o.get(field);
			if (value == null || !value.isJsonPrimitive())
			{
				continue;
			}
			JsonPrimitive p = value.getAsJsonPrimitive();
			if (toHex && p.isNumber())
			{
				o.addProperty(field, hex(p.getAsInt()));
			}
			else if (!toHex && p.isString())
			{
				o.addProperty(field, parseColor(p.getAsString()));
			}
		}
	}

	private static void addObject(List<JsonObject> list, JsonElement element)
	{
		if (element != null && element.isJsonObject())
		{
			list.add(element.getAsJsonObject());
		}
	}

	private static String shortMessage(Exception e)
	{
		String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
		// Gson's messages name Java classes; keep the useful start
		int cut = message.indexOf(" See https");
		return cut > 0 ? message.substring(0, cut) : message;
	}

	/** @return the shared keys, for tests */
	static Set<String> keys()
	{
		return Collections.unmodifiableSet(KEYS.keySet());
	}
}
