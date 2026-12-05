package com.betteropponentinfo;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class BetterOpponentInfoPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(BetterOpponentInfoPlugin.class);
		RuneLite.main(args);
	}
}
