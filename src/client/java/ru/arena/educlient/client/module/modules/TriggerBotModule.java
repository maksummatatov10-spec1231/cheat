package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import ru.arena.educlient.client.combat.RotationController;
import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.module.CombatModule;
import ru.arena.educlient.client.module.ModuleCategory;

import java.util.List;

/** Attacks whatever the crosshair is on, with a reaction delay and optional crits. */
public class TriggerBotModule extends CombatModule {
	private final BoolSetting requireHurtTime = register(new BoolSetting("requireHurtTime", "Wait for hurt time", false));
	private final BoolSetting swing = register(new BoolSetting("swing", "Swing hand", true));
	private final IntSetting reaction = register(new IntSetting("reaction", "Reaction (ticks)", 2, 0, 20, 1));

	private int reactionTicks;

	public TriggerBotModule() {
		super("TriggerBot", "Hits the entity under the crosshair after a short reaction delay.",
				ModuleCategory.COMBAT);
	}

	public void tick(Minecraft client) {
		if (!allowedHere(client)) {
			return;
		}

		Player player = client.player;
		refreshTimer(8, 12);

		LivingEntity target = crosshairTarget(client);

		if (target == null) {
			reactionTicks = 0;
			return;
		}

		if (reactionTicks < reaction.getInt()) {
			reactionTicks++;
			return;
		}

		if (!timer.canClick() || player.getAttackStrengthScale(0.5f) < 0.92f) {
			return;
		}

		if (!ru.arena.educlient.client.combat.TargetManager.passesChecks(player, target, critsOnly,
				onlyVisible.get(), requireHurtTime.get())) {
			return;
		}

		if (timer.shouldMiss()) {
			timer.onClick();
			return;
		}

		if (swing.get()) {
			player.swing(InteractionHand.MAIN_HAND);
		}

		client.multiPlayerGameMode.attack(player, target);
		timer.onClick();
	}

	private final BoolSetting critsOnly = register(new BoolSetting("critsOnly", "Crits only", false));

	/** The closest target that the crosshair ray actually points at. */
	private LivingEntity crosshairTarget(Minecraft client) {
		List<LivingEntity> candidates = targets(client);

		for (LivingEntity candidate : candidates) {
			float[] angles = RotationController.lookAngles(client.player.getEyePosition(),
					RotationController.chestPoint(candidate));
			float yawDiff = Math.abs(net.minecraft.util.Mth.wrapDegrees(angles[0] - client.player.getYRot()));
			float pitchDiff = Math.abs(angles[1] - client.player.getXRot());

			if (yawDiff < 6.0f && pitchDiff < 6.0f) {
				return candidate;
			}
		}

		return null;
	}
}
