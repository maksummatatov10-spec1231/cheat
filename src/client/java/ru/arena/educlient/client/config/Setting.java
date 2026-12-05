package ru.arena.educlient.client.config;

/**
 * One value exposed in the ClickGUI next to a module. Settings are cycle-based
 * on purpose: every control in the GUI is a plain vanilla {@code Button}, which
 * keeps the screen portable across Minecraft GUI refactors.
 */
public abstract class Setting<T> {
	private final String id;
	private final String label;
	protected T value;

	protected Setting(String id, String label, T defaultValue) {
		this.id = id;
		this.label = label;
		this.value = defaultValue;
	}

	public String id() {
		return id;
	}

	public String label() {
		return label;
	}

	public T get() {
		return value;
	}

	public void set(T value) {
		this.value = value;
	}

	/** Advance to the next allowed value (called when the GUI button is pressed). */
	public abstract void cycle();

	/** Short human-readable value, e.g. {@code 12} or {@code ON}. */
	public abstract String valueLabel();
}
