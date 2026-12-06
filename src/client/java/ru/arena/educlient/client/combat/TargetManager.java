package ru.arena.educlient.client.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Target selection shared by KillAura, TriggerBot and MaceAura.
 *
 * <p>Sorting modes mirror LiquidBounce's target modes: distance, health,
 * hurt-timer, field of view and a weighted mix. Targets behind a wall are
 * still considered (the server decides about line of sight); the optional
 * {@code onlyVisible} flag filters them out on request.</p>
 */
public final class TargetManager {
	private TargetManager() {
	}

	public static List<LivingEntity> candidates(Minecraft client, double range, boolean players, boolean mobs,
			boolean animals, boolean onlyVisible, Predicate<LivingEntity> extra) {
		List<LivingEntity> result = new ArrayList<>();

		if (client.level == null || client.player == null) {
			return result;
		}

		double rangeSqr = range * range;

		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || living == client.player || living.isRemoved()
					|| living.getHealth() <= 0.0f) {
				continue;
			}

			if (living instanceof Player) {
				if (!players) {
					continue;
				}
			} else if (living instanceof Monster) {
				if (!mobs) {
					continue;
				}
			} else if (living instanceof Animal) {
				if (!animals) {
					continue;
				}
			} else if (living instanceof Mob) {
				if (!mobs) {
					continue;
				}
			} else if (!players) {
				continue;
			}

			if (living.distanceToSqr(client.player) > rangeSqr) {
				continue;
			}

			if (onlyVisible && !client.player.hasLineOfSight(living)) {
				continue;
			}

			if (extra != null && !extra.test(living)) {
				continue;
			}

			result.add(living);
		}

		return result;
	}

	public static LivingEntity best(List<LivingEntity> candidates, Minecraft client, String mode) {
		if (candidates.isEmpty()) {
			return null;
		}

		Comparator<LivingEntity> comparator = switch (mode) {
			case "Health" -> Comparator.comparingDouble(LivingEntity::getHealth);
			case "HurtTime" -> Comparator.comparingInt(LivingEntity::getRemainingFireTicks);
			case "FOV" -> Comparator.comparingDouble(entity ->
					Math.abs(net.minecraft.util.Mth.wrapDegrees(RotationController.lookAngles(
							client.player.getEyePosition(), RotationController.chestPoint(entity))[0]
							- client.player.getYRot())));
			case "Mixed" -> Comparator.comparingDouble(entity -> score(client, entity));
			default -> Comparator.comparingDouble(entity -> entity.distanceToSqr(client.player));
		};

		return candidates.stream().min(comparator).orElse(candidates.get(0));
	}

	/** Lower is better: distance and health, with a small FOV penalty. */
	private static double score(Minecraft client, LivingEntity entity) {
		double distance = entity.distanceToSqr(client.player);
		double health = entity.getHealth() * 2.0;
		double angle = Math.abs(net.minecraft.util.Mth.wrapDegrees(RotationController.lookAngles(
				client.player.getEyePosition(), RotationController.chestPoint(entity))[0] - client.player.getYRot()));
		return distance * 0.5 + health + angle * 0.35;
	}

	/** True when every requested check passes; used by TriggerBot. */
	public static boolean passesChecks(Player player, LivingEntity target, boolean critOnly, boolean noWalls,
			boolean checkHurtTime) {
		if (critOnly && !player.onGround()) {
			return false;
		}

		if (checkHurtTime && target.hurtTime > 0) {
			return false;
		}

		return !noWalls || player.hasLineOfSight(target);
	}
}
