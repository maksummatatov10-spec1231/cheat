package ru.arena.educlient.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

import ru.arena.educlient.client.combat.AttackTimer;
import ru.arena.educlient.client.combat.Profile;
import ru.arena.educlient.client.combat.RotationController;
import ru.arena.educlient.client.combat.TargetManager;
import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.config.Setting;
import ru.arena.educlient.client.config.StringSetting;

import java.util.List;

/**
 * Shared behaviour for the combat modules: target settings, a profile preset,
 * smooth rotations and a click timer.
 *
 * <p>Combat modules only act in singleplayer and in the client's own test
 * worlds. On a remote server they stay idle and log a single notice, because
 * using them there would break the educational scope and the server rules.</p>
 */
public abstract class CombatModule extends Module {
	protected final StringSetting profileSetting = register(new StringSetting("profile", "Profile",
			"Legit", List.of("Legit", "Neuro", "FunTime", "HolyWorld")));
	protected final BoolSetting targetPlayers = register(new BoolSetting("targetPlayers", "Target players", true));
	protected final BoolSetting targetMobs = register(new BoolSetting("targetMobs", "Target mobs", true));
	protected final BoolSetting targetAnimals = register(new BoolSetting("targetAnimals", "Target animals", false));
	protected final BoolSetting onlyVisible = register(new BoolSetting("onlyVisible", "Only visible", false));
	protected final StringSetting sortMode = register(new StringSetting("sort", "Sort",
			"Distance", List.of("Distance", "Health", "FOV", "Mixed")));
	protected final IntSetting rangeSetting = register(new IntSetting("range", "Range", 4, 3, 6, 1));
	protected final BoolSetting rotations = register(new BoolSetting("rotations", "Smooth aim", true));
	protected final IntSetting rotationSpeed = register(new IntSetting("rotationSpeed", "Aim speed", 60, 10, 100, 5));
	protected final BoolSetting predictive = register(new BoolSetting("predictive", "Predict movement", false));
	protected final BoolSetting humanizer = register(new BoolSetting("humanizer", "Humanizer", true));

	protected final RotationController rotation = RotationController.create();
	protected AttackTimer timer = new AttackTimer(Profile.LEGIT, 6.0f, 10.0f, 25);

	protected CombatModule(String name, String description, ModuleCategory category) {
		super(name, description, category);
	}

	protected Profile profile() {
		return Profile.byLabel(profileSetting.get());
	}

	/** Rebuilds the click timer after settings changed. */
	protected void refreshTimer(float minCps, float maxCps) {
		timer = new AttackTimer(profile(), minCps, maxCps, humanizer.get() ? 30 : 0);
	}

	protected List<LivingEntity> targets(Minecraft client) {
		return TargetManager.candidates(client, rangeSetting.getInt(), targetPlayers.get(), targetMobs.get(),
				targetAnimals.get(), onlyVisible.get(), null);
	}

	protected LivingEntity bestTarget(Minecraft client) {
		return TargetManager.best(targets(client), client, sortMode.get());
	}

	/** Applies the smooth rotation; returns true when the aim is on target. */
	protected boolean aim(Minecraft client, LocalPlayer player, LivingEntity target) {
		if (!rotations.get()) {
			float[] angles = RotationController.lookAngles(player.getEyePosition(),
					RotationController.chestPoint(target));
			player.setYRot(angles[0]);
			player.setXRot(angles[1]);
			return true;
		}

		return rotation.rotateTo(player, target, profile(), rotationSpeed.getInt() / 100.0f, predictive.get(),
				false, rangeSetting.getInt());
	}

	@Override
	protected void onDisable() {
		rotation.reset();
	}

	/**
	 * Places one attack. Kept in one place so the 26.3 call chain (interaction
	 * manager + fall-distance bookkeeping) only has to be right once.
	 */
	protected void attack(Minecraft client, LocalPlayer player, LivingEntity target) {
		net.minecraft.client.multiplayer.MultiPlayerGameMode gameMode = client.gameMode;

		if (gameMode == null) {
			return;
		}

		gameMode.attack(player, target);
	}

	/** Swings the main hand with 26.3's three-argument swing call. */
	protected void swingArm(Minecraft client, LocalPlayer player) {
		player.swing(InteractionHand.MAIN_HAND,
				net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
	}

	/** Guard used by every combat module before it touches the world. */
	protected boolean allowedHere(Minecraft client) {
		return client.player != null && client.level != null && client.isLocalServer();
	}

	protected String moduleId() {
		return name().toLowerCase();
	}

	protected Setting<?> profileSettingView() {
		return profileSetting;
	}
}
