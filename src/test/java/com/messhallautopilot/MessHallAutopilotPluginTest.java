package com.messhallautopilot;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class MessHallAutopilotPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(MessHallAutopilotPlugin.class);
		RuneLite.main(args);
	}
}
