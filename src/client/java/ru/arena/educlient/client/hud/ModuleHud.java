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

	/** Smoothed watermark slide-in, 0..1. */
	private static float watermarkProgress;
	private static long lastFrameNanos = -1;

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

	/** Seconds since the previous HUD frame, clamped so tab-outs do not jump. */
	private static float frameDelta() {
		long now = System.nanoTime();

		if (lastFrameNanos < 0) {
			lastFrameNanos = now;
			return 0.016f;
		}

		float delta = (now - lastFrameNanos) / 1_000_000_000.0f;
		lastFrameNanos = now;
		return Math.min(delta, 0.1f);
	}

	/** Scales the alpha channel of an ARGB colour by {@code factor} (0..1). */
	private static int fade(int argb, float factor) {
		int alpha = Math.round(((argb >>> 24) & 0xFF) * factor);
		return (alpha << 24) | (argb & 0xFFFFFF);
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

		float delta = frameDelta();

		// Watermark slides in from the right and fades in on world join.
		watermarkProgress = Math.min(1.0f, watermarkProgress + delta * 2.0f);
		float eased = 1.0f - (1.0f - watermarkProgress) * (1.0f - watermarkProgress);

		String watermark = EduClient.MOD_NAME + " " + EduClient.TARGET_MC;
		int baseX = graphics.guiWidth() - 4 - client.font.width(watermark);
		int slide = Math.round((1.0f - eased) * 40.0f);
		graphics.text(client.font, watermark, baseX + slide, 2, fade(0xFF55FFFF, eased), true);

		// Array list of active modules, top-right under the watermark.
		int y = 14;

		for (Module module : ModuleManager.all()) {
			if (!module.isEnabled() || module instanceof HudModuleToggle) {
				continue;
			}

			String name = module.name();

			if (!(module instanceof HudModule)) {
				graphics.text(client.font, name, graphics.guiWidth() - 4 - client.font.width(name) + slide, y,
						fade(0xFF55FF55, eased), true);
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
