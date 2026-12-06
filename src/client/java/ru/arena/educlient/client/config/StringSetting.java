package ru.arena.educlient.client.config;

import java.util.List;

/** Setting that cycles through a fixed list of text values. */
public class StringSetting extends Setting<String> {
	private final List<String> values;

	public StringSetting(String id, String label, String defaultValue, List<String> values) {
		super(id, label, defaultValue);
		this.values = List.copyOf(values);
	}

	public List<String> values() {
		return values;
	}

	@Override
	public void cycle() {
		int index = values.indexOf(value);
		value = values.get(index < 0 ? 0 : (index + 1) % values.size());
	}

	@Override
	public String valueLabel() {
		return value;
	}
}
