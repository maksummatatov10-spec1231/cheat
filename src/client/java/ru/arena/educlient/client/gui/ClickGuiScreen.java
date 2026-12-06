package ru.arena.educlient.client.gui;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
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
 * ClickGUI in the spirit of LiquidBounce's menu, written from scratch (MIT):
 * one window per category, each window is a list of module rows; clicking a row
 * opens an inline settings panel with animated height. Windows can be dragged
 * by their header and every colour setting gets per-channel sliders.
 */
public class ClickGuiScreen extends Screen {
	private static final int PANEL_WIDTH = 140;
	private static final int HEADER_HEIGHT = 16;
	private static final int ROW_HEIGHT = 15;
	private static final int PADDING = 3;

	private static final int COLOR_BG = 0xF0141414;
	private static final int COLOR_HEADER = 0xFF1F6F6F;
	private static final int COLOR_HEADER_TEXT = 0xFF9FF7F7;
	private static final int COLOR_ROW_ON = 0xFF2E7D32;
	private static final int COLOR_ROW_OFF = 0xFF2A2A2A;
	private static final int COLOR_ROW_HOVER = 0xFF3A3A3A;
	private static final int COLOR_TEXT = 0xFFFFFFFF;
	private static final int COLOR_DIM = 0xFF9E9E9E;
	private static final int COLOR_ACCENT = 0xFF55FFFF;

	private static final PanelState[] PANELS = {
			new PanelState(ModuleCategory.RENDER, 12),
			new PanelState(ModuleCategory.HUD, 162),
			new PanelState(ModuleCategory.CLIENT, 312)
	};

	private final List<Row> rows = new ArrayList<>();
	private EditBox searchBox;
	private String filter = "";
	private Module openModule;
	private Module bindingModule;
	private float openProgress;

	/** Opens the settings of {@code module}; used by the gametest screenshot. */
	public void openSettings(Module module) {
		this.openModule = module;
		layoutRows();
	}

	/** Mutable window state, kept across screen instances. */
	private static final class PanelState {
		final ModuleCategory category;
		int x;
		int y = 42;
		boolean dragging;
		int dragOffsetX;
		int dragOffsetY;
		int scroll;

		PanelState(ModuleCategory category, int x) {
			this.category = category;
			this.x = x;
		}
	}

	/** One clickable module row with its animated settings area. */
	private static final class Row {
		final Module module;
		final PanelState panel;
		int y;
		int height = ROW_HEIGHT;
		float expansion;

		Row(Module module, PanelState panel) {
			this.module = module;
			this.panel = panel;
		}
	}

	public ClickGuiScreen() {
		super(Component.literal(EduClient.MOD_NAME));
	}

	@Override
	protected void init() {
		this.searchBox = this.addRenderableWidget(new EditBox(this.font, 8, 8, 160, 18, Component.literal("Search")));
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
			int y = panel.y + HEADER_HEIGHT;

			for (Module module : ModuleManager.byCategory(panel.category)) {
				if (!needle.isEmpty() && !module.name().toLowerCase(Locale.ROOT).contains(needle)) {
					continue;
				}

				Row row = new Row(module, panel);
				row.y = y;
				rows.add(row);
				y += ROW_HEIGHT;
			}

			panel.y = Math.max(42, Math.min(this.height - 30, panel.y));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, this.width, this.height, 0x70000000);

		graphics.text(this.font, EduClient.MOD_NAME, 8, this.height - 14, COLOR_ACCENT, true);
		graphics.text(this.font, "Minecraft " + EduClient.TARGET_MC, 8 + this.font.width(EduClient.MOD_NAME) + 6,
				this.height - 14, COLOR_DIM, true);

		if (openModule != null) {
			openProgress = Mth.lerp(0.35f, openProgress, 1.0f);
		} else {
			openProgress = 0;
		}

		for (PanelState panel : PANELS) {
			extractPanel(graphics, panel, mouseX, mouseY);
		}

		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	private void extractPanel(GuiGraphicsExtractor graphics, PanelState panel, int mouseX, int mouseY) {
		int x = panel.x;
		int y = panel.y;

		// Header
		graphics.fill(x, y, x + PANEL_WIDTH, y + HEADER_HEIGHT, COLOR_HEADER);
		graphics.text(this.font, Component.translatable(panel.category.translationKey()).getString(),
				x + 5, y + 4, COLOR_HEADER_TEXT, true);

		int height = HEADER_HEIGHT;
		int rowY = y + HEADER_HEIGHT - panel.scroll;
		int bottomLimit = this.height - 24;

		for (Row row : rows) {
			if (row.panel != panel) {
				continue;
			}

			boolean isOpen = openModule == row.module;
			float target = isOpen ? 1.0f : 0.0f;
			row.expansion = Mth.lerp(0.4f, row.expansion, target);

			if (row.expansion < 0.01f) {
				row.expansion = 0;
			}

			int settingsHeight = settingsHeight(row.module);
			int expanded = Math.round(settingsHeight * row.expansion);

			row.y = rowY;
			boolean hovered = mouseX >= x && mouseX <= x + PANEL_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;

			if (rowY + ROW_HEIGHT > bottomLimit) {
				// Rows below the screen are only reachable by scrolling this panel.
				rowY += ROW_HEIGHT;

				if (expanded > 0) {
					rowY += expanded;
				}

				height += ROW_HEIGHT + expanded;
				continue;
			}

			int background = row.module.isEnabled() ? COLOR_ROW_ON : (hovered ? COLOR_ROW_HOVER : COLOR_ROW_OFF);
			graphics.fill(x + 1, rowY, x + PANEL_WIDTH - 1, rowY + ROW_HEIGHT - 1, background);

			// Accent bar on the left for enabled modules.
			if (row.module.isEnabled()) {
				graphics.fill(x + 1, rowY, x + 3, rowY + ROW_HEIGHT - 1, COLOR_ACCENT);
			}

			graphics.text(this.font, row.module.name(), x + 6, rowY + 4, COLOR_TEXT, true);

			// Bind indicator and settings chevron.
			if (bindingModule == row.module) {
				String hint = "key...";
				graphics.text(this.font, hint, x + PANEL_WIDTH - 12 - this.font.width(hint), rowY + 4, COLOR_ACCENT, true);
			} else if (row.module.key() != -1) {
				String key = keyLabel(row.module);
				graphics.text(this.font, key, x + PANEL_WIDTH - 12 - this.font.width(key), rowY + 4, COLOR_DIM, true);
			}

			String chevron = isOpen ? "v" : ">";
			graphics.text(this.font, chevron, x + PANEL_WIDTH - 10, rowY + 4, COLOR_DIM, true);

			rowY += ROW_HEIGHT;

			if (expanded > 0) {
				extractSettings(graphics, row, x, rowY, expanded);
				rowY += expanded;
			}

			height += ROW_HEIGHT + expanded;
		}

		// Window background outline, drawn behind rows is not possible in one pass,
		// so draw a thin border around the whole window.
		graphics.fill(x, y, x + PANEL_WIDTH, y + 1, COLOR_ACCENT);
		graphics.fill(x, y + height - 1, x + PANEL_WIDTH, y + height, COLOR_ACCENT);
		graphics.fill(x, y, x + 1, y + height, COLOR_ACCENT);
		graphics.fill(x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + height, COLOR_ACCENT);
	}

	private void extractSettings(GuiGraphicsExtractor graphics, Row row, int x, int y, int height) {
		graphics.fill(x + 1, y, x + PANEL_WIDTH - 1, y + height, 0xFF1A1A1A);

		int line = y + 3;

		for (Setting<?> setting : row.module.settings()) {
			if (setting instanceof ColorSetting color) {
				for (int channel = 0; channel < 3; channel++) {
					int amount = color.channel(channel);
					String label = color.channelName(channel) + " " + amount;

					graphics.text(this.font, label, x + 8, line + 2, COLOR_TEXT, true);
					int barX = x + 46;
					int barWidth = PANEL_WIDTH - 58;
					graphics.fill(barX, line + 2, barX + barWidth, line + 8, 0xFF000000);
					int filled = Math.round(barWidth * (amount / 255.0f));
					int barColor = switch (channel) {
						case 0 -> 0xFF000000 | (amount << 16);
						case 1 -> 0xFF000000 | (amount << 8);
						default -> 0xFF000000 | amount;
					};
					graphics.fill(barX, line + 2, barX + filled, line + 8, barColor);
					line += 10;
				}

				// Colour preview strip.
				graphics.fill(x + PANEL_WIDTH - 12, line - 28, x + PANEL_WIDTH - 6, line - 6, color.argb());
			} else {
				String label = setting.label() + ": " + valueLabel(setting);
				graphics.text(this.font, label, x + 8, line + 2, COLOR_TEXT, true);
				line += 11;
			}
		}
	}

	private int settingsHeight(Module module) {
		int height = 2;

		for (Setting<?> setting : module.settings()) {
			height += setting instanceof ColorSetting ? 30 : 11;
		}

		return height + 3;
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

	// ------------------------------------------------------------------
	// Input
	// ------------------------------------------------------------------

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button() - 1; // SDL codes are 1-based: 1 = left

		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		if (button != 0) {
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

			if (mouseX >= x && mouseX <= x + PANEL_WIDTH && mouseY >= row.y && mouseY < row.y + ROW_HEIGHT) {
				// Clicking the bind label starts capture; right-click clears the bind.
				if (mouseX >= x + PANEL_WIDTH - 12 - 26 && mouseX < x + PANEL_WIDTH - 12) {
					bindingModule = bindingModule == row.module ? null : row.module;
					return true;
				}

				if (mouseX >= x + PANEL_WIDTH - 12) {
					openModule = openModule == row.module ? null : row.module;
					layoutRows();
					return true;
				}

				row.module.toggle();
				ClientConfig.save();
				return true;
			}

			int settingsTop = row.y + ROW_HEIGHT;
			int settingsBottom = settingsTop + Math.round(settingsHeight(row.module) * row.expansion);

			if (openModule == row.module && mouseY >= settingsTop && mouseY < settingsBottom) {
				return handleSettingClick(row.module, x, settingsTop, mouseX, mouseY);
			}
		}

		return false;
	}

	private boolean handleSettingClick(Module module, int x, int top, double mouseX, double mouseY) {
		int line = top + 3;

		for (Setting<?> setting : module.settings()) {
			if (setting instanceof ColorSetting color) {
				for (int channel = 0; channel < 3; channel++) {
					if (mouseX >= x + 46 && mouseX <= x + PANEL_WIDTH - 12
							&& mouseY >= line + 2 && mouseY <= line + 8) {
						double ratio = (mouseX - (x + 46)) / (double) (PANEL_WIDTH - 58);
						int amount = (int) Math.round(Mth.clamp(ratio, 0, 1) * 255);
						color.setChannel(channel, amount);
						ClientConfig.save();
						return true;
					}

					line += 10;
				}
			} else {
				if (mouseY >= line && mouseY < line + 10) {
					setting.cycle();
					ClientConfig.save();
					return true;
				}

				line += 11;
			}
		}

		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
			return true;
		}

		for (PanelState panel : PANELS) {
			if (mouseX >= panel.x && mouseX <= panel.x + PANEL_WIDTH && mouseY >= panel.y) {
				panel.scroll = (int) Mth.clamp(panel.scroll - verticalAmount * ROW_HEIGHT, 0, maxScroll(panel));
				return true;
			}
		}

		return false;
	}

	/** How far this panel may scroll: total content height minus visible space. */
	private int maxScroll(PanelState panel) {
		int content = 0;

		for (Row row : rows) {
			if (row.panel == panel) {
				content += ROW_HEIGHT + (openModule == row.module ? settingsHeight(row.module) : 0);
			}
		}

		int visible = Math.max(0, this.height - 24 - (panel.y + HEADER_HEIGHT));
		return Math.max(0, content - visible);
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
				panel.y = (int) Mth.clamp(event.y() - panel.dragOffsetY, 0, this.height - 20);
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
		openModule = null;
		ClientConfig.save();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
