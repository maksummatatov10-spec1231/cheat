package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Glowing outlines around nearby players through walls.
 *
 * <p>Implemented with the vanilla glowing tag: a pure rendering effect that is
 * never sent to the server and is removed again when the module is switched off.</p>
 *
 * <p>By design this does not reveal player names, positions, health or
 * invisible players behind the glowing effect - add your own render pass if you
 * want to study the level renderer.</p>
 */
public class PlayerEspModule extends Module {
	private final IntSetting range = register(new IntSetting("range", "Range (blocks)", 32, 8, 128, 8));

	private final List<Player> tagged = new ArrayList<>();

	public PlayerEspModule() {
		super("PlayerESP", "Outlines nearby players through walls. Visual only.", ModuleCategory.RENDER);
	}

	public int range() {
		return range.getInt();
	}

	/** Called once per client tick while the module is enabled. */
	public void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			clear();
			return;
		}

		double maxDistance = (double) range.getInt() * range.getInt();

		for (Player player : client.level.players()) {
			if (player == client.player) {
				continue;
			}

			boolean inRange = player.distanceToSqr(client.player) <= maxDistance;

			if (inRange && !player.isCurrentlyGlowing()) {
				player.setGlowingTag(true);
				tagged.add(player);
			}
		}

		Iterator<Player> iterator = tagged.iterator();

		while (iterator.hasNext()) {
			Player player = iterator.next();

			if (player.isRemoved() || player.distanceToSqr(client.player) > maxDistance) {
				player.setGlowingTag(false);
				iterator.remove();
			}
		}
	}

	@Override
	protected void onDisable() {
		clear();
	}

	private void clear() {
		for (Player player : tagged) {
			player.setGlowingTag(false);
		}

		tagged.clear();
	}
}
