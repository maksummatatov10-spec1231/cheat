package ru.arena.educlient.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

import ru.arena.educlient.EduClient;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleManager;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Dependency-free JSON config at {@code config/educlient.json}. Stores module
 * on/off states, key binds and setting values. Values are read from memory;
 * the file is only touched on load and save.
 */
public final class ClientConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(EduClient.MOD_ID + ".json");

	/** ClickGUI toggle key (SDL scancode, see InputConstants.KEY_*). */
	public static int clickGuiKey = -1;
	/** True when the ClickGUI key is a mouse button. */
	public static boolean clickGuiKeyMouse = false;

	private ClientConfig() {
	}

	public static void load() {
		if (Files.notExists(PATH)) {
			return;
		}

		try (Reader reader = Files.newBufferedReader(PATH)) {
			JsonObject root = GSON.fromJson(reader, JsonObject.class);

			if (root == null) {
				return;
			}

			if (root.has("clickGui") && root.get("clickGui").isJsonObject()) {
				JsonObject clickGui = root.getAsJsonObject("clickGui");
				clickGuiKey = getInt(clickGui, "key", clickGuiKey);
				clickGuiKeyMouse = getBool(clickGui, "mouse", clickGuiKeyMouse);
			}

			if (root.has("modules") && root.get("modules").isJsonObject()) {
				JsonObject modules = root.getAsJsonObject("modules");

				for (Module module : ModuleManager.all()) {
					if (!modules.has(module.name()) || !modules.get(module.name()).isJsonObject()) {
						continue;
					}

					JsonObject data = modules.getAsJsonObject(module.name());
					module.setEnabled(getBool(data, "enabled", module.isEnabled()));

					if (data.has("key")) {
						module.setKey(getInt(data, "key", module.key()), getBool(data, "keyMouse", module.keyIsMouse()));
					}

					if (data.has("settings") && data.get("settings").isJsonObject()) {
						JsonObject settings = data.getAsJsonObject("settings");

						for (Setting<?> setting : module.settings()) {
							if (settings.has(setting.id())) {
								apply(setting, settings.get(setting.id()));
							}
						}
					}
				}
			}
		} catch (IOException | JsonParseException | IllegalStateException e) {
			// Keep the user's file untouched so they can fix it; run with defaults.
			EduClient.LOGGER.error("Invalid config {}, using defaults", PATH, e);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> void apply(Setting<T> setting, com.google.gson.JsonElement element) {
		Object raw = null;

		if (element.isJsonPrimitive()) {
			if (element.getAsJsonPrimitive().isBoolean()) {
				raw = element.getAsBoolean();
			} else if (element.getAsJsonPrimitive().isNumber()) {
				raw = element.getAsInt();
			}
		}

		if (raw == null) {
			return;
		}

		try {
			setting.set((T) raw);
		} catch (ClassCastException ignored) {
			// Type mismatch between config and current setting: keep the default.
		}
	}

	private static int getInt(JsonObject object, String key, int fallback) {
		try {
			return object.has(key) ? object.get(key).getAsInt() : fallback;
		} catch (RuntimeException e) {
			return fallback;
		}
	}

	private static boolean getBool(JsonObject object, String key, boolean fallback) {
		try {
			return object.has(key) ? object.get(key).getAsBoolean() : fallback;
		} catch (RuntimeException e) {
			return fallback;
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();

		JsonObject clickGui = new JsonObject();
		clickGui.addProperty("key", clickGuiKey);
		clickGui.addProperty("mouse", clickGuiKeyMouse);
		root.add("clickGui", clickGui);

		JsonObject modules = new JsonObject();

		for (Module module : ModuleManager.all()) {
			JsonObject data = new JsonObject();
			data.addProperty("enabled", module.isEnabled());

			if (module.key() != -1) {
				data.addProperty("key", module.key());
				data.addProperty("keyMouse", module.keyIsMouse());
			}

			JsonObject settings = new JsonObject();

			for (Setting<?> setting : module.settings()) {
				Object value = setting.get();

				if (value instanceof Boolean bool) {
					settings.addProperty(setting.id(), bool);
				} else if (value instanceof Integer integer) {
					settings.addProperty(setting.id(), integer);
				}
			}

			if (!settings.isEmpty()) {
				data.add("settings", settings);
			}

			modules.add(module.name(), data);
		}

		root.add("modules", modules);

		try {
			Files.createDirectories(PATH.getParent());
			Path tmp = PATH.resolveSibling(PATH.getFileName() + ".tmp");

			try (Writer writer = Files.newBufferedWriter(tmp)) {
				GSON.toJson(root, writer);
			}

			try {
				Files.move(tmp, PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, PATH, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			EduClient.LOGGER.error("Could not save config {}", PATH, e);
		}
	}
}
