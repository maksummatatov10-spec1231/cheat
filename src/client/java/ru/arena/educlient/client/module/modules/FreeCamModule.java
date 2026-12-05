package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * Detaches the camera from the player so you can photograph your own build.
 * The player entity does not move, fly or teleport: only the camera position
 * used by the renderer changes.
 */
public class FreeCamModule extends Module {
	private final IntSetting speed = register(new IntSetting("speed", "Speed", 2, 1, 8, 1));
	private final BoolSetting detachLook = register(new BoolSetting("detachLook", "Detached look", true));

	private boolean active;
	private Vec3 position = Vec3.ZERO;

	public FreeCamModule() {
		super("FreeCam", "Moves the camera independently for screenshots. Does not move the player.", ModuleCategory.RENDER);
	}

	@Override
	protected void onEnable() {
		Minecraft client = Minecraft.getInstance();

		if (client.player == null) {
			return;
		}

		position = client.player.getEyePosition();
		active = true;
	}

	@Override
	protected void onDisable() {
		active = false;
	}

	public boolean isActive() {
		return active;
	}

	public Vec3 position() {
		return position;
	}

	public boolean detachLook() {
		return detachLook.get();
	}

	/** Called once per tick from the client with the current WASD/space/shift state. */
	public void move(boolean forward, boolean back, boolean left, boolean right, boolean up, boolean down, float yaw, float pitch) {
		double step = speed.getInt() * 0.25;

		double dx = 0;
		double dy = 0;
		double dz = 0;

		double yawRad = Math.toRadians(yaw);

		if (forward) {
			dx -= Math.sin(yawRad) * step;
			dz += Math.cos(yawRad) * step;
		}

		if (back) {
			dx += Math.sin(yawRad) * step;
			dz -= Math.cos(yawRad) * step;
		}

		if (left) {
			dx -= Math.cos(yawRad) * step;
			dz -= Math.sin(yawRad) * step;
		}

		if (right) {
			dx += Math.cos(yawRad) * step;
			dz += Math.sin(yawRad) * step;
		}

		if (up) {
			dy += step;
		}

		if (down) {
			dy -= step;
		}

		position = position.add(dx, dy, dz);
	}
}
