package ru.arena.educlient.client.combat;

import java.util.Locale;

/**
 * Behaviour presets. Each profile is a coherent set of timing and rotation
 * values rather than a single switch, so the client behaves like a specific
 * kind of player on a specific kind of server.
 *
 * <p>All profiles are client-side simulation: they change how *this* client
 * aims and clicks in singleplayer and on servers you own. Nothing here bypasses
 * an anti-cheat check; it only shapes input timing.</p>
 */
public enum Profile {
	/** Human-like: slow accelerated rotations, reaction delay, miss chance. */
	LEGIT("Legit", 0.35f, 240.0f, 70.0f, 0.22f, 0.12f, 0.30f, 24, 4, true),
	/** Faster but still smooth: short reaction, small miss chance. */
	NEURO("Neuro", 0.55f, 420.0f, 140.0f, 0.10f, 0.05f, 0.12f, 14, 2, true),
	/** Aggressive: instant-ish tracking, no misses, tight timing. */
	FUNTIME("FunTime", 1.0f, 900.0f, 420.0f, 0.0f, 0.0f, 0.0f, 6, 0, false),
	/** Holy World: smooth but fast, no slowdowns, small jitter. */
	HOLY_WORLD("HolyWorld", 0.9f, 780.0f, 300.0f, 0.02f, 0.01f, 0.05f, 8, 1, false);

	private final String label;
	private final float speed;
	private final float maxTurnPerTick;
	private final float acceleration;
	private final float missChance;
	private final float jitter;
	private final float reactionJitter;
	private final int reactionTicks;
	private final int hitDelaySpread;
	private final boolean humanizer;

	Profile(String label, float speed, float maxTurnPerTick, float acceleration, float missChance,
			float jitter, float reactionJitter, int reactionTicks, int hitDelaySpread, boolean humanizer) {
		this.label = label;
		this.speed = speed;
		this.maxTurnPerTick = maxTurnPerTick;
		this.acceleration = acceleration;
		this.missChance = missChance;
		this.jitter = jitter;
		this.reactionJitter = reactionJitter;
		this.reactionTicks = reactionTicks;
		this.hitDelaySpread = hitDelaySpread;
		this.humanizer = humanizer;
	}

	public String label() {
		return label;
	}

	/** 0..1 multiplier on the configured rotation speed. */
	public float speed() {
		return speed;
	}

	/** Hard cap on degrees per tick, keeps the camera from snapping. */
	public float maxTurnPerTick() {
		return maxTurnPerTick;
	}

	/** Degrees per tick squared, how quickly the rotation ramps up. */
	public float acceleration() {
		return acceleration;
	}

	public float missChance() {
		return missChance;
	}

	/** Random aim offset in degrees applied per tick. */
	public float jitter() {
		return jitter;
	}

	public float reactionJitter() {
		return reactionJitter;
	}

	public int reactionTicks() {
		return reactionTicks;
	}

	public int hitDelaySpread() {
		return hitDelaySpread;
	}

	/** True when timing should be rounded to human-like values. */
	public boolean humanizer() {
		return humanizer;
	}

	@Override
	public String toString() {
		return label;
	}

	public static Profile byLabel(String label) {
		String needle = label.toLowerCase(Locale.ROOT);

		for (Profile profile : values()) {
			if (profile.label.toLowerCase(Locale.ROOT).equals(needle) || profile.name().toLowerCase(Locale.ROOT).equals(needle)) {
				return profile;
			}
		}

		return LEGIT;
	}
}
