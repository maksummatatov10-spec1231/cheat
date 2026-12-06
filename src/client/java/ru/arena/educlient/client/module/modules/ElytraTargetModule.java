package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import ru.arena.educlient.client.combat.RotationController;
import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.module.CombatModule;
import ru.arena.educlient.client.module.ModuleCategory;

/**
 * Keeps the view on a target while flying with an elytra, so the next hit lands
 * the moment you pass through. This only turns the camera, it never fires the
 * firework or moves the player.
 */
public class ElytraTargetModule extends CombatModule {
	private final BoolSetting onlyFlying = register(new BoolSetting("onlyFlying", "Only while gliding", true));
	private final IntSetting leadTicks = register(new IntSetting("leadTicks", "Lead ticks", 4, 0, 20, 1));

	public ElytraTargetModule() {
		super("ElytraTarget", "Keeps the camera on the target while gliding, with velocity lead.",
				ModuleCategory.COMBAT);
	}

	public void tick(Minecraft client) {
		if (!allowedHere(client)) {
			rotation.reset();
			return;
		}

		Player player = client.player;

		if (onlyFlying.get() && !player.isFallFlying()) {
			rotation.release(player);
			return;
		}

		LivingEntity target = bestTarget(client);

		if (target == null) {
			rotation.release(player);
			return;
		}

		// Aim a few ticks ahead of the target's current position; at flight speed
		// a straight line is always behind.
		Vec3 predicted = RotationController.chestPoint(target)
				.add(target.getDeltaMovement().scale(leadTicks.getInt()));
		float[] angles = RotationController.lookAngles(player.getEyePosition(), predicted);

		float yawDelta = net.minecraft.util.Mth.wrapDegrees(angles[0] - player.getYRot());
		float pitchDelta = angles[1] - player.getXRot();
		float limit = profile().maxTurnPerTick() * Math.max(0.2f, rotationSpeed.getInt() / 100.0f);

		player.setYRot(player.getYRot() + net.minecraft.util.Mth.clamp(yawDelta, -limit, limit));
		player.setXRot(net.minecraft.util.Mth.clamp(player.getXRot() + net.minecraft.util.Mth.clamp(pitchDelta, -limit, limit),
				-90.0f, 90.0f));
	}
}
