package ru.arena.educlient.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import ru.arena.educlient.client.EduClientClient;
import ru.arena.educlient.client.gui.ClickGuiScreen;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleManager;

/**
 * Boots a real client, opens the ClickGUI, toggles a module and saves
 * screenshots that the CI workflow uploads as build artifacts.
 *
 * <p>Run locally with {@code ./gradlew runClientGameTest} (needs a display, or
 * Xvfb on headless Linux).</p>
 */
public class EduClientClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitTick();
		context.takeScreenshot("educlient-title");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();

			context.runOnClient(client -> {
				if (ModuleManager.byName("FPS") != null) {
					ModuleManager.byName("FPS").setEnabled(true);
				}

				if (ModuleManager.byName("Coords") != null) {
					ModuleManager.byName("Coords").setEnabled(true);
				}
			});

			context.waitTicks(10);
			context.takeScreenshot("educlient-ingame-hud");

			// Press the real key bind (Right Shift by default) to prove the menu opens
			// through the normal input path, not just by calling setScreen().
			context.getInput().pressKey(EduClientClient.openKey());
			context.waitTicks(2);
			context.takeScreenshot("educlient-clickgui");

			boolean opened = context.computeOnClient(client -> client.gui.screen() instanceof ClickGuiScreen);

			if (!opened) {
				throw new AssertionError("ClickGUI did not open from the Right Shift key bind");
			}

			// Show the GlowESP sub-section with its colour/range/target settings.
			context.runOnClient(client -> {
				if (client.gui.screen() instanceof ClickGuiScreen gui) {
					Module glow = ModuleManager.byName("GlowESP");

					if (glow != null) {
						gui.openSettings(glow);
					}
				}
			});
			// Rendering happens per frame, ticks alone do not advance the GUI
			// animation; wait long enough for the expansion lerp to finish.
			context.waitTicks(40);
			context.takeScreenshot("educlient-glowesp-settings");

			// Open the inline HSV colour picker of the player colour setting.
			context.runOnClient(client -> {
				if (client.gui.screen() instanceof ClickGuiScreen gui) {
					gui.openColorPicker("GlowESP", "playerColor");
				}
			});
			context.waitTicks(6);
			context.takeScreenshot("educlient-colour-picker");
			context.runOnClient(client -> {
				if (client.gui.screen() instanceof ClickGuiScreen gui) {
					gui.closeColorPicker();
				}
			});

			Module freeCam = ModuleManager.byName("FreeCam");

			if (freeCam != null) {
				context.runOnClient(client -> freeCam.setEnabled(true));
				context.waitTicks(5);
				context.takeScreenshot("educlient-freecam");
				context.runOnClient(client -> freeCam.setEnabled(false));
			}

			// Leave the GUI first: the world context closes right after the test
			// returns, so no screen may still be open when the level unloads.
			context.runOnClient(client -> {
				if (client.gui.screen() instanceof ClickGuiScreen) {
					client.gui.setScreen(null);
				}
			});
			context.waitTicks(4);
		}
	}
}
