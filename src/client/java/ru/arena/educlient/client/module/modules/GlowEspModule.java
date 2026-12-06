package ru.arena.educlient.client.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.ColorSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Colour-coded outlines for players, hostile mobs, animals, other mobs and
 * dropped items.
 *
 * <p>Uses the vanilla glowing flag, a purely client-side rendering flag: nothing
 * is sent to the server, and every tag is removed when the module is switched
 * off or the entity leaves the range. The per-category colour is injected into
 * vanilla's outline renderer by {@code EntityTeamColorMixin}.</p>
 */
public class GlowEspModule extends Module {
	private static GlowEspModule instance;

	private final IntSetting range = register(new IntSetting("range", "Range (blocks)", 64, 8, 256, 8));

	private final BoolSetting players = register(new BoolSetting("players", "Players", true));
	private final BoolSetting monsters = register(new BoolSetting("monsters", "Hostile mobs", true));
	private final BoolSetting animals = register(new BoolSetting("animals", "Animals", false));
	private final BoolSetting mobs = register(new BoolSetting("mobs", "Other mobs", false));
	private final BoolSetting items = register(new BoolSetting("items", "Items", false));

	private final ColorSetting playerColor = register(new ColorSetting("playerColor", "Player colour", 0xFF5555));
	private final ColorSetting monsterColor = register(new ColorSetting("monsterColor", "Mob colour", 0xFFAA00));
	private final ColorSetting animalColor = register(new ColorSetting("animalColor", "Animal colour", 0x55FF55));
	private final ColorSetting mobColor = register(new ColorSetting("mobColor", "Other mob colour", 0xCC66FF));
	private final ColorSetting itemColor = register(new ColorSetting("itemColor", "Item colour", 0x55FFFF));

	private final List<Entity> tagged = new ArrayList<>();

	public GlowEspModule() {
		super("GlowESP", "Colour-coded outlines for players, mobs, animals and items.", ModuleCategory.RENDER);
		instance = this;
	}

	public static GlowEspModule instance() {
		return instance;
	}

	public int range() {
		return range.getInt();
	}

	public List<Entity> taggedEntities() {
		return tagged;
	}

	/** 0 when the entity is not a selected target, otherwise its opaque colour. */
	public int colorFor(Entity entity) {
		if (entity instanceof Player) {
			return players.get() ? playerColor.argb() : 0;
		}

		if (entity instanceof ItemEntity) {
			return items.get() ? itemColor.argb() : 0;
		}

		if (entity instanceof Monster) {
			return monsters.get() ? monsterColor.argb() : 0;
		}

		if (entity instanceof Animal) {
			return animals.get() ? animalColor.argb() : 0;
		}

		if (entity instanceof LivingEntity) {
			return mobs.get() ? mobColor.argb() : 0;
		}

		return 0;
	}

	/** Called once per client tick while the module is enabled. */
	public void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			clear();
			return;
		}

		double maxDistance = (double) range.getInt() * range.getInt();

		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity == client.player) {
				continue;
			}

			boolean wanted = colorFor(entity) != 0 && entity.distanceToSqr(client.player) <= maxDistance;

			if (wanted && !entity.isCurrentlyGlowing()) {
				entity.setGlowingTag(true);
				tagged.add(entity);
			}
		}

		Iterator<Entity> iterator = tagged.iterator();

		while (iterator.hasNext()) {
			Entity entity = iterator.next();
			boolean stillWanted = colorFor(entity) != 0
					&& !entity.isRemoved()
					&& entity.distanceToSqr(client.player) <= maxDistance;

			if (!stillWanted) {
				entity.setGlowingTag(false);
				iterator.remove();
			}
		}
	}

	@Override
	protected void onDisable() {
		clear();
	}

	private void clear() {
		for (Entity entity : tagged) {
			entity.setGlowingTag(false);
		}

		tagged.clear();
	}
}
