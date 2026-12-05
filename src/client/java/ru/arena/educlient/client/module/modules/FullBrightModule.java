package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;

import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * Client-side brightness boost. Remembers the previous gamma value and puts it
 * back when switched off, so the user's video settings never stay modified.
 */
public class FullBrightModule extends Module {
	private double previousGamma = 1.0;
	private boolean applied;

	public FullBrightModule() {
		super("FullBright", "Lifts client-side brightness so caves are visible. Purely visual.", ModuleCategory.RENDER);
	}

	@Override
	protected void onEnable() {
		Minecraft client = Minecraft.getInstance();
		previousGamma = client.options.gamma().get();
		client.options.gamma().set(10.0);
		applied = true;
	}

	@Override
	protected void onDisable() {
		if (applied) {
			Minecraft.getInstance().options.gamma().set(previousGamma);
			applied = false;
		}
	}

	/** Called on client shutdown so the original value is always restored. */
	public void restore() {
		setEnabled(false);
	}
}
