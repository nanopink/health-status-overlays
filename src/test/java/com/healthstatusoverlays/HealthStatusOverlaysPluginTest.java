package com.healthstatusoverlays;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class HealthStatusOverlaysPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(HealthStatusOverlaysPlugin.class);
		RuneLite.main(args);
	}
}
