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

/**
 * MaceAura: uses the mace's smash attack. Waits until the fall distance is
 * enough for the bonus damage, then attacks with a smooth rotation. It only
 * swings when a mace is actually held, so it is safe to leave enabled.
 */
public class MaceAuraModule extends CombatModule {
	private final BoolSetting smashOnly = register(new BoolSetting("smashOnly", "Only while falling", true));
	private final BoolSetting requireMace = register(new BoolSetting("requireMace", "Require mace in hand", true));
	private final IntSetting minFallDistance = register(new IntSetting("minFall", "Min fall distance", 2, 1, 10, 1));

	public MaceAuraModule() {
		super("MaceAura", "Times mace smash attacks from falling distance with smooth aim.",
				ModuleCategory.COMBAT);
	}

	public void tick(Minecraft client) {
		if (!allowedHere(client)) {
			rotation.reset();
			return;
		}

		Player player = client.player;

		if (requireMace.get() && !player.getMainHandItem().getItem().toString().contains("mace")) {
			return;
		}

		if (smashOnly.get() && player.getFallDistance() < minFallDistance.getInt()) {
			rotation.release(player);
			return;
		}

		LivingEntity target = bestTarget(client);

		if (target == null) {
			rotation.release(player);
			return;
		}

		refreshTimer(6, 9);
		boolean onTarget = aim(client, player, target);

		if (!onTarget || !timer.canClick() || player.getAttackStrengthScale(0.5f) < 0.92f) {
			return;
		}

		if (timer.shouldMiss()) {
			timer.onClick();
			return;
		}

		player.swing(InteractionHand.MAIN_HAND);
		client.multiPlayerGameMode.attack(player, target);
		timer.onClick();
	}
}
