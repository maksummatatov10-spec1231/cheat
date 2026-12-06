package ru.arena.educlient.client.combat;

import java.util.Random;

/**
 * Decides *when* a hit is allowed. Vanilla already gates attacks on the
 * cooldown, so the timer only shapes the acceptable window on top of it:
 * a minimum cooldown the user configures, a small random spread per hit and an
 * occasional "miss" that the humanizer profile converts into a skipped click.
 */
public final class AttackTimer {
	private static final Random RANDOM = new Random();

	private final Profile profile;
	private final float minCps;
	private final float maxCps;
	private final int clickJitterMs;
	private long nextAllowedAt;
	private int missStreak;

	public AttackTimer(Profile profile, float minCps, float maxCps, int clickJitterMs) {
		this.profile = profile;
		this.minCps = Math.max(0.1f, minCps);
		this.maxCps = Math.max(this.minCps, maxCps);
		this.clickJitterMs = Math.max(0, clickJitterMs);
	}

	/** True when the elapsed time since the last accepted hit allows a click. */
	public boolean canClick() {
		return System.currentTimeMillis() >= nextAllowedAt;
	}

	/**
	 * Registers a click: computes the next allowed moment from the CPS window and
	 * the profile's hit-delay spread.
	 */
	public void onClick() {
		float cps = minCps + RANDOM.nextFloat() * (maxCps - minCps);
		long interval = (long) (1000.0f / cps);
		int jitter = clickJitterMs > 0 ? RANDOM.nextInt(clickJitterMs + 1) : 0;
		int spread = profile.hitDelaySpread() > 0 ? RANDOM.nextInt(profile.hitDelaySpread() + 1) : 0;
		nextAllowedAt = System.currentTimeMillis() + interval + jitter + spread;
	}

	/** True when the humanizer wants this click skipped. */
	public boolean shouldMiss() {
		if (!profile.humanizer() || profile.missChance() <= 0.0f) {
			missStreak = 0;
			return false;
		}

		if (missStreak > 0) {
			missStreak--;
			return true;
		}

		if (RANDOM.nextFloat() < profile.missChance()) {
			missStreak = 1 + RANDOM.nextInt(2);
			return true;
		}

		return false;
	}

	public int reactionTicks() {
		int base = profile.reactionTicks();

		if (base <= 0) {
			return 0;
		}

		float spread = profile.reactionJitter();
		return base + Math.round((RANDOM.nextFloat() - 0.5f) * 2.0f * spread * base);
	}
}
