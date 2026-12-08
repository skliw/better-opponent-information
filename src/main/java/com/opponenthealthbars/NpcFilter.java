package com.opponenthealthbars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * A list of NPCs typed by the player: names, NPC IDs, names with * wildcards, or /regular expressions/.
 * Entries go one per line or comma separated; a /regex/ takes its whole line, so it may contain commas.
 * Names and regexes ignore case. Immutable.
 */
final class NpcFilter
{
	static final NpcFilter EMPTY = new NpcFilter(Collections.emptySet(), Collections.emptyList(),
		Collections.emptyList());

	static final String HELP = "Names, NPC IDs, * wildcards (Vasa*) or /regex/, one per line or comma separated";

	private final Set<Integer> ids;
	private final List<Pattern> patterns;
	private final List<String> problems;

	private NpcFilter(Set<Integer> ids, List<Pattern> patterns, List<String> problems)
	{
		this.ids = ids;
		this.patterns = patterns;
		this.problems = problems;
	}

	static NpcFilter parse(String text)
	{
		if (text == null || text.trim().isEmpty())
		{
			return EMPTY;
		}
		Set<Integer> ids = new HashSet<>();
		List<Pattern> patterns = new ArrayList<>();
		List<String> problems = new ArrayList<>();
		for (String line : text.split("\\R"))
		{
			String trimmed = line.trim();
			if (trimmed.length() > 2 && trimmed.startsWith("/") && trimmed.endsWith("/"))
			{
				addRegex(trimmed.substring(1, trimmed.length() - 1), patterns, problems);
				continue;
			}
			for (String entry : trimmed.split(","))
			{
				addEntry(entry.trim(), ids, patterns, problems);
			}
		}
		return new NpcFilter(Collections.unmodifiableSet(ids), Collections.unmodifiableList(patterns),
			Collections.unmodifiableList(problems));
	}

	private static void addEntry(String entry, Set<Integer> ids, List<Pattern> patterns, List<String> problems)
	{
		if (entry.isEmpty())
		{
			return;
		}
		if (entry.length() > 2 && entry.startsWith("/") && entry.endsWith("/"))
		{
			addRegex(entry.substring(1, entry.length() - 1), patterns, problems);
			return;
		}
		if (entry.chars().allMatch(Character::isDigit))
		{
			try
			{
				ids.add(Integer.parseInt(entry));
			}
			catch (NumberFormatException e)
			{
				problems.add(entry + " isn't a valid NPC ID");
			}
			return;
		}
		patterns.add(wildcard(entry));
	}

	private static void addRegex(String regex, List<Pattern> patterns, List<String> problems)
	{
		try
		{
			patterns.add(Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
		}
		catch (PatternSyntaxException e)
		{
			problems.add("/" + regex + "/ isn't a valid regex: " + e.getDescription());
		}
	}

	/**
	 * A name where * stands for any text; the whole name must match.
	 */
	static Pattern wildcard(String entry)
	{
		StringBuilder regex = new StringBuilder();
		String[] parts = Breakpoints.normalizeName(entry).split("\\*", -1);
		for (int i = 0; i < parts.length; i++)
		{
			if (i > 0)
			{
				regex.append(".*");
			}
			if (!parts[i].isEmpty())
			{
				regex.append(Pattern.quote(parts[i]));
			}
		}
		return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
	}

	boolean isEmpty()
	{
		return ids.isEmpty() && patterns.isEmpty();
	}

	/**
	 * @param id the NPC's ID, or 0 or less if it has none (players)
	 */
	boolean matches(String name, int id)
	{
		if (id > 0 && ids.contains(id))
		{
			return true;
		}
		String normalized = Breakpoints.normalizeName(name);
		if (normalized.isEmpty())
		{
			return false;
		}
		for (Pattern pattern : patterns)
		{
			if (pattern.matcher(normalized).matches())
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * @return entries that couldn't be read, to show the player
	 */
	List<String> getProblems()
	{
		return problems;
	}

	/**
	 * @return true if an opponent passes an allow list (empty allows all) and isn't on a deny list
	 */
	static boolean allows(NpcFilter allow, NpcFilter deny, String name, int id)
	{
		return (allow.isEmpty() || allow.matches(name, id)) && !deny.matches(name, id);
	}
}
