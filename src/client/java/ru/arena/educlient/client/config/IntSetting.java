package ru.arena.educlient.client.config;

/** Integer setting with a minimum, a maximum and a step. */
public class IntSetting extends Setting<Integer> {
	private final int min;
	private final int max;
	private final int step;

	public IntSetting(String id, String label, int defaultValue, int min, int max, int step) {
		super(id, label, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	public int getInt() {
		return value;
	}

	/** Sets the value, clamped into the allowed range. */
	public void set(int amount) {
		value = Math.max(min, Math.min(max, amount));
	}

	public void step(int direction) {
		int next = value + direction * step;
		value = Math.max(min, Math.min(max, next));
	}

	@Override
	public void cycle() {
		int next = value + step;
		value = next > max ? min : next;
	}

	@Override
	public String valueLabel() {
		return Integer.toString(value);
	}

	public int min() {
		return min;
	}

	public int max() {
		return max;
	}
}
