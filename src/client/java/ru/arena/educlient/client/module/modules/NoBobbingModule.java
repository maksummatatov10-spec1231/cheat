package ru.arena.educlient.client.module.modules;

import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * Turns off view bobbing while enabled. The renderer checks this module once per
 * frame, which keeps the mixin (if any is needed for your version) trivial.
 */
public class NoBobbingModule extends Module {
	public NoBobbingModule() {
		super("NoBobbing", "Disables view bobbing while enabled. Visual only.", ModuleCategory.RENDER);
	}
}
