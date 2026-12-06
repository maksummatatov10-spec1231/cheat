package ru.arena.educlient.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import ru.arena.educlient.EduClient;
import ru.arena.educlient.client.config.ClientConfig;
import ru.arena.educlient.client.gui.ClickGuiScreen;
import ru.arena.educlient.client.hud.ModuleHud;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleManager;
import ru.arena.educlient.client.module.modules.ClickGuiModule;
import ru.arena.educlient.client.module.modules.CoordsModule;
import ru.arena.educlient.client.module.modules.FpsModule;
import ru.arena.educlient.client.module.modules.FreeCamModule;
import ru.arena.educlient.client.module.modules.FullBrightModule;
import ru.arena.educlient.client.module.modules.HudModuleToggle;
import ru.arena.educlient.client.module.modules.NoBobbingModule;
import ru.arena.educlient.client.module.modules.PlaytimeModule;
import ru.arena.educlient.client.module.modules.ElytraTargetModule;
import ru.arena.educlient.client.module.modules.GlowEspModule;
import ru.arena.educlient.client.module.modules.KillAuraModule;
import ru.arena.educlient.client.module.modules.MaceAuraModule;
import ru.arena.educlient.client.module.modules.TriggerBotModule;
import ru.arena.educlient.client.module.modules.PlayerEspModule;
import ru.arena.educlient.client.module.modules.ServerModule;
import ru.arena.educlient.client.module.modules.TooltipsModule;

/**
 * Client entrypoint: registers modules, the ClickGUI key bind, the HUD element
 * and the per-tick update loop.
 */
public class EduClientClient implements ClientModInitializer {
	private static KeyMapping openClickGui;

	@Override
	public void onInitializeClient() {
		registerModules();
		ClientConfig.load();
		ModuleManager.initAll();

		KeyMapping.Category category = KeyMapping.Category.register(EduClient.id("main"));

		int key = ClientConfig.clickGuiKey != -1
				? ClientConfig.clickGuiKey
				: InputConstants.KEY_RSHIFT;

		openClickGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.educlient.clickgui",
				InputConstants.Type.KEYBOARD,
				key,
				category
		));

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, EduClient.id("module_hud"), ModuleHud::extract);

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);

		EduClient.LOGGER.info("{} {} initialised (Minecraft {})", EduClient.MOD_NAME, "1.0.0", EduClient.TARGET_MC);
	}

	/** Exposed for the client gametest, which presses the real "open menu" bind. */
	public static KeyMapping openKey() {
		return openClickGui;
	}

	private void registerModules() {
		ModuleManager.register(new KillAuraModule());
		ModuleManager.register(new TriggerBotModule());
		ModuleManager.register(new ElytraTargetModule());
		ModuleManager.register(new MaceAuraModule());

		ModuleManager.register(new ClickGuiModule());
		ModuleManager.register(new HudModuleToggle());
		ModuleManager.register(new TooltipsModule());

		ModuleManager.register(new FpsModule());
		ModuleManager.register(new CoordsModule());
		ModuleManager.register(new PlaytimeModule());
		ModuleManager.register(new ServerModule());

		ModuleManager.register(new FullBrightModule());
		ModuleManager.register(new FreeCamModule());
		ModuleManager.register(new PlayerEspModule());
		ModuleManager.register(new GlowEspModule());
		ModuleManager.register(new NoBobbingModule());
	}

	private void onEndTick(Minecraft client) {
		while (openClickGui.consumeClick()) {
			// Only open in-game and never over another screen (chat, inventory...).
			if (client.player == null || client.gui.screen() != null) {
				continue;
			}

			client.gui.setScreen(new ClickGuiScreen());
		}

		if (ModuleManager.byName("PlayerESP") instanceof PlayerEspModule esp && esp.isEnabled()) {
			esp.tick(client);
		}

		if (ModuleManager.byName("GlowESP") instanceof GlowEspModule glow && glow.isEnabled()) {
			glow.tick(client);
		}

		tickCombat(client);

		if (ModuleManager.byName("FreeCam") instanceof FreeCamModule freeCam && freeCam.isActive() && client.player != null) {
			freeCam.move(
					client.options.keyUp.isDown(),
					client.options.keyDown.isDown(),
					client.options.keyLeft.isDown(),
					client.options.keyRight.isDown(),
					client.options.keyJump.isDown(),
					client.options.keyShift.isDown(),
					client.player.getYRot(),
					client.player.getXRot()
			);
		}
	}

	/** Runs the combat modules; each one no-ops outside a local world. */
	private void tickCombat(Minecraft client) {
		if (ModuleManager.byName("KillAura") instanceof KillAuraModule killAura && killAura.isEnabled()) {
			killAura.tick(client);
		}

		if (ModuleManager.byName("TriggerBot") instanceof TriggerBotModule triggerBot && triggerBot.isEnabled()) {
			triggerBot.tick(client);
		}

		if (ModuleManager.byName("ElytraTarget") instanceof ElytraTargetModule elytra && elytra.isEnabled()) {
			elytra.tick(client);
		}

		if (ModuleManager.byName("MaceAura") instanceof MaceAuraModule maceAura && maceAura.isEnabled()) {
			maceAura.tick(client);
		}
	}

	/** Shutdown hook registered from the client mixin, restores options the modules changed. */
	public static void shutdown() {
		for (Module module : ModuleManager.all()) {
			if (module instanceof FullBrightModule fullBright) {
				fullBright.restore();
			}

			if (module.isEnabled()) {
				module.setEnabled(false);
			}
		}

		ClientConfig.save();
	}

	public static void notifyPlayer(Minecraft client, String text) {
		if (client.player != null) {
			client.player.sendOverlayMessage(Component.literal(text));
		}
	}
}
