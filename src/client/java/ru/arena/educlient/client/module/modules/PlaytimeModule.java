package ru.arena.educlient.client.module.modules;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import ru.arena.educlient.client.module.HudModule;
import ru.arena.educlient.client.module.ModuleCategory;

/** In-game day counter and total ticks. */
public class PlaytimeModule extends HudModule {
	public PlaytimeModule() {
		super("Playtime", "Shows the current in-game day and total ticks.", ModuleCategory.HUD, TOP_RIGHT, -4, 4);
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Minecraft client) {
		if (client.level == null) {
			return;
		}

		long ticks = client.level.getGameTime();
		String text = "Day " + (ticks / 24000L) + " | " + ticks + "t";
		int width = client.font.width(text);
		graphics.text(client.font, text, graphics.guiWidth() + offsetX() - width, offsetY(), 0xFFFFFFFF, true);
	}
}
