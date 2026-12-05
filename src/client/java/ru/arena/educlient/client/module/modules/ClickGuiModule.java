package ru.arena.educlient.client.module.modules;

import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * The ClickGUI is opened by the key bind registered in the client entrypoint.
 * This module exists so the menu shows up in the module list and can be turned
 * off from the GUI or from the config file.
 */
public class ClickGuiModule extends Module {
	public ClickGuiModule() {
		super("ClickGUI", "The menu you are looking at. Default key: Right Shift.", ModuleCategory.CLIENT);
	}

	@Override
	public void init() {
		setEnabled(true);
	}
}
