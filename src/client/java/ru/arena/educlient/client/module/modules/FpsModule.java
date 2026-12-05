package ru.arena.educlient.client.module.modules;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import ru.arena.educlient.client.module.HudModule;
import ru.arena.educlient.client.module.ModuleCategory;

/** Top-left FPS counter. */
public class FpsModule extends HudModule {
	public FpsModule() {
		super("FPS", "Shows the current frame rate in the top-left corner.", ModuleCategory.HUD, TOP_LEFT, 4, 16);
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Minecraft client) {
		graphics.text(client.font, "FPS: " + client.getFps(), offsetX(), offsetY(), 0xFFFFFFFF, true);
	}
}
