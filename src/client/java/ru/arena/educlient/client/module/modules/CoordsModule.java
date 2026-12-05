package ru.arena.educlient.client.module.modules;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;

import ru.arena.educlient.client.module.HudModule;
import ru.arena.educlient.client.module.ModuleCategory;

/** Block coordinates and dimension, in the bottom-left corner. */
public class CoordsModule extends HudModule {
	public CoordsModule() {
		super("Coords", "Shows your block coordinates and dimension.", ModuleCategory.HUD, BOTTOM_LEFT, 4, -14);
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Minecraft client) {
		if (client.player == null) {
			return;
		}

		BlockPos pos = client.player.blockPosition();
		String dimension = client.level == null ? "?" : client.level.dimension().identifier().getPath();
		String text = "XYZ: " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ() + " (" + dimension + ")";
		int y = graphics.guiHeight() + offsetY();
		graphics.text(client.font, text, offsetX(), y, 0xFFFFFFFF, true);
	}
}
