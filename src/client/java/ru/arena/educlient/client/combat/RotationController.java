package ru.arena.educlient.client.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;

import java.util.Random;

/**
 * Smooth aim: turns the player's view towards a target the way a human hand
 * would, not in one snap.
 *
 * <p>Per tick the controller computes the ideal yaw/pitch (optionally a point
 * in the future from the target's velocity), clamps how far the camera may move
 * to the profile's per-tick limit, ramps that limit up over time for the "hand
 * acceleration" feel, and adds a tiny random jitter. When nothing is targeted
 * the previous input is blended out so the custom rotation never fights the
 * real mouse.</p>
 */
public final class RotationController {
	private static final Random RANDOM = new Random();

	private float currentYaw;
	private float currentPitch;
	private float lastYawDelta;
	private boolean active;
	private int settleTicks;

	private RotationController() {
	}

	public static RotationController create() {
		return new RotationController();
	}

	/** True while a rotation is being applied; modules skip vanilla input then. */
	public boolean isActive() {
		return active;
	}

	public float yaw() {
		return currentYaw;
	}

	public float pitch() {
		return currentPitch;
	}

	public int settleTicks() {
		return settleTicks;
	}

	public void reset() {
		active = false;
		settleTicks = 0;
		lastYawDelta = 0;
		currentYaw = 0;
		currentPitch = 0;
	}

	/**
	 * Rotates the player towards {@code target}.
	 *
	 * @param target      entity to aim at
	 * @param profile     timing preset
	 * @param speed       user multiplier, 0..1
	 * @param predictive  aim at the target's future position
	 * @param aimPoint    aim slightly above the hitbox top (head) when true
	 * @return true when the camera can be considered "on target" this tick
	 */
	public boolean rotateTo(Player player, LivingEntity target, Profile profile, float speed, boolean predictive,
			boolean aimPoint, double reach) {
		Vec3 point = aimPoint ? headPoint(target) : chestPoint(target);

		if (predictive) {
			Vec3 velocity = target.getDeltaMovement();
			double lead = Mth.clamp(target.distanceTo(player) / Math.max(1.0, reach), 0.0, 1.0);
			point = point.add(velocity.scale(lead * 2.0));
		}

		float[] desired = lookAngles(player.getEyePosition(), point);
		float yawDelta = Mth.wrapDegrees(desired[0] - currentYaw);
		float pitchDelta = desired[1] - currentPitch;

		if (!active) {
			currentYaw = player.getYRot();
			currentPitch = player.getXRot();
			active = true;
		}

		// Human "hand acceleration": the first ticks turn slower than the later
		// ones, and the whole rotation is capped by the profile.
		float limit = Math.min(profile.maxTurnPerTick(), profile.acceleration() * (Math.abs(lastYawDelta) + 1.0f));
		limit *= Mth.clamp(speed, 0.05f, 1.0f) * profile.speed();

		float stepYaw = Mth.clamp(yawDelta, -limit, limit);
		float stepPitch = Mth.clamp(pitchDelta, -limit, limit);

		// Micro jitter, never more than a fraction of a degree for human profiles.
		float jitter = profile.jitter();

		if (jitter > 0.0f) {
			stepYaw += (RANDOM.nextFloat() - 0.5f) * jitter;
			stepPitch += (RANDOM.nextFloat() - 0.5f) * jitter;
		}

		currentYaw = Mth.wrapDegrees(currentYaw + stepYaw);
		currentPitch = Mth.clamp(currentPitch + stepPitch, -90.0f, 90.0f);
		lastYawDelta = stepYaw;

		player.setYRot(currentYaw);
		player.setXRot(currentPitch);
		settleTicks = 0;

		return Math.abs(yawDelta) < 3.0f && Math.abs(pitchDelta) < 3.0f;
	}

	/** Blends the view back to the mouse when no target is selected. */
	public void release(Player player) {
		if (!active) {
			return;
		}

		active = false;
		settleTicks++;

		if (settleTicks > 3) {
			lastYawDelta = 0;
		}
	}

	/** Yaw/pitch that points {@code from} at {@code to}. */
	public static float[] lookAngles(Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dy = to.y - from.y;
		double dz = to.z - from.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
		return new float[] {Mth.wrapDegrees(yaw), Mth.clamp(pitch, -90.0f, 90.0f)};
	}

	public static Vec3 chestPoint(LivingEntity entity) {
		return entity.position().add(0.0, entity.getBbHeight() * 0.65, 0.0);
	}

	public static Vec3 headPoint(LivingEntity entity) {
		return entity.getEyePosition();
	}

	/** Distance from the local player's eyes to the target's chest. */
	public static double distanceTo(Player player, LivingEntity target) {
		return player.getEyePosition().distanceTo(chestPoint(target));
	}

	/** Small helper the modules use to test whether a mouse button is held. */
	public static boolean isLeftClickHeld(Minecraft client) {
		return client.options.keyAttack.isDown();
	}
}
