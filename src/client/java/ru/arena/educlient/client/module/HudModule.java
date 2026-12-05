package ru.arena.educlient.client.module;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A module that contributes an element to the HUD. The element is always
 * registered; {@link #isEnabled()} decides whether it draws, which keeps
 * modules independent from each other.
 */
public abstract class HudModule extends Module {
	private final int anchor;
	private final int offsetX;
	private final int offsetY;

	protected HudModule(String name, String description, ModuleCategory category, int anchor, int offsetX, int offsetY) {
		super(name, description, category);
		this.anchor = anchor;
		this.offsetX = offsetX;
		this.offsetY = offsetY;
	}

	public void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Minecraft client) {
	}

	public int anchor() {
		return anchor;
	}

	public int offsetX() {
		return offsetX;
	}

	public int offsetY() {
		return offsetY;
	}

	/** Anchors for the HUD elements. */
	public static final int TOP_LEFT = 0;
	public static final int TOP_RIGHT = 1;
	public static final int BOTTOM_LEFT = 2;
	public static final int BOTTOM_RIGHT = 3;
}
