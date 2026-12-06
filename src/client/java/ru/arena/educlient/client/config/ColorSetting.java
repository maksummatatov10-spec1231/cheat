package ru.arena.educlient.client.config;

/**
 * RGB colour setting (alpha is always opaque). The ClickGUI renders one cycle
 * button per channel; modules read {@link #argb()} directly.
 */
public class ColorSetting extends Setting<Integer> {
	private static final int STEP = 17;

	public ColorSetting(String id, String label, int rgb) {
		super(id, label, rgb & 0xFFFFFF);
	}

	/** Colour with a forced opaque alpha, ready for rendering. */
	public int argb() {
		return 0xFF000000 | (value & 0xFFFFFF);
	}

	public int red() {
		return (value >> 16) & 0xFF;
	}

	public int green() {
		return (value >> 8) & 0xFF;
	}

	public int blue() {
		return value & 0xFF;
	}

	public void setChannel(int channel, int amount) {
		int r = red();
		int g = green();
		int b = blue();

		switch (channel) {
			case 0 -> r = amount;
			case 1 -> g = amount;
			case 2 -> b = amount;
			default -> {
			}
		}

		value = (r << 16) | (g << 8) | b;
	}

	public int channel(int channel) {
		return switch (channel) {
			case 0 -> red();
			case 1 -> green();
			default -> blue();
		};
	}

	public String channelName(int channel) {
		return switch (channel) {
			case 0 -> "R";
			case 1 -> "G";
			default -> "B";
		};
	}

	/** Steps every channel at once; the GUI uses per-channel buttons instead. */
	@Override
	public void cycle() {
		int r = (red() / STEP + 1) % 16 * STEP;
		int g = (green() / STEP + 1) % 16 * STEP;
		int b = (blue() / STEP + 1) % 16 * STEP;
		value = (r << 16) | (g << 8) | b;
	}

	@Override
	public String valueLabel() {
		return String.format("#%06X", value & 0xFFFFFF);
	}
}
