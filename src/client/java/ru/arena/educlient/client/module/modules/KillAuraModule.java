package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import ru.arena.educlient.client.combat.AttackTimer;
import ru.arena.educlient.client.combat.RotationController;
import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.config.StringSetting;
import ru.arena.educlient.client.module.CombatModule;
import ru.arena.educlient.client.module.ModuleCategory;

import java.util.List;

/**
 * Hits the best target in range, with LiquidBounce-style options: hit mode,
 * cooldown gating, swing order, crits only, CPS limits, target switching delay.
 */
public class KillAuraModule extends CombatModule {
	private final StringSetting hitMode = register(new StringSetting("hitMode", "Hit mode",
			"Cooldown", List.of("Cooldown", "Always", "Smart")));
	private final IntSetting minCps = register(new IntSetting("minCps", "Min CPS", 8, 1, 20, 1));
	private final IntSetting maxCps = register(new IntSetting("maxCps", "Max CPS", 12, 1, 20, 1));
	private final BoolSetting crits = register(new BoolSetting("crits", "Crits only", false));
	private final BoolSetting swingBefore = register(new BoolSetting("swingBefore", "Swing before hit", false));
	private final BoolSetting keepSprint = register(new BoolSetting("keepSprint", "Keep sprint", true));
	private final IntSetting switchDelay = register(new IntSetting("switchDelay", "Switch delay", 2, 0, 20, 1));

	private LivingEntity current;
	private int switchTimer;
	private boolean wasSprinting;

	public KillAuraModule() {
		super("KillAura", "Attacks the best target in range with human-like aim and timing.",
				ModuleCategory.COMBAT);
	}

	/** Called each client tick while enabled. */
	public void tick(Minecraft client) {
		if (!allowedHere(client)) {
			rotation.reset();
			return;
		}

		Player player = client.player;
		refreshTimer(minCps.getInt(), maxCps.getInt());

		List<LivingEntity> targets = targets(client);
		LivingEntity target = select(targets, client);

		if (target == null) {
			rotation.release(player);
			current = null;
			return;
		}

		boolean onTarget = aim(client, player, target);
		double distance = RotationController.distanceTo(player, target);

		if (!onTarget || distance > rangeSetting.getInt() + 0.3 || crits.get() && player.onGround()) {
			return;
		}

		if (!timer.canClick()) {
			return;
		}

		if (player.getAttackStrengthScale(0.5f) < 0.92f && !"Always".equals(hitMode.get())) {
			return;
		}

		// "Smart" mode skips clicks while the target is in hurt time, which is what
		// a player does to avoid wasting attacks on the invulnerability window.
		if ("Smart".equals(hitMode.get()) && target.hurtTime > 4) {
			return;
		}

		if (timer.shouldMiss()) {
			timer.onClick();
			return;
		}

		wasSprinting = player.isSprinting();

		if (swingBefore.get()) {
			player.swing(InteractionHand.MAIN_HAND);
		}

		client.multiPlayerGameMode.attack(player, target);

		if (!swingBefore.get()) {
			player.swing(InteractionHand.MAIN_HAND);
		}

		if (keepSprint.get() && wasSprinting) {
			player.setSprinting(true);
		}

		timer.onClick();
		current = target;

		if (switchTimer > 0) {
			switchTimer--;
		}
	}

	/** Keeps the current target for a moment before switching, like a human does. */
	private LivingEntity select(List<LivingEntity> targets, Minecraft client) {
		if (current != null && targets.contains(current) && switchTimer > 0) {
			return current;
		}

		LivingEntity best = ru.arena.educlient.client.combat.TargetManager.best(targets, client, sortMode.get());

		if (best != null && best != current) {
			switchTimer = switchDelay.getInt();
		}

		return best;
	}

	@Override
	protected void onDisable() {
		current = null;
		switchTimer = 0;
		super.onDisable();
	}
}
