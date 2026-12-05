package ru.arena.educlient.client.gui;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import ru.arena.educlient.EduClient;
import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.ClientConfig;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.config.Setting;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;
import ru.arena.educlient.client.module.ModuleManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ClickGUI in the spirit of LiquidBounce's menu: category tabs at the top,
 * one row per module, a settings panel for the selected module and a search
 * box. Everything is built from vanilla widgets, so a GUI refactor cannot
 * break the layout logic.
 *
 * <p>Written from scratch for EduClient (MIT). It intentionally does not copy
 * code from LiquidBounce, which is licensed under GPL-3.0.</p>
 */
public class ClickGuiScreen extends Screen {
	private static final int MARGIN = 6;
	private static final int TAB_TOP = 6;
	private static final int TAB_HEIGHT = 14;
	private static final int CONTENT_TOP = 48;
	private static final int ROW_WIDTH = 132;
	private static final int ROW_HEIGHT = 18;
	private static final int ROW_GAP = 2;
	private static final int PANEL_WIDTH = 150;

	private static final int COLOR_BG = 0xC8000000;
	private static final int COLOR_BORDER = 0xFF55FFFF;
	private static final int COLOR_DIM = 0xFFAAAAAA;

	private static ModuleCategory lastCategory = ModuleCategory.HUD;

	private final List<AbstractWidget> dynamic = new ArrayList<>();
	private ModuleCategory category = lastCategory;
	private Module selected;
	private EditBox searchBox;
	private String filter = "";
	private Module bindingModule;

	public ClickGuiScreen() {
		super(Component.literal(EduClient.MOD_NAME));
	}

	@Override
	protected void init() {
		this.searchBox = new EditBox(this.font, MARGIN, TAB_TOP + TAB_HEIGHT + 4, 140, 16, Component.literal("Search"));
		this.searchBox.setValue(filter);
		this.searchBox.setResponder(value -> {
			filter = value;
			rebuildDynamic();
		});
		this.addRenderableWidget(this.searchBox);

		int x = MARGIN;

		for (ModuleCategory value : ModuleCategory.values()) {
			String label = Component.translatable(value.translationKey()).getString();
			int width = this.font.width(label) + 12;
			ModuleCategory target = value;

			Button tab = Button.builder(Component.literal(label), button -> {
						category = target;
						lastCategory = target;
						selected = null;
						rebuildDynamic();
					})
					.pos(x, TAB_TOP)
					.size(width, TAB_HEIGHT)
					.build();

			this.addRenderableWidget(tab);
			x += width + 2;
		}

		rebuildDynamic();
	}

	private void rebuildDynamic() {
		for (AbstractWidget widget : dynamic) {
			this.removeWidget(widget);
		}

		dynamic.clear();

		int left = MARGIN;
		int y = CONTENT_TOP;
		String needle = filter.trim().toLowerCase(Locale.ROOT);

		for (Module module : ModuleManager.byCategory(category)) {
			if (!needle.isEmpty() && !module.name().toLowerCase(Locale.ROOT).contains(needle)) {
				continue;
			}

			Module current = module;

			Button row = Button.builder(rowLabel(current), button -> {
						current.toggle();
						ClientConfig.save();
						rebuildDynamic();
					})
					.pos(left, y)
					.size(ROW_WIDTH, ROW_HEIGHT)
					.build();

			addDynamic(row);

			Button gear = Button.builder(Component.literal("..."), button -> {
						selected = selected == current ? null : current;
						rebuildDynamic();
					})
					.pos(left + ROW_WIDTH + 2, y)
					.size(18, ROW_HEIGHT)
					.build();

			addDynamic(gear);
			y += ROW_HEIGHT + ROW_GAP;
		}

		buildSettingsPanel();
	}

	private void addDynamic(AbstractWidget widget) {
		dynamic.add(widget);
		this.addRenderableWidget(widget);
	}

	private void buildSettingsPanel() {
		if (selected == null) {
			return;
		}

		int x = this.width - PANEL_WIDTH - MARGIN;
		int y = CONTENT_TOP;

		Button title = Button.builder(Component.literal(selected.name()), button -> {
				})
				.pos(x, y)
				.size(PANEL_WIDTH, 16)
				.build();

		title.active = false;
		addDynamic(title);
		y += 18;

		boolean listening = bindingModule == selected;
		String bindLabel = listening
				? "Press a key..."
				: "Bind: " + (selected.key() == -1 ? "none" : keyLabel(selected));

		Button bind = Button.builder(Component.literal(bindLabel), button -> {
					bindingModule = listening ? null : selected;
					rebuildDynamic();
				})
				.pos(x, y)
				.size(PANEL_WIDTH, 16)
				.build();

		addDynamic(bind);
		y += 18;

		for (Setting<?> setting : selected.settings()) {
			Button control = Button.builder(settingLabel(setting), button -> {
						setting.cycle();
						ClientConfig.save();
						rebuildDynamic();
					})
					.pos(x, y)
					.size(PANEL_WIDTH, 16)
					.build();

			addDynamic(control);
			y += 18;
		}
	}

	private String keyLabel(Module module) {
		String name = InputConstants.Type.KEYBOARD.getOrCreate(module.key()).getDisplayName().getString();
		return module.keyIsMouse() ? "Mouse " + module.key() : name;
	}

	private Component rowLabel(Module module) {
		String state = module.isEnabled() ? "ON" : "OFF";
		return Component.literal(module.name() + "  [" + state + "]");
	}

	private Component settingLabel(Setting<?> setting) {
		String value;

		if (setting instanceof BoolSetting bool) {
			value = bool.get() ? "ON" : "OFF";
		} else if (setting instanceof IntSetting integer) {
			value = Integer.toString(integer.getInt());
		} else {
			value = String.valueOf(setting.get());
		}

		return Component.literal(setting.label() + ": " + value);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, this.width, this.height, 0x60000000);
		box(graphics, MARGIN - 3, TAB_TOP - 3, this.width - 2 * MARGIN + 6, this.height - 2 * TAB_TOP + 6);
		graphics.text(this.font, EduClient.MOD_NAME + " " + EduClient.TARGET_MC,
				this.width - MARGIN - this.font.width(EduClient.MOD_NAME + " " + EduClient.TARGET_MC),
				TAB_TOP, COLOR_DIM, true);

		super.extractRenderState(graphics, mouseX, mouseY, delta);

		if (selected != null) {
			int x = this.width - PANEL_WIDTH - MARGIN;
			int y = CONTENT_TOP + 18 + 18 + selected.settings().size() * 18 + 4;
			int offset = 0;

			for (String line : wrap(selected.description(), 48)) {
				graphics.text(this.font, line, x, y + offset, COLOR_DIM, true);
				offset += 10;
			}
		}
	}

	private void box(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, COLOR_BG);
		graphics.fill(x, y, x + width, y + 1, COLOR_BORDER);
		graphics.fill(x, y + height - 1, x + width, y + height, COLOR_BORDER);
		graphics.fill(x, y, x + 1, y + height, COLOR_BORDER);
		graphics.fill(x + width - 1, y, x + width, y + height, COLOR_BORDER);
	}

	private List<String> wrap(String text, int maxChars) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();

		for (String word : text.split(" ")) {
			if (line.length() + word.length() + 1 > maxChars && line.length() > 0) {
				lines.add(line.toString());
				line.setLength(0);
			}

			if (line.length() > 0) {
				line.append(' ');
			}

			line.append(word);
		}

		if (line.length() > 0) {
			lines.add(line.toString());
		}

		return lines;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (bindingModule != null) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				bindingModule = null;
			} else {
				bindingModule.setKey(event.key(), false);
				ClientConfig.save();
				bindingModule = null;
			}

			rebuildDynamic();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
