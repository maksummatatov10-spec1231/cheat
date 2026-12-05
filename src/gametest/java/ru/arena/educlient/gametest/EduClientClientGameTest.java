package ru.arena.educlient.gametest;

import net.minecraft.client.Minecraft;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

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

			context.runOnClient(client -> client.gui.setScreen(new ClickGuiScreen()));
			context.waitTick();
			context.takeScreenshot("educlient-clickgui");

			Module freeCam = ModuleManager.byName("FreeCam");

			if (freeCam != null) {
				context.runOnClient(client -> freeCam.setEnabled(true));
				context.waitTicks(5);
				context.takeScreenshot("educlient-freecam");
				context.runOnClient(client -> freeCam.setEnabled(false));
			}

			context.runOnClient(client -> client.gui.setScreen(null));
			context.waitTick();
		}

		Minecraft.getInstance().getFps();
	}
}
