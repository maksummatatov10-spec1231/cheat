package ru.arena.educlient.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import ru.arena.educlient.EduClient;
import ru.arena.educlient.client.module.HudModule;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleManager;
import ru.arena.educlient.client.module.modules.HudModuleToggle;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the watermark, the active-module array list and every enabled
 * {@link HudModule}. Registered once with {@code HudElementRegistry}.
 */
public final class ModuleHud {
	private static final HudModuleToggle MASTER = findMaster();
	private static final List<HudModule> ELEMENTS = findElements();

	private ModuleHud() {
	}

	private static HudModuleToggle findMaster() {
		for (Module module : ModuleManager.all()) {
			if (module instanceof HudModuleToggle master) {
				return master;
			}
		}

		return null;
	}

	private static List<HudModule> findElements() {
		List<HudModule> result = new ArrayList<>();

		for (Module module : ModuleManager.all()) {
			if (module instanceof HudModule hud && !(module instanceof HudModuleToggle)) {
				result.add(hud);
			}
		}

		return result;
	}

	/** Registered with {@code HudElementRegistry}; runs every frame. */
	public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft client = Minecraft.getInstance();

		// F1 (hide HUD) is handled by the game; skip drawing in that case.
		if (client.player == null || client.gui.hud.isHidden()) {
			return;
		}

		if (MASTER != null && !MASTER.isEnabled()) {
			return;
		}

		String watermark = EduClient.MOD_NAME + " " + EduClient.TARGET_MC;
		graphics.text(client.font, watermark, graphics.guiWidth() - 4 - client.font.width(watermark), 2, 0xFF55FFFF, true);

		// Array list of active modules, top-right under the watermark.
		int y = 14;

		for (Module module : ModuleManager.all()) {
			if (!module.isEnabled() || module instanceof HudModuleToggle) {
				continue;
			}

			String name = module.name();

			if (!(module instanceof HudModule)) {
				graphics.text(client.font, name, graphics.guiWidth() - 4 - client.font.width(name), y, 0xFF55FF55, true);
				y += 10;
			}
		}

		for (HudModule element : ELEMENTS) {
			if (element.isEnabled()) {
				element.extract(graphics, deltaTracker, client);
			}
		}
	}
}
