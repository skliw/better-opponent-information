package com.opponenthealthbars;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class OpponentHealthBarsPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(OpponentHealthBarsPlugin.class);
		RuneLite.main(args);
	}
}
