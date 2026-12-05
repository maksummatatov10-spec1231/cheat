package ru.arena.educlient.client.module;

import ru.arena.educlient.EduClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registry of all modules. Modules are created in the client entrypoint, which
 * keeps the order stable for the GUI and the config file.
 */
public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();

	private ModuleManager() {
	}

	public static void register(Module module) {
		MODULES.add(module);
	}

	public static List<Module> all() {
		return Collections.unmodifiableList(MODULES);
	}

	public static List<Module> byCategory(ModuleCategory category) {
		List<Module> result = new ArrayList<>();

		for (Module module : MODULES) {
			if (module.category() == category) {
				result.add(module);
			}
		}

		return result;
	}

	public static Module byName(String name) {
		for (Module module : MODULES) {
			if (module.name().equalsIgnoreCase(name)) {
				return module;
			}
		}

		return null;
	}

	public static int enabledCount() {
		int count = 0;

		for (Module module : MODULES) {
			if (module.isEnabled()) {
				count++;
			}
		}

		return count;
	}

	public static void initAll() {
		for (Module module : MODULES) {
			module.init();
		}

		EduClient.LOGGER.info("Registered {} modules", MODULES.size());
	}
}
