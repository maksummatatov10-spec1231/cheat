package ru.arena.educlient.client.config;

/**
 * RGB colour setting (alpha is always opaque) with HSV support for the
 * ClickGUI colour picker.
 */
public class ColorSetting extends Setting<Integer> {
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

	public String hex() {
		return String.format("#%06X", value & 0xFFFFFF);
	}

	public void setRgb(int r, int g, int b) {
		value = (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	/**
	 * Hue in degrees, 0..360, derived from the stored RGB. Saturation and value
	 * of a grey pixel are zero, so the picker keeps its own hue while the user
	 * drags into a corner; this getter is only the starting point.
	 */
	public float hue() {
		float r = red() / 255.0f;
		float g = green() / 255.0f;
		float b = blue() / 255.0f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float delta = max - min;

		if (delta < 1e-4f) {
			return 0.0f;
		}

		float hue;

		if (max == r) {
			hue = ((g - b) / delta) % 6.0f;
		} else if (max == g) {
			hue = (b - r) / delta + 2.0f;
		} else {
			hue = (r - g) / delta + 4.0f;
		}

		hue *= 60.0f;
		return hue < 0 ? hue + 360.0f : hue;
	}

	public float saturation() {
		int max = Math.max(red(), Math.max(green(), blue()));

		if (max == 0) {
			return 0.0f;
		}

		int min = Math.min(red(), Math.min(green(), blue()));
		return (max - min) / (float) max;
	}

	public float valueBrightness() {
		return Math.max(red(), Math.max(green(), blue())) / 255.0f;
	}

	/** Writes the colour from HSV; hue 0..360, saturation and value 0..1. */
	public void setHsv(float hue, float saturation, float value) {
		float h = (hue % 360.0f + 360.0f) % 360.0f / 60.0f;
		float s = clamp01(saturation);
		float v = clamp01(value);
		int sector = (int) Math.floor(h);
		float f = h - sector;

		float p = v * (1.0f - s);
		float q = v * (1.0f - s * f);
		float t = v * (1.0f - s * (1.0f - f));

		float r;
		float g;
		float b;

		switch (sector % 6) {
			case 0 -> {
				r = v;
				g = t;
				b = p;
			}
			case 1 -> {
				r = q;
				g = v;
				b = p;
			}
			case 2 -> {
				r = p;
				g = v;
				b = t;
			}
			case 3 -> {
				r = p;
				g = q;
				b = v;
			}
			case 4 -> {
				r = t;
				g = p;
				b = v;
			}
			default -> {
				r = v;
				g = p;
				b = q;
			}
		}

		setRgb(Math.round(r * 255), Math.round(g * 255), Math.round(b * 255));
	}

	/** Cycles through a vivid palette; the picker is the precise control. */
	@Override
	public void cycle() {
		int[] palette = {
				0xFF5555, 0xFF9A3C, 0xFFD75F, 0xA0FF4B, 0x4BFF7A, 0x3CFFC8,
				0x4BD2FF, 0x4B7CFF, 0x8A4BFF, 0xFF4BEA, 0xFF8FCB, 0xFFFFFF
		};

		int current = value & 0xFFFFFF;
		int index = 0;

		for (int i = 0; i < palette.length; i++) {
			if ((palette[i] & 0xFFFFFF) == current) {
				index = i;
				break;
			}
		}

		value = palette[(index + 1) % palette.length] & 0xFFFFFF;
	}

	@Override
	public String valueLabel() {
		return hex();
	}

	private static int clamp(int channel) {
		return Math.max(0, Math.min(255, channel));
	}

	private static float clamp01(float amount) {
		return Math.max(0.0f, Math.min(1.0f, amount));
	}
}
