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
 * Tabbed ClickGUI in the style of the LiquidBounce theme, written from scratch
 * (LiquidBounce is GPL-3.0, so this file is an independent Java implementation
 * of the same visual language: pill tab bar, translucent panels with a 2px
 * accent border, hover-highlighted module rows, smooth accordion settings,
 * range sliders, a colour row that opens an inline HSV picker).
 */
public class ClickGuiScreen extends Screen {
	// Layout in GUI units. 26.3's GUI grid is 320x240, so these stay small.
	private static final int PANEL_W = 88;
	private static final int HEADER_H = 18;
	private static final int ROW_H = 14;
	private static final int SETTING_H = 15;
	private static final int TAB_H = 18;

	/** LiquidBounce theme tokens (src-theme/src/colors.scss). */
	private static final int ACCENT = 0xFF4677FF;
	private static final int BASE_90 = 0xE6000000;
	private static final int BASE_80 = 0xCC000000;
	private static final int BASE_50 = 0x80000000;
	private static final int MODULE_HOVER = 0xD9000000;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_DIM = 0xFFD3D3D3;

	private static final String[] TAB_NAMES = {"ClickGUI", "HUD Editor"};

	private final List<Row> rows = new ArrayList<>();
	private final List<PanelState> panels = new ArrayList<>();
	private EditBox searchBox;
	private String filter = "";
	private int activeTab;

	private Module openModule;
	private Module bindingModule;
	private ColorSetting pickerSetting;
	private PanelState pickerPanel;
	private ColorEditor picker;

	/** Per-frame layout state of one category window. */
	private static final class PanelState {
		ModuleCategory category;
		int x;
		int y = 26;
		int scroll;
		boolean dragging;
		int grabX;
		int grabY;
		int top;
		int bottom;
	}

	private static final class Row {
		final Module module;
		final PanelState panel;
		int top;
		int bottom;
		float expansion;
		boolean hovered;

		Row(Module module, PanelState panel) {
			this.module = module;
			this.panel = panel;
		}
	}

	public ClickGuiScreen() {
		super(Component.literal(EduClient.MOD_NAME));
	}

	/** Opens a module's settings; used by the gametest screenshot. */
	public void openSettings(Module module) {
		this.openModule = module;
		layoutRows();
	}

	/** Opens the colour picker of a module setting; used by the gametest. */
	public void openColorPicker(String moduleName, String settingId) {
		Module module = ModuleManager.byName(moduleName);
		openSettings(module);

		if (module == null) {
			return;
		}

		for (Setting<?> setting : module.settings()) {
			if (setting instanceof ColorSetting color && setting.id().equals(settingId)) {
				openPicker(color);
				return;
			}
		}
	}

	/** Closes the colour picker; used by the gametest. */
	public void closeColorPicker() {
		closePicker();
	}

	@Override
	protected void init() {
		this.searchBox = this.addRenderableWidget(new EditBox(this.font, (this.width - 120) / 2, 22, 120, 13,
				Component.literal("Search")));
		this.searchBox.setValue(filter);
		this.searchBox.setResponder(value -> {
			filter = value;
			layoutRows();
		});

		if (panels.isEmpty()) {
			// Four categories side by side: 4 x 76 + 3 x 3 = 313 of 320 GUI units.
			int gap = 1;
			int width = PANEL_W;
			int total = width * 4 + gap * 3;
			int startX = Math.max(3, (this.width - total) / 2);

			for (ModuleCategory category : ModuleCategory.values()) {
				PanelState panel = new PanelState();
				panel.category = category;
				panel.x = startX;
				panel.y = 40;
				startX += width + gap;
				panels.add(panel);
			}
		} else {
			for (PanelState panel : panels) {
				panel.y = Math.min(panel.y, this.height - 40);
			}
		}

		layoutRows();
	}

	private void layoutRows() {
		rows.clear();
		String needle = filter.trim().toLowerCase(Locale.ROOT);

		for (PanelState panel : panels) {
			int top = panel.y + HEADER_H + 3;

			for (Module module : ModuleManager.byCategory(panel.category)) {
				if (!needle.isEmpty() && !module.name().toLowerCase(Locale.ROOT).contains(needle)) {
					continue;
				}

				Row row = new Row(module, panel);
				row.top = top;
				rows.add(row);
				top += ROW_H;
			}
		}
	}

	// ------------------------------------------------------------------
	// Rendering
	// ------------------------------------------------------------------

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		boolean pickerMode = activeTab == 1;
		graphics.fill(0, 0, this.width, this.height, pickerMode ? 0xCC050505 : 0x99050505);

		extractTabs(graphics, mouseX, mouseY);

		if (!pickerMode) {
			for (PanelState panel : panels) {
				extractPanel(graphics, panel, mouseX, mouseY, delta);
			}
		} else {
			extractHudEditor(graphics, mouseX, mouseY);
		}

		extractPicker(graphics, mouseX, mouseY);

		String footer = EduClient.MOD_NAME + "  " + EduClient.TARGET_MC + "  |  RSHIFT to close";
		graphics.text(this.font, footer, 6, this.height - 11, TEXT_DIM, true);

		extractDescription(graphics, mouseX, mouseY);

		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	private void extractTabs(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int contentWidth = 0;

		for (String tab : TAB_NAMES) {
			contentWidth += this.font.width(tab) + 18;
		}

		int x = (this.width - contentWidth) / 2 - 4;
		int y = 1;
		int height = TAB_H;
		graphics.fill(x, y, x + contentWidth + 8, y + height, BASE_90);
		graphics.fill(x, y + height - 1, x + contentWidth + 8, y + height, ACCENT);

		for (int i = 0; i < TAB_NAMES.length; i++) {
			String tab = TAB_NAMES[i];
			int width = this.font.width(tab) + 18;
			boolean hovered = mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY < y + height;

			if (i == activeTab) {
				graphics.fill(x, y, x + width, y + height - 1, ACCENT);
			} else if (hovered) {
				graphics.fill(x, y, x + width, y + height - 1, BASE_50);
			}

			int textColor = i == activeTab ? TEXT : (hovered ? TEXT : TEXT_DIM);
			graphics.text(this.font, tab, x + 9, y + 5, textColor, true);
			x += width;
		}
	}

	private void extractPanel(GuiGraphicsExtractor graphics, PanelState panel, int mouseX, int mouseY, float delta) {
		int x = panel.x;
		int width = PANEL_W;

		// Header.
		graphics.fill(x, panel.y, x + width, panel.y + HEADER_H, BASE_90);
		graphics.fill(x, panel.y + HEADER_H - 2, x + width, panel.y + HEADER_H, ACCENT);
		graphics.text(this.font, categoryName(panel.category), x + 8, panel.y + 5, TEXT, true);
		graphics.text(this.font, "x", x + width - 12, panel.y + 5, TEXT_DIM, true);

		// Body background.
		int bodyTop = panel.y + HEADER_H + 1;
		int bodyBottom = panel.y + HEADER_H + Math.max(rowsHeight(panel) + 5, 22);
		graphics.fill(x, bodyTop, x + width, bodyBottom, BASE_80);

		int rowTop = panel.y + HEADER_H + 3 - panel.scroll;
		panel.top = rowTop;
		int visibleBottom = this.height - 16;

		graphics.enableScissor(x, bodyTop, x + width, Math.min(visibleBottom, Math.max(bodyBottom + 2, bodyTop + 8)));

		for (Row row : rows) {
			if (row.panel != panel) {
				continue;
			}

			float target = openModule == row.module ? 1.0f : 0.0f;
			row.expansion = Mth.lerp(0.4f, row.expansion, target);

			if (target == 0 && row.expansion < 0.02f) {
				row.expansion = 0;
			}

			row.top = rowTop;
			int settingsHeight = Math.round(settingsHeight(row.module) * row.expansion);
			row.bottom = rowTop + ROW_H + settingsHeight;
			row.hovered = mouseX >= x && mouseX <= x + width && mouseY >= rowTop && mouseY < rowTop + ROW_H;

			// Row: enabled modules get an accent left bar, hover gets a lighter fill.
			if (row.module.isEnabled()) {
				graphics.fill(x, rowTop, x + 2, rowTop + ROW_H, ACCENT);
			}

			if (row.hovered) {
				graphics.fill(x + 2, rowTop, x + width, rowTop + ROW_H, MODULE_HOVER);
			}

			int nameColor = row.module.isEnabled() ? ACCENT : TEXT;
			graphics.text(this.font, row.module.name(), x + 8, rowTop + 4, nameColor, true);

			String key = keyLabel(row.module);

			if (!key.isEmpty()) {
				graphics.text(this.font, key, x + width - 14 - this.font.width(key), rowTop + 4, TEXT_DIM, true);
			}

			// Chevron: "+" collapsed, "-" expanded, like LiquidBounce's expand icon.
			String chevron = openModule == row.module ? "-" : "+";

			if (!row.module.settings().isEmpty()) {
				graphics.text(this.font, chevron, x + width - 10, rowTop + 4, TEXT_DIM, true);
			}

			rowTop += ROW_H;

			if (settingsHeight > 0) {
				extractSettings(graphics, row, x, rowTop, row.expansion, width);
				rowTop += settingsHeight;
			}
		}

		graphics.disableScissor();

		// Border drawn last so rows can never bleed outside the panel.
		int borderBottom = Math.min(visibleBottom, bodyBottom);

		if (borderBottom < this.height - 16) {
			graphics.fill(x, borderBottom, x + width, borderBottom + 2, BASE_50);
		}

		graphics.fill(x, panel.y + HEADER_H - 2, x + 1, borderBottom, ACCENT);
		graphics.fill(x + width - 1, panel.y + HEADER_H - 2, x + width, borderBottom, ACCENT);
		graphics.fill(x, borderBottom - 1, x + width, borderBottom, ACCENT);

		// Scroll indicator.
		int contentHeight = rowsHeight(panel);

		if (contentHeight > visibleBottom - bodyTop) {
			float ratio = (visibleBottom - bodyTop) / (float) contentHeight;
			int barHeight = Math.max(8, Math.round(ratio * (borderBottom - bodyTop)));
			int maxScroll = Math.max(1, contentHeight - (visibleBottom - bodyTop));
			int offset = Math.round((panel.scroll / (float) maxScroll) * (borderBottom - bodyTop - barHeight));
			graphics.fill(x + width - 2, bodyTop + offset, x + width - 1, bodyTop + offset + barHeight, ACCENT);
		}
	}

	private void extractSettings(GuiGraphicsExtractor graphics, Row row, int x, int top, float expansion, int width) {
		int height = Math.round(settingsHeight(row.module) * expansion);
		graphics.fill(x + 1, top, x + width - 1, top + height, BASE_50);
		graphics.fill(x + 1, top, x + 2, top + height, ACCENT);

		int line = top + 1;

		int controlX = x + width - 22;

		for (Setting<?> setting : row.module.settings()) {
			if (setting instanceof BoolSetting bool) {
				graphics.text(this.font, clip(bool.label(), controlX - (x + 7) - 3), x + 7, line + 4, TEXT_DIM, true);
				extractSwitch(graphics, controlX, line + 3, bool.get());
			} else if (setting instanceof IntSetting integer) {
				// Label left, numeric value right on the same line, track below.
				String value = Integer.toString(integer.getInt());
				graphics.text(this.font, value, controlX - this.font.width(value), line + 1, TEXT, true);
				graphics.text(this.font, clip(integer.label(), controlX - (x + 7) - 3 - this.font.width(value) - 4),
						x + 7, line + 1, TEXT_DIM, true);
				extractSlider(graphics, x + 7, line + 11, width - 24, rangeOf(integer), integer.getInt());
			} else if (setting instanceof ColorSetting color) {
				graphics.text(this.font, clip(color.label(), controlX - (x + 7) - 3), x + 7, line + 4, TEXT_DIM, true);
				graphics.fill(controlX, line + 3, controlX + 15, line + 11, color.argb());
				outline(graphics, controlX, line + 3, 15, 8, 0x77FFFFFF);
			} else {
				graphics.text(this.font, clip(setting.label(), width - 14), x + 7, line + 4, TEXT_DIM, true);
			}

			line += SETTING_H;
		}
	}

	private void extractSwitch(GuiGraphicsExtractor graphics, int x, int y, boolean on) {
		int width = 18;
		int height = 8;
		graphics.fill(x, y, x + width, y + height, on ? ACCENT : 0xFF3A3A3A);
		int knobX = on ? x + width - 7 : x + 1;
		graphics.fill(knobX, y + 1, knobX + 6, y + height - 1, TEXT);
	}

	private void extractSlider(GuiGraphicsExtractor graphics, int x, int y, int width, int[] range, int value) {
		graphics.fill(x, y - 1, x + width, y + 1, 0x66000000);
		float progress = (value - range[0]) / (float) Math.max(1, range[1] - range[0]);
		int filled = Math.round(width * Mth.clamp(progress, 0, 1));
		graphics.fill(x, y - 1, x + filled, y + 1, ACCENT);
		// LiquidBounce's noUi-handle: a 12px round dot on a 2px track.
		int dotX = x + filled;
		graphics.fill(dotX - 2, y - 3, dotX + 2, y + 3, TEXT);
	}

	private void extractHudEditor(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int x = (this.width - 220) / 2;
		int y = 40;
		graphics.fill(x, y, x + 220, y + 110, BASE_90);
		graphics.fill(x, y, x + 220, y + 2, ACCENT);
		graphics.fill(x, y + 108, x + 220, y + 110, ACCENT);
		graphics.text(this.font, "HUD Editor", x + 8, y + 8, TEXT, true);

		int line = y + 26;

		for (Module module : ModuleManager.all()) {
			if (!(module instanceof ru.arena.educlient.client.module.HudModule) || !module.isEnabled()) {
				continue;
			}

			graphics.fill(x + 6, line, x + 214, line + 14, BASE_50);
			graphics.text(this.font, module.name(), x + 10, line + 3, TEXT, true);
			graphics.text(this.font, "< drag >", x + 160, line + 3, TEXT_DIM, true);
			line += 16;

			if (line > y + 90) {
				break;
			}
		}

		if (line == y + 26) {
			graphics.text(this.font, "No HUD elements enabled", x + 8, line + 3, TEXT_DIM, true);
		}

		this.pickerPanel = null;
	}

	private void extractPicker(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (picker == null) {
			return;
		}

		int px = picker.x;
		int py = picker.y;

		// Drop shadow, panel, accent header.
		graphics.fill(px - 1, py - 1, px + ColorEditor.WIDTH + 1, py + ColorEditor.HEIGHT + 1, BASE_50);
		graphics.fill(px, py, px + ColorEditor.WIDTH, py + ColorEditor.HEIGHT, 0xFF0B0B0B);
		graphics.fill(px, py, px + ColorEditor.WIDTH, py + 12, ACCENT);
		graphics.text(this.font, "Colour", px + 6, py + 3, TEXT, true);
		String hex = pickerSetting.hex();
		graphics.text(this.font, hex, px + ColorEditor.WIDTH - 6 - this.font.width(hex), py + 3, TEXT, true);
		graphics.text(this.font, "x", px + ColorEditor.WIDTH - 16, py + 3, TEXT_DIM, true);

		// Saturation / value square.
		int svX = px + 6;
		int svY = py + 18;
		int svW = 66;
		int svH = 66;

		for (int i = 0; i < svH; i += 2) {
			float value = 1.0f - i / (float) (svH - 1);
			for (int j = 0; j < svW; j += 2) {
				float saturation = j / (float) (svW - 1);
				int cell = hsvToRgb(picker.hue, saturation, value);
				graphics.fill(svX + j, svY + i, svX + j + 2, svY + i + 2, 0xFF000000 | cell);
			}
		}

		outline(graphics, svX - 1, svY - 1, svW + 2, svH + 2, 0x88FFFFFF);
		int cursorX = svX + Math.round(picker.saturation * (svW - 1));
		int cursorY = svY + Math.round((1.0f - picker.value) * (svH - 1));
		outline(graphics, cursorX - 2, cursorY - 2, 5, 5, 0xFFFFFFFF);
		outline(graphics, cursorX - 3, cursorY - 3, 7, 7, 0x88000000);

		// Hue strip, 12 stepped bands like a real hue bar.
		int hueX = svX + svW + 8;
		int hueY = svY;
		int hueW = 10;
		int hueH = svH;

		for (int i = 0; i < hueH; i++) {
			float hue = i / (float) (hueH - 1) * 360.0f;
			graphics.fill(hueX, hueY + i, hueX + hueW, hueY + i + 1, 0xFF000000 | hsvToRgb(hue, 1.0f, 1.0f));
		}

		outline(graphics, hueX - 1, hueY - 1, hueW + 2, hueH + 2, 0x88FFFFFF);
		int hueCursorY = hueY + Math.round(picker.hue / 360.0f * (hueH - 1));
		graphics.fill(hueX - 2, hueCursorY - 1, hueX + hueW + 2, hueCursorY + 1, 0xFFFFFFFF);

		// Preview + hex string for quick reading.
		int previewY = svY + svH + 8;
		graphics.fill(svX, previewY, svX + 30, previewY + 10, pickerSetting.argb());
		outline(graphics, svX, previewY, 30, 10, 0x66FFFFFF);

		// Palette row: quick picks under the preview.
		int paletteY = previewY + 13;
		// Fit all swatches inside the panel width, whatever the count is.
		int count = ColorEditor.PALETTE.length;
		int cellW = Math.max(4, (ColorEditor.WIDTH - 12) / count - 1);

		for (int i = 0; i < count; i++) {
			int cellX = svX + i * (cellW + 1);
			graphics.fill(cellX, paletteY, cellX + cellW, paletteY + 8, 0xFF000000 | ColorEditor.PALETTE[i]);
		}

		String rgb = "R " + pickerSetting.red() + "  G " + pickerSetting.green() + "  B " + pickerSetting.blue();
		graphics.text(this.font, rgb, px + 6, py + ColorEditor.HEIGHT - 22, TEXT_DIM, true);
		graphics.text(this.font, "LMB pick, ESC close", px + 6, py + ColorEditor.HEIGHT - 11, TEXT_DIM, true);
	}

	/** Hover tooltip with the module description, like LiquidBounce's description box. */
	private void extractDescription(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (activeTab != 0) {
			return;
		}

		for (Row row : rows) {
			if (!row.hovered || row.module.description().isEmpty()) {
				continue;
			}

			List<String> lines = wrap(row.module.description(), 150);
			int width = 0;

			for (String line : lines) {
				width = Math.max(width, this.font.width(line));
			}

			int boxW = width + 10;
			int boxH = lines.size() * 10 + 6;
			int boxX = Math.min(mouseX + 8, this.width - boxW - 4);
			int boxY = Math.min(mouseY + 10, this.height - boxH - 14);

			graphics.fill(boxX - 1, boxY - 1, boxX + boxW + 1, boxY + boxH + 1, BASE_50);
			graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xF2000000);
			graphics.fill(boxX, boxY, boxX + 2, boxY + boxH, ACCENT);

			int lineY = boxY + 4;

			for (String line : lines) {
				graphics.text(this.font, line, boxX + 7, lineY, TEXT_DIM, true);
				lineY += 10;
			}

			return;
		}
	}

	/** Greedy word wrap for the description tooltip. */
	private List<String> wrap(String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();

		for (String word : text.split(" ")) {
			String candidate = line.isEmpty() ? word : line + " " + word;

			if (this.font.width(candidate) > maxWidth && !line.isEmpty()) {
				lines.add(line.toString());
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(candidate);
			}
		}

		if (!line.isEmpty()) {
			lines.add(line.toString());
		}

		return lines;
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

		// Tabs first: they are always on top.
		int tabWidth = 0;

		for (String tab : TAB_NAMES) {
			tabWidth += this.font.width(tab) + 18;
		}

		int tabX = (this.width - tabWidth) / 2 - 4;

		if (mouseY >= 1 && mouseY < 1 + TAB_H) {
			int cursor = tabX;

			for (int i = 0; i < TAB_NAMES.length; i++) {
				int width = this.font.width(TAB_NAMES[i]) + 18;

				if (mouseX >= cursor && mouseX < cursor + width) {
					activeTab = i;
					return true;
				}

				cursor += width;
			}
		}

		if (activeTab == 1) {
			return false;
		}

		// Colour picker gets the click before anything under it.
		if (picker != null && handlePickerClick(mouseX, mouseY, event.button() - 1)) {
			return true;
		}

		for (PanelState panel : panels) {
			if (mouseX >= panel.x && mouseX <= panel.x + PANEL_W
					&& mouseY >= panel.y && mouseY <= panel.y + HEADER_H - 2) {
				panel.dragging = true;
				panel.grabX = (int) (mouseX - panel.x);
				panel.grabY = (int) (mouseY - panel.y);
				return true;
			}
		}

		for (Row row : rows) {
			int panelX = row.panel.x;

			if (mouseX < panelX || mouseX > panelX + PANEL_W || mouseY < row.top || mouseY >= row.bottom) {
				continue;
			}

			if (mouseY < row.top + ROW_H) {
				if (mouseX >= panelX + PANEL_W - 12) {
					if (!row.module.settings().isEmpty()) {
						openModule = openModule == row.module ? null : row.module;
					}

					return true;
				}

				if (mouseX <= panelX + 22) {
					bindingModule = bindingModule == row.module ? null : row.module;
					return true;
				}

				row.module.toggle();
				ClientConfig.save();
				return true;
			}

			return handleSettingClick(row, panelX, mouseX, mouseY);
		}

		return false;
	}

	private boolean handleSettingClick(Row row, int panelX, double mouseX, double mouseY) {
		int line = row.top + ROW_H + 1;

		for (Setting<?> setting : row.module.settings()) {
			if (mouseY >= line && mouseY < line + SETTING_H) {
				if (setting instanceof ColorSetting color) {
					openPicker(color);
				} else if (setting instanceof IntSetting integer) {
					int[] range = rangeOf(integer);
					double ratio = (mouseX - (panelX + 8)) / (double) (PANEL_W - 16);
					integer.set((int) Math.round(Mth.clamp(ratio, 0, 1) * (range[1] - range[0]) + range[0]));
				} else {
					setting.cycle();
				}

				ClientConfig.save();
				return true;
			}

			line += SETTING_H;
		}

		return false;
	}

	private void openPicker(ColorSetting setting) {
		this.pickerSetting = setting;
		this.picker = new ColorEditor(setting);

		// Fixed anchor at the bottom-right: it never covers the panels and stays
		// inside the 320x240 GUI grid.
		this.picker.x = this.width - ColorEditor.WIDTH - 6;
		this.picker.y = this.height - ColorEditor.HEIGHT - 16;
	}

	/** Internal HSV state of the picker. */
	private static final class ColorEditor {
		static final int WIDTH = 118;
		static final int HEIGHT = 150;
		static final int[] PALETTE = {
				0xFF5555, 0xFF9A3C, 0xFFD75F, 0xA0FF4B, 0x4BFF7A, 0x3CFFC8,
				0x4BD2FF, 0x4B7CFF, 0x8A4BFF, 0xFF4BEA, 0xFF8FCB
		};

		float hue;
		float saturation;
		float value;
		int x;
		int y;

		ColorEditor(ColorSetting setting) {
			this.hue = setting.hue();
			this.saturation = setting.saturation();
			this.value = setting.valueBrightness();
		}
	}

	private boolean handlePickerClick(double mouseX, double mouseY, int button) {
		int svX = picker.x + 6;
		int svY = picker.y + 18;
		int svW = 66;
		int svH = 66;
		int hueX = svX + svW + 8;

		// Close button.
		if (mouseY >= picker.y && mouseY < picker.y + 12 && mouseX >= picker.x + ColorEditor.WIDTH - 18) {
			closePicker();
			return true;
		}

		if (mouseX >= svX && mouseX <= svX + svW && mouseY >= svY && mouseY <= svY + svH) {
			updateSv(mouseX, mouseY);
			return true;
		}

		if (mouseX >= hueX && mouseX <= hueX + 10 && mouseY >= svY && mouseY <= svY + svH) {
			picker.hue = (float) Mth.clamp((mouseY - svY) / (double) (svH - 1), 0, 1) * 360.0f;
			applyPicker();
			return true;
		}

		// Palette swatches.
		int paletteY = svY + svH + 8 + 14;

		int count = ColorEditor.PALETTE.length;
		int cellW = Math.max(4, (ColorEditor.WIDTH - 12) / count - 1);

		if (mouseY >= paletteY && mouseY < paletteY + 8 && mouseX >= svX && mouseX < svX + count * (cellW + 1)) {
			int index = (int) ((mouseX - svX) / (cellW + 1));

			if (index >= 0 && index < ColorEditor.PALETTE.length) {
				pickerSetting.set(Integer.valueOf(ColorEditor.PALETTE[index]));
				picker.hue = pickerSetting.hue();
				picker.saturation = pickerSetting.saturation();
				picker.value = pickerSetting.valueBrightness();
				ClientConfig.save();
			}

			return true;
		}

		return false;
	}

	private void updateSv(double mouseX, double mouseY) {
		int svX = picker.x + 6;
		int svY = picker.y + 18;
		picker.saturation = (float) Mth.clamp((mouseX - svX) / 65.0, 0, 1);
		picker.value = 1.0f - (float) Mth.clamp((mouseY - svY) / 65.0, 0, 1);
		applyPicker();
	}

	private void applyPicker() {
		if (picker == null || pickerSetting == null) {
			return;
		}

		pickerSetting.setHsv(picker.hue, picker.saturation, picker.value);
		ClientConfig.save();
	}

	private void closePicker() {
		picker = null;
		pickerSetting = null;
	}

	@Override
	public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double deltaX, double deltaY) {
		if (picker != null && event.button() - 1 == 0) {
			int svX = picker.x + 6;
			int svY = picker.y + 18;

			if (event.x() >= svX && event.x() <= svX + 66 && event.y() >= svY && event.y() <= svY + 66) {
				updateSv(event.x(), event.y());
				return true;
			}
		}

		for (PanelState panel : panels) {
			if (panel.dragging) {
				panel.x = (int) Mth.clamp(event.x() - panel.grabX, 0, this.width - PANEL_W);
				panel.y = (int) Mth.clamp(event.y() - panel.grabY, 20, this.height - 40);
				layoutRows();
				return true;
			}
		}

		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
		for (PanelState panel : panels) {
			panel.dragging = false;
		}

		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (super.mouseScrolled(mouseX, mouseY, horizontal, vertical)) {
			return true;
		}

		for (PanelState panel : panels) {
			if (mouseX >= panel.x && mouseX <= panel.x + PANEL_W && mouseY >= panel.y) {
				panel.scroll = (int) Mth.clamp(panel.scroll - vertical * 10, 0, maxScroll(panel));
				return true;
			}
		}

		return false;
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
			if (picker != null) {
				closePicker();
				return true;
			}

			onClose();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		bindingModule = null;
		closePicker();
		ClientConfig.save();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ------------------------------------------------------------------
	// Helpers
	// ------------------------------------------------------------------

	private int rowsHeight(PanelState panel) {
		int height = 0;

		for (Row row : rows) {
			if (row.panel == panel) {
				height += ROW_H + (openModule == row.module ? settingsHeight(row.module) : 0);
			}
		}

		return height;
	}

	private int settingsHeight(Module module) {
		return module.settings().size() * SETTING_H + 2;
	}

	private int maxScroll(PanelState panel) {
		int body = this.height - 16 - (panel.y + HEADER_H + 2);
		return Math.max(0, rowsHeight(panel) - Math.max(0, body));
	}

	private int[] rangeOf(IntSetting setting) {
		return new int[] {setting.min(), setting.max()};
	}

	private String keyLabel(Module module) {
		if (module.key() == -1) {
			return "";
		}

		if (module.keyIsMouse()) {
			return "M" + module.key();
		}

		String name = InputConstants.Type.KEYBOARD.getOrCreate(module.key()).getDisplayName().getString();
		return name.length() > 4 ? name.substring(0, 4) : name;
	}

	private static String categoryName(ModuleCategory category) {
		String key = Component.translatable(category.translationKey()).getString();

		// Four panels have to share 320 GUI units, so long category names are cut.
		return key.length() > 9 ? key.substring(0, 9) : key;
	}

	/** HSV to packed RGB; kept local so the picker has no external dependency. */
	private static int hsvToRgb(float hue, float saturation, float value) {
		float h = (hue % 360.0f + 360.0f) % 360.0f / 60.0f;
		int sector = (int) Math.floor(h);
		float f = h - sector;
		float p = value * (1.0f - saturation);
		float q = value * (1.0f - saturation * f);
		float t = value * (1.0f - saturation * (1.0f - f));

		float r;
		float g;
		float b;

		switch (sector % 6) {
			case 0 -> {
				r = value;
				g = t;
				b = p;
			}
			case 1 -> {
				r = q;
				g = value;
				b = p;
			}
			case 2 -> {
				r = p;
				g = value;
				b = t;
			}
			case 3 -> {
				r = p;
				g = q;
				b = value;
			}
			case 4 -> {
				r = t;
				g = p;
				b = value;
			}
			default -> {
				r = value;
				g = p;
				b = q;
			}
		}

		return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
	}

	/** Truncates a label with an ellipsis so it never collides with a control. */
	private String clip(String text, int maxWidth) {
		if (this.font.width(text) <= maxWidth) {
			return text;
		}

		String result = text;

		while (!result.isEmpty() && this.font.width(result) > maxWidth) {
			result = result.substring(0, result.length() - 1);
		}

		return result;
	}

	/** 1px rectangle outline using four fills (GuiGraphicsExtractor has fill only). */
	private static void outline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
		graphics.fill(x, y, x + width, y + 1, color);
		graphics.fill(x, y + height - 1, x + width, y + height, color);
		graphics.fill(x, y, x + 1, y + height, color);
		graphics.fill(x + width - 1, y, x + width, y + height, color);
	}
}
