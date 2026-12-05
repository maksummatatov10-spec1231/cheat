package ru.arena.educlient.client.module;

import ru.arena.educlient.client.config.Setting;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for every feature of the client. A module has a name, a category,
 * an on/off switch, an optional key bind and a list of settings that the ClickGUI
 * renders automatically.
 *
 * <p>Module names are hard-coded rather than translated so the same string can be
 * used for config keys, command names and GUI labels.</p>
 *
 * <p>Inspired by the module architecture of LiquidBounce (GPL-3.0) but written
 * from scratch for this project; no LiquidBounce code is copied.</p>
 */
public abstract class Module {
	private final String name;
	private final String description;
	private final ModuleCategory category;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	private int key = -1;
	private boolean keyIsMouse;

	protected Module(String name, String description, ModuleCategory category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public final String name() {
		return name;
	}

	public final String description() {
		return description;
	}

	public final ModuleCategory category() {
		return category;
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}

		this.enabled = enabled;

		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	public final int key() {
		return key;
	}

	public final boolean keyIsMouse() {
		return keyIsMouse;
	}

	public final void setKey(int key, boolean mouse) {
		this.key = key;
		this.keyIsMouse = mouse;
	}

	public final void clearKey() {
		this.key = -1;
		this.keyIsMouse = false;
	}

	protected final <T extends Setting<?>> T register(T setting) {
		settings.add(setting);
		return setting;
	}

	public final List<Setting<?>> settings() {
		return settings;
	}

	/** Called once the module is switched on. */
	protected void onEnable() {
	}

	/** Called once the module is switched off. Must undo whatever onEnable did. */
	protected void onDisable() {
	}

	/** Called once at client start-up for every module. */
	public void init() {
	}
}
