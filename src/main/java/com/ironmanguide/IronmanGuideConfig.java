package com.ironmanguide;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(IronmanGuidePlugin.GROUP)
public interface IronmanGuideConfig extends Config
{
	@ConfigItem(
		keyName = "showOverlay",
		name = "Show current step overlay",
		description = "Show the current guide step on screen, like Quest Helper",
		position = 1
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showNotes",
		name = "Show notes in overlay",
		description = "Include the step's location, notes and required items in the overlay",
		position = 2
	)
	default boolean showNotes()
	{
		return true;
	}

	@ConfigItem(
		keyName = "autoComplete",
		name = "Auto-complete steps",
		description = "Tick steps automatically when their skill level or quest requirement is met",
		position = 3
	)
	default boolean autoComplete()
	{
		return true;
	}
}
