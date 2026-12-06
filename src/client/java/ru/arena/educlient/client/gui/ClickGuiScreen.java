package ru.arena.educlient.client.gui;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import ru.arena.educlient.EduClient;
import ru.arena.educlient.client.config.BoolSetting;
import ru.arena.educlient.client.config.ClientConfig;
import ru.arena.educlient.client.config.ColorSetting;
import ru.arena.educlient.client.config.IntSetting;
import ru.arena.educlient.client.config.Setting;
import ru.arena.educlient.client.module.Module;
import ru.arena.educlient.client.module.ModuleCategory;
import ru.arena.educlient.client.module.ModuleManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ClickGUI in the spirit of a modern client menu, written from scratch (MIT).
 *
 * <p>One draggable window per category. A module row toggles the module; the
 * chevron expands an animated settings panel with toggles, a range stepper and
 * a colour palette. Long windows scroll with the mouse wheel.</p>
 */
public class ClickGuiScreen extends Screen {
	private static final int PANEL_WIDTH = 144;
	private static final int HEADER_HEIGHT = 15;
	private static final int ROW_HEIGHT = 13;
	private static final int LINE_HEIGHT = 10;

	private static final int COLOR_BG = 0xFF141414;
	private static final int COLOR_HEADER = 0xFF17706F;
	private static final int COLOR_HEADER_TEXT = 0xFFB8FFFF;
	private static final int COLOR_ROW_ON = 0xFF2E6B33;
	private static final int COLOR_ROW_OFF = 0xFF262626;
	private static final int COLOR_ROW_HOVER = 0xFF343434;
	private static final int COLOR_TEXT = 0xFFFFFFFF;
	private static final int COLOR_DIM = 0xFFAAAAAA;
	private static final int COLOR_ACCENT = 0xFF55FFFF;

	/** Vivid palette used by colour settings: red, orange, yellow, green-yellow,
	 *  green, mint, cyan, sky, blue, violet, magenta, pink, white. */
	private static final int[] PALETTE = {
			0xFF5555, 0xFF9A3C, 0xFFD75F, 0xFFFFD75F, 0xFFA0FF4B, 0xFF4BFF7A,
			0xFF3CFFC8, 0xFF4BD2FF, 0xFF4B7CFF, 0xFF8A4BFF, 0xFFFF4BEA, 0xFFFF8FCB,
			0xFFFFFFFF
	};

	private static final PanelState[] PANELS = {
			new PanelState(ModuleCategory.RENDER, 10),
			new PanelState(ModuleCategory.HUD, 160),
			new PanelState(ModuleCategory.CLIENT, 310)
	};

	private final List<Row> rows = new ArrayList<>();
	private EditBox searchBox;
	private String filter = "";
	private Module openModule;
	private Module bindingModule;

	private static final class PanelState {
		final ModuleCategory category;
		int x;
		int y = 26;
		boolean dragging;
		int dragOffsetX;
		int dragOffsetY;
		int scroll = 0;
		int contentBottom = 0;

		PanelState(ModuleCategory category, int x) {
			this.category = category;
			this.x = x;
		}
	}

	private static final class Row {
		final Module module;
		final PanelState panel;
		int y;
		float expansion;

		Row(Module module, PanelState panel) {
			this.module = module;
			this.panel = panel;
		}
	}

	public ClickGuiScreen() {
		super(Component.literal(EduClient.MOD_NAME));
	}

	/** Opens the settings of {@code module}; used by the gametest screenshot. */
	public void openSettings(Module module) {
		this.openModule = module;
		layoutRows();
	}

	@Override
	protected void init() {
		this.searchBox = this.addRenderableWidget(new EditBox(this.font, 6, 5, 148, 14, Component.literal("Search")));
		this.searchBox.setValue(filter);
		this.searchBox.setResponder(value -> {
			filter = value;
			layoutRows();
		});
		layoutRows();
	}

	private void layoutRows() {
		rows.clear();
		String needle = filter.trim().toLowerCase(Locale.ROOT);

		for (PanelState panel : PANELS) {
			int y = panel.y + HEADER_HEIGHT - panel.scroll + 2;

			for (Module module : ModuleManager.byCategory(panel.category)) {
				if (!needle.isEmpty() && !module.name().toLowerCase(Locale.ROOT).contains(needle)) {
					continue;
				}

				Row row = new Row(module, panel);
				row.y = y;
				rows.add(row);
				y += ROW_HEIGHT;
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, this.width, this.height, 0x78000000);

		String footer = EduClient.MOD_NAME + "  " + EduClient.TARGET_MC;
		graphics.text(this.font, footer, 6, this.height - 11, COLOR_DIM, true);

		for (PanelState panel : PANELS) {
			extractPanel(graphics, panel, mouseX, mouseY, delta);
		}

		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	private void extractPanel(GuiGraphicsExtractor graphics, PanelState panel, int mouseX, int mouseY, float delta) {
		int x = panel.x;
		int headerY = panel.y;

		// Window body, then header and accent border on top of it.
		graphics.fill(x, headerY, x + PANEL_WIDTH, headerY + HEADER_HEIGHT, COLOR_HEADER);
		graphics.text(this.font, titleCase(panel.category), x + 5, headerY + 3, COLOR_HEADER_TEXT, true);

		int rowY = headerY + HEADER_HEIGHT + 2 - panel.scroll;
		int visibleBottom = this.height - 14;

		for (Row row : rows) {
			if (row.panel != panel) {
				continue;
			}

			float target = openModule == row.module ? 1.0f : 0.0f;
			row.expansion = Mth.lerp(0.45f, row.expansion, target);

			if (row.expansion < 0.02f && target == 0) {
				row.expansion = 0;
			}

			int settingsPx = Math.round(settingsHeight(row.module) * row.expansion);

			// Background behind the rows is drawn as one block for a cleaner look.
			graphics.fill(x + 1, rowY, x + PANEL_WIDTH - 1, rowY + ROW_HEIGHT - 1,
					row.module.isEnabled() ? COLOR_ROW_ON : COLOR_ROW_OFF);

			boolean hovered = mouseX >= x && mouseX <= x + PANEL_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;

			if (hovered && !row.module.isEnabled()) {
				graphics.fill(x + 1, rowY, x + PANEL_WIDTH - 1, rowY + ROW_HEIGHT - 1, COLOR_ROW_HOVER);
			}

			if (row.module.isEnabled()) {
				graphics.fill(x + 1, rowY, x + 3, rowY + ROW_HEIGHT - 1, COLOR_ACCENT);
			}

			graphics.text(this.font, row.module.name(), x + 6, rowY + 2, COLOR_TEXT, true);

			boolean hasSettings = !row.module.settings().isEmpty();
			String right = bindingModule == row.module ? "..." : (openModule == row.module ? "v" : (hasSettings ? ">" : ""));

			if (row.module.key() != -1 && bindingModule != row.module) {
				String key = keyLabel(row.module);
				graphics.text(this.font, key, x + PANEL_WIDTH - 12 - this.font.width(key), rowY + 2, COLOR_DIM, true);
			}

			graphics.text(this.font, right, x + PANEL_WIDTH - 9, rowY + 2, COLOR_DIM, true);

			row.y = rowY;
			rowY += ROW_HEIGHT;

			if (settingsPx > 0) {
				extractSettings(graphics, row, x, rowY, settingsPx);
				rowY += settingsPx;
			}
		}

		panel.contentBottom = rowY;

		if (panel.contentBottom < visibleBottom) {
			graphics.fill(x + 1, panel.contentBottom, x + PANEL_WIDTH - 1, panel.contentBottom + 3, COLOR_BG);
		}

		// Border on top of everything so rows never bleed outside the window.
		int bottom = Math.min(visibleBottom, panel.contentBottom + 3);
		graphics.fill(x, headerY, x + 1, bottom, COLOR_ACCENT);
		graphics.fill(x + PANEL_WIDTH - 1, headerY, x + PANEL_WIDTH, bottom, COLOR_ACCENT);
		graphics.fill(x, bottom - 1, x + PANEL_WIDTH, bottom, COLOR_ACCENT);
	}

	private void extractSettings(GuiGraphicsExtractor graphics, Row row, int x, int y, int height) {
		graphics.fill(x + 1, y, x + PANEL_WIDTH - 1, y + height, 0xFF1B1B1B);

		int line = y + 1;

		for (Setting<?> setting : row.module.settings()) {
			if (setting instanceof ColorSetting color) {
				graphics.text(this.font, setting.label(), x + 8, line + 1, COLOR_TEXT, true);
				graphics.fill(x + PANEL_WIDTH - 20, line + 1, x + PANEL_WIDTH - 8, line + 8, color.argb());
			} else {
				String label = setting.label() + ": " + valueLabel(setting);
				graphics.text(this.font, label, x + 8, line + 1, COLOR_TEXT, true);
			}

			line += LINE_HEIGHT;
		}
	}

	private int settingsHeight(Module module) {
		return module.settings().size() * LINE_HEIGHT + 2;
	}

	private String valueLabel(Setting<?> setting) {
		if (setting instanceof BoolSetting bool) {
			return bool.get() ? "ON" : "OFF";
		}

		if (setting instanceof IntSetting integer) {
			return Integer.toString(integer.getInt());
		}

		return setting.valueLabel();
	}

	private String keyLabel(Module module) {
		if (module.keyIsMouse()) {
			return "M" + module.key();
		}

		return InputConstants.Type.KEYBOARD.getOrCreate(module.key()).getDisplayName().getString();
	}

	private static String titleCase(ModuleCategory category) {
		String raw = Component.translatable(category.translationKey()).getString();
		return raw.isEmpty() ? category.name() : raw;
	}

	// ------------------------------------------------------------------
	// Input
	// ------------------------------------------------------------------

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button() - 1; // SDL reports 1-based buttons: 1 = left

		if (button != 0 && button != 1) {
			return false;
		}

		for (PanelState panel : PANELS) {
			if (mouseX >= panel.x && mouseX <= panel.x + PANEL_WIDTH
					&& mouseY >= panel.y && mouseY <= panel.y + HEADER_HEIGHT) {
				panel.dragging = true;
				panel.dragOffsetX = (int) (mouseX - panel.x);
				panel.dragOffsetY = (int) (mouseY - panel.y);
				return true;
			}
		}

		for (Row row : rows) {
			int x = row.panel.x;

			if (mouseX < x || mouseX > x + PANEL_WIDTH) {
				continue;
			}

			if (mouseY >= row.y && mouseY < row.y + ROW_HEIGHT) {
				// Left edge of the key area starts bind capture, the chevron
				// expands settings, everywhere else toggles the module.
				if (mouseX >= x + PANEL_WIDTH - 11) {
					if (!row.module.settings().isEmpty()) {
						openModule = openModule == row.module ? null : row.module;
						layoutRows();
					}

					return true;
				}

				if (mouseX >= x + PANEL_WIDTH - 26) {
					bindingModule = bindingModule == row.module ? null : row.module;
					return true;
				}

				row.module.toggle();
				ClientConfig.save();
				return true;
			}

			int settingsTop = row.y + ROW_HEIGHT;
			int settingsBottom = settingsTop + Math.round(settingsHeight(row.module) * row.expansion);

			if (openModule == row.module && mouseY >= settingsTop && mouseY < settingsBottom) {
				return handleSettingClick(row.module, x, settingsTop, mouseX, mouseY, button == 1);
			}
		}

		return false;
	}

	private boolean handleSettingClick(Module module, int x, int top, double mouseX, double mouseY, boolean rightClick) {
		int line = top + 1;

		for (Setting<?> setting : module.settings()) {
			if (mouseY >= line && mouseY < line + LINE_HEIGHT) {
				if (setting instanceof ColorSetting color) {
					color.cycle();
				} else if (setting instanceof IntSetting integer) {
					integer.step(rightClick ? -1 : 1);
				} else {
					setting.cycle();
				}

				ClientConfig.save();
				return true;
			}

			line += LINE_HEIGHT;
		}

		return false;
	}

	/** Wheel scrolls the panel under the cursor. */
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (super.mouseScrolled(mouseX, mouseY, horizontal, vertical)) {
			return true;
		}

		for (PanelState panel : PANELS) {
			if (mouseX >= panel.x && mouseX <= panel.x + PANEL_WIDTH
					&& mouseY >= panel.y && mouseY <= this.height) {
				panel.scroll = (int) Mth.clamp(panel.scroll - vertical * 12, 0, maxScroll(panel));
				layoutRows();
				return true;
			}
		}

		return false;
	}

	private int maxScroll(PanelState panel) {
		int content = 0;

		for (Row row : rows) {
			if (row.panel == panel) {
				content += ROW_HEIGHT + Math.round(settingsHeight(row.module) * row.expansion);
			}
		}

		int visible = this.height - 14 - (panel.y + HEADER_HEIGHT + 2);
		return Math.max(0, content - Math.max(visible, 0));
	}

	@Override
	public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
		for (PanelState panel : PANELS) {
			panel.dragging = false;
		}

		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double deltaX, double deltaY) {
		for (PanelState panel : PANELS) {
			if (panel.dragging) {
				panel.x = (int) Mth.clamp(event.x() - panel.dragOffsetX, 0, this.width - PANEL_WIDTH);
				panel.y = (int) Mth.clamp(event.y() - panel.dragOffsetY, 0, this.height - 24);
				layoutRows();
				return true;
			}
		}

		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (bindingModule != null) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				bindingModule.clearKey();
			} else {
				bindingModule.setKey(event.key(), false);
			}

			ClientConfig.save();
			bindingModule = null;
			return true;
		}

		if (event.key() == InputConstants.KEY_ESCAPE) {
			onClose();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		bindingModule = null;
		ClientConfig.save();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
