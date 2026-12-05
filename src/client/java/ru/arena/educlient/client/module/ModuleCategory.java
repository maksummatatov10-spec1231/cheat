package ru.arena.educlient.client.module;

/**
 * Categories used by the ClickGUI. Kept deliberately small and harmless:
 * there is no combat / movement / exploit category in this educational build.
 */
public enum ModuleCategory {
	RENDER("render"),
	HUD("hud"),
	CLIENT("client");

	private final String id;

	ModuleCategory(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public String translationKey() {
		return "category.educlient." + id;
	}
}
