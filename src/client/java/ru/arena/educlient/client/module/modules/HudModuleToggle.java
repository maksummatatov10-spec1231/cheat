package ru.arena.educlient.client.module.modules;

import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * Master switch for the overlay (watermark, module list and the individual HUD
 * modules). Those modules still have to be enabled individually.
 */
public class HudModuleToggle extends Module {
	public HudModuleToggle() {
		super("HUD", "Master switch for the on-screen overlay.", ModuleCategory.CLIENT);
	}

	@Override
	public void init() {
		setEnabled(true);
	}
}
