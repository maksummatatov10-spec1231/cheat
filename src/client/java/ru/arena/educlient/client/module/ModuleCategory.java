package ru.arena.educlient.client.module;

/**
 * Categories used by the ClickGUI. Combat modules only act in singleplayer and
 * in the client's own test worlds; see {@code CombatModule#allowedHere}.
 */
public enum ModuleCategory {
	COMBAT("combat"),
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
