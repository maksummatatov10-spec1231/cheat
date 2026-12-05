package ru.arena.educlient.client.module.modules;

import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * Adds extra lines to item tooltips. Useful for learning how item components
 * (26.3's data-driven items) are read on the client.
 */
public class TooltipsModule extends Module {
	private final BoolSetting showDurability = register(new BoolSetting("durability", "Durability", true));

	public TooltipsModule() {
		super("Tooltips", "Extends item tooltips with extra information.", ModuleCategory.CLIENT);
	}

	public boolean showDurability() {
		return showDurability.get();
	}
}
