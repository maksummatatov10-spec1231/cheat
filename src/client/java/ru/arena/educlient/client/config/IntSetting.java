package ru.arena.educlient.client.config;

/** Integer setting with a minimum, a maximum and a step; cycles back to min. */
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

	@Override
	public void cycle() {
		int next = value + step;
		value = next > max ? min : next;
	}

	/** Steps the value by {@code direction * step}, wrapping at the bounds. */
	public void step(int direction) {
		int next = value + direction * step;

		if (next > max) {
			next = min;
		} else if (next < min) {
			next = max;
		}

		value = next;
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
