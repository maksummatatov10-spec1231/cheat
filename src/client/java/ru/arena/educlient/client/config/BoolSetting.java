package ru.arena.educlient.client.config;

/** On/off setting rendered as a cycle button in the ClickGUI. */
public class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, String label, boolean defaultValue) {
		super(id, label, defaultValue);
	}

	@Override
	public void cycle() {
		value = !value;
	}

	@Override
	public String valueLabel() {
		return value ? "ON" : "OFF";
	}
}
