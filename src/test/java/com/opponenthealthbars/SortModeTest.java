package com.opponenthealthbars;

import static org.junit.Assert.assertEquals;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class SortModeTest
{
	private static BarData bar(String name, int hp, boolean boss, boolean target, int firstTick)
	{
		return BarData.builder().key(name).name(name).currentHp(hp).maxHp(100).boss(boss).target(target).firstTick(firstTick).build();
	}

	private static final BarData VASA = bar("Vasa", 80, true, false, 1);
	private static final BarData CRYSTAL = bar("Crystal", 30, false, true, 5);
	private static final BarData GUARD = bar("Guard", 60, false, false, 9);

	private static List<String> sorted(SortMode mode)
	{
		List<BarData> bars = new ArrayList<>(Arrays.asList(GUARD, CRYSTAL, VASA));
		bars.sort(BarDataBuilder.comparator(mode));
		List<String> names = new ArrayList<>();
		bars.forEach(b -> names.add(b.getName()));
		return names;
	}

	@Test
	public void bossesFirst()
	{
		assertEquals(Arrays.asList("Vasa", "Crystal", "Guard"), sorted(SortMode.BOSSES_FIRST));
	}

	@Test
	public void currentTargetFirst()
	{
		assertEquals(Arrays.asList("Crystal", "Guard", "Vasa"), sorted(SortMode.CURRENT_TARGET_FIRST));
	}

	@Test
	public void mostRecent()
	{
		assertEquals(Arrays.asList("Guard", "Crystal", "Vasa"), sorted(SortMode.MOST_RECENT));
	}

	@Test
	public void byHp()
	{
		assertEquals(Arrays.asList("Crystal", "Guard", "Vasa"), sorted(SortMode.LOWEST_HP));
		assertEquals(Arrays.asList("Vasa", "Guard", "Crystal"), sorted(SortMode.HIGHEST_HP));
	}
}
