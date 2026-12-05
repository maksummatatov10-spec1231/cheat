package ru.arena.educlient.client.module.modules;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;

import ru.arena.educlient.client.module.HudModule;
import ru.arena.educlient.client.module.ModuleCategory;

/** Shows which server you are on. */
public class ServerModule extends HudModule {
	public ServerModule() {
		super("Server", "Shows the address of the server you are playing on.", ModuleCategory.HUD, BOTTOM_RIGHT, -4, -14);
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Minecraft client) {
		if (client.player == null) {
			return;
		}

		ServerData server = client.getCurrentServer();
		String text = server != null ? server.ip : "Singleplayer";
		int width = client.font.width(text);
		int y = graphics.guiHeight() + offsetY();
		graphics.text(client.font, text, graphics.guiWidth() + offsetX() - width, y, 0xFFFFFFFF, true);
	}
}
