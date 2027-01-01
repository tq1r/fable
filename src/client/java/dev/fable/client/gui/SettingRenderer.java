package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.ColorSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.KeybindSetting;
import dev.fable.client.module.settings.Setting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.module.settings.TextSetting;
import dev.fable.client.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;

final class SettingRenderer {
	static final int ROW_HEIGHT = 20;
	static final int ROW_GAP = 4;
	static final int COLOR_PICKER_HEIGHT = 56;
	private static final int[] COLOR_PRESETS = new int[] { -1448488, -924474, -4608620, -4621976, -7381676, -4150880, -9603976, -7300710, -10127494, -8878978, -7891841, -1513502 };
	private static final int SWATCH_SIZE = 12;
	private static final int SWATCH_GAP = 2;
	private static final int SWATCHES_PER_ROW = 4;
	private static final int TEXT_PRIMARY = ClickGui.TEXT;
	private static final int TEXT_MUTED = ClickGui.MUTED;
	private static final int TEXT_DIM = ClickGui.DIM;
	private static final int ACCENT_BLUE = ClickGui.CREAM_DIM;
	private static final int ACCENT_EMBER = 0xFFF2EEE3;  // mono highlight
	private static final int ACCENT_SILVER = ClickGui.CREAM;
	private static final int BORDER_DIM = ClickGui.LINE;
	private static final int BORDER_BRIGHT = -11906993;
	private static final int TOGGLE_ON = ClickGui.CREAM_DIM;
	private static final int TOGGLE_OFF = -14341072;
	private static final int TOGGLE_TRACK_ON = -11843265;
	private static final int ROW_HOVER_TINT = 0xAFFFFFF;
	// Slider track accent-colored (per ref: tracks use ClickGui.CREAM, not grey).
	// Empty track uses the dimmer accent (CREAM_DIM); filled portion uses the
	// bright accent (CREAM) so the contrast is still visible at a glance.
	private static final int SLIDER_TRACK = ClickGui.CREAM_DIM;
	private static final int SLIDER_FILL = ClickGui.CREAM;
	private static final int SLIDER_THUMB = ClickGui.TEXT;
	// Down-arrow chevron used by the cycle/dropdown pill (replaces "< value >").
	private static final String DROPDOWN_CHEVRON = "\u25be"; // ▾ small down-pointing triangle
	// Right chevron used by the color swatch to indicate it's expandable.
	private static final String SWATCH_CHEVRON = ">";
	private static SliderSetting draggedSlider = null;
	private static int sliderTrackX = 0;
	private static int sliderTrackWidth = 0;

	private SettingRenderer() {
	}

	static int measureSettingsHeight(Module module, int w) {
		int rowY = 0;
		int settingIdx = 0;
		for (Setting s : module.getSettings()) {
			// Hide the keybind row entirely when the module is unbound (-1).
			// This keeps the settings drawer compact for modules without keybinds
			// (HUD modules, theme preset modules, etc.).
			if (s instanceof KeybindSetting && module.getKeybind() == -1) continue;
			if (settingIdx > 0 && settingIdx % 5 == 0) {
				rowY += 3;
			}
			++settingIdx;
			rowY += 20;
		}
		return rowY > 0 ? rowY - 4 : 0;
	}

	static int render(GuiGraphics ctx, Module module, int x, int y, int w, double alpha, int mouseX, int mouseY, SettingHost host) {
		int rowY = y;
		int settingIdx = 0;
		for (Setting s : module.getSettings()) {
			boolean hovered;
			// Skip keybind row entirely when the module is unbound (-1).
			if (s instanceof KeybindSetting && module.getKeybind() == -1) continue;
			if (settingIdx > 0 && settingIdx % 5 == 0) {
				int divY = rowY - 1;
				ctx.fill(x - 4, divY, x + w + 4, divY + 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.5));
				rowY += 3;
			}
			++settingIdx;
			hovered = mouseX >= x - 4 && mouseX <= x + w + 4 && mouseY >= rowY && mouseY < rowY + 20;
			if (hovered) {
				SettingRenderer.fillRoundedRect(ctx, x - 4, rowY, w + 8, 20, 4, ColorUtil.withAlpha(0xAFFFFFF, alpha));
			}
			ctx.drawString(FableClient.MC.font, s.getName(), x, rowY + (ROW_HEIGHT - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(TEXT_PRIMARY, alpha), false);
			if (s instanceof CheckboxSetting) {
				SettingRenderer.renderToggleSwitch(ctx, (CheckboxSetting) s, x, rowY, w, alpha);
			} else if (s instanceof SliderSetting) {
				SettingRenderer.renderSlider(ctx, (SliderSetting) s, x, rowY, w, alpha);
			} else if (s instanceof CycleSetting) {
				SettingRenderer.renderCyclePill(ctx, (CycleSetting) s, x, rowY, w, alpha, mouseX, mouseY);
			} else if (s instanceof ColorSetting) {
				SettingRenderer.renderColorSetting(ctx, (ColorSetting) s, x, rowY, w, alpha, mouseX, mouseY, host);
			} else if (s instanceof KeybindSetting) {
				SettingRenderer.renderKeybind(ctx, module, x, rowY, w, alpha);
			} else if (s instanceof TextSetting) {
				SettingRenderer.renderTextPill(ctx, (TextSetting) s, x, rowY, w, alpha);
			} else {
				String fallback = "...";
				int fw = FableClient.MC.font.width(fallback);
				ctx.drawString(FableClient.MC.font, fallback, x + w - fw, rowY + (ROW_HEIGHT - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(TEXT_MUTED, alpha), false);
			}
			rowY += 20;
			if (!(s instanceof ColorSetting) || !host.isColorPickerOpenFor((ColorSetting) s)) continue;
			rowY += SettingRenderer.renderColorPicker(ctx, (ColorSetting) s, x, rowY, w, alpha, mouseX, mouseY, host);
		}
		return rowY - y;
	}

	private static void renderToggleSwitch(GuiGraphics ctx, CheckboxSetting cb, int x, int rowY, int w, double alpha) {
		boolean on = cb.isChecked();
		int switchW = 28;
		int switchH = 16;
		int sx = x + w - switchW;
		int sy = rowY + (20 - switchH) / 2;
		int trackColor = on ? ColorUtil.withAlpha(TOGGLE_ON, alpha) : ColorUtil.withAlpha(-14341072, alpha);
		SettingRenderer.fillRoundedRect(ctx, sx, sy, switchW, switchH, 7, trackColor);
		int knobSize = 12;
		int knobX = on ? sx + switchW - knobSize - 2 : sx + 2;
		int knobY = sy + (switchH - knobSize) / 2;
		int knobColor = on ? ClickGui.CREAM : ClickGui.MUTED;
		SettingRenderer.fillRoundedRect(ctx, knobX, knobY, knobSize, knobSize, knobSize / 2, ColorUtil.withAlpha(knobColor, alpha));
		if (on) {
			SettingRenderer.fillRoundedRect(ctx, knobX + 3, knobY + 3, knobSize - 6, knobSize - 6, (knobSize - 6) / 2, ColorUtil.withAlpha(ClickGui.TEXT, alpha * 0.4));
		}
	}

	private static void renderSlider(GuiGraphics ctx, SliderSetting sl, int x, int rowY, int w, double alpha) {
		String valText = sl.getDisplayValue();
		int valW = FableClient.MC.font.width(valText);
		int valX = x + w - valW;
		ctx.drawString(FableClient.MC.font, valText, valX, rowY + (ROW_HEIGHT - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(TEXT_MUTED, alpha), false);
		int trackX1 = x + 60;
		int trackX2 = valX - 8;
		// Slider track sits near the bottom of the row (compact, 5px from the row
		// bottom edge) so the label and value stay above it without crowding.
		int trackY = rowY + ROW_HEIGHT - 5;
		if (trackX2 <= trackX1 + 8) {
			return;
		}
		// Rounded track (r=2) — accent-colored (CREAM_DIM) so the empty portion
		// reads as part of the same accent system as the filled portion, per ref.
		SettingRenderer.fillRoundedRect(ctx, trackX1, trackY - 1, trackX2 - trackX1, 3, 2, ColorUtil.withAlpha(SLIDER_TRACK, alpha));
		double frac = sl.getFraction();
		int thumbX = trackX1 + (int) (frac * (double) (trackX2 - trackX1));
		SettingRenderer.fillRoundedRect(ctx, trackX1, trackY - 1, Math.max(2, thumbX - trackX1), 3, 2, ColorUtil.withAlpha(SLIDER_FILL, alpha));
		int thumbSize = 8;
		int thumbY = trackY - thumbSize / 2 + 1;
		SettingRenderer.fillRoundedRect(ctx, thumbX - thumbSize / 2, thumbY, thumbSize, thumbSize, thumbSize / 2, ColorUtil.withAlpha(SLIDER_THUMB, alpha));
		if (draggedSlider == sl) {
			sliderTrackX = trackX1;
			sliderTrackWidth = trackX2 - trackX1;
		}
	}

	private static void renderCyclePill(GuiGraphics ctx, CycleSetting cy, int x, int rowY, int w, double alpha, int mouseX, int mouseY) {
		// Dropdown pill: dark rounded rect with value text + down-arrow chevron.
		// Format: "[ value ▾ ]"  — replaces the old "< value >" flip-style pill.
		String val = cy.getSelected();
		String label = val + " " + DROPDOWN_CHEVRON;
		int labelW = FableClient.MC.font.width(label);
		int pillW = labelW + 14;
		int pillH = 16;
		int pillX = x + w - pillW;
		int pillY = rowY + (20 - pillH) / 2;
		SettingRenderer.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(-14341072, alpha));
		SettingRenderer.strokeRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(BORDER_DIM, alpha));
		// Whole-pill hover (single click cycles forward; right-click cycles back
		// is handled by the click router — but for simplicity the entire pill
		// cycles forward on LMB).
		boolean hovered = mouseX >= pillX && mouseX <= pillX + pillW && mouseY >= pillY && mouseY <= pillY + pillH;
		if (hovered) {
			SettingRenderer.fillRoundedRect(ctx, pillX + 1, pillY + 1, pillW - 2, pillH - 2, 5, ColorUtil.withAlpha(0xAFFFFFF, alpha));
		}
		ctx.drawString(FableClient.MC.font, val, pillX + 7, pillY + (pillH - FableClient.MC.font.lineHeight) / 2 + 1, ColorUtil.withAlpha(TEXT_PRIMARY, alpha), false);
		int chevronW = FableClient.MC.font.width(DROPDOWN_CHEVRON);
		ctx.drawString(FableClient.MC.font, DROPDOWN_CHEVRON, pillX + pillW - chevronW - 7, pillY + (pillH - FableClient.MC.font.lineHeight) / 2 + 1, ColorUtil.withAlpha(TEXT_MUTED, alpha), false);
	}

	private static void renderColorSetting(GuiGraphics ctx, ColorSetting co, int x, int rowY, int w, double alpha, int mouseX, int mouseY, SettingHost host) {
		boolean pickerOpen = host.isColorPickerOpenFor(co);
		// Chevron ">" sits at the far right (expandable indicator). To its left:
		// the hex value, then the small color swatch.
		int chevronW = FableClient.MC.font.width(SWATCH_CHEVRON);
		int swatchSize = 10;
		int chevronX = x + w - chevronW;
		int swatchX = chevronX - 4 - swatchSize;
		int swatchY = rowY + (20 - swatchSize) / 2;
		// Rounded swatch (r=2) for a softer, more deliberate look.
		SettingRenderer.fillRoundedRect(ctx, swatchX, swatchY, swatchSize, swatchSize, 2, ColorUtil.withAlpha(co.getColor() | 0xFF000000, alpha));
		SettingRenderer.strokeRoundedRect(ctx, swatchX - 1, swatchY - 1, swatchSize + 2, swatchSize + 2, 2, ColorUtil.withAlpha(BORDER_DIM, alpha));
		String hex = String.format("#%06X", co.getColor() & 0xFFFFFF);
		int hexW = FableClient.MC.font.width(hex);
		ctx.drawString(FableClient.MC.font, hex, swatchX - 6 - hexW, rowY + (ROW_HEIGHT - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(pickerOpen ? ACCENT_SILVER : TEXT_PRIMARY, alpha), false);
		// Chevron glyph — recolor when picker is open so it reads as "expanded".
		int chevronColor = pickerOpen ? ACCENT_SILVER : TEXT_MUTED;
		ctx.drawString(FableClient.MC.font, SWATCH_CHEVRON, chevronX, rowY + (ROW_HEIGHT - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(chevronColor, alpha), false);
	}

	private static int renderColorPicker(GuiGraphics ctx, ColorSetting setting, int x, int y, int w, double alpha, int mouseX, int mouseY, SettingHost host) {
		int rows = (int) Math.ceil((double) COLOR_PRESETS.length / 4.0);
		int pickerH = rows * 14 + 10;
		SettingRenderer.fillRoundedRect(ctx, x - 2, y, w + 4, pickerH, 4, ColorUtil.withAlpha(-266724834, alpha));
		SettingRenderer.strokeRoundedRect(ctx, x - 2, y, w + 4, pickerH, 4, ColorUtil.withAlpha(BORDER_DIM, alpha));
		int gridX = x + 6;
		int gridY = y + 5;
		for (int i = 0; i < COLOR_PRESETS.length; ++i) {
			int col = i % 4;
			int row = i / 4;
			int sx = gridX + col * 14;
			int sy = gridY + row * 14;
			int color = COLOR_PRESETS[i];
			boolean hovered = mouseX >= sx && mouseX <= sx + 12 && mouseY >= sy && mouseY <= sy + 12;
			int outlineColor = hovered ? ACCENT_SILVER : 0x20FFFFFF;
			// Rounded color swatches (r=2 — fits inside 12x12) — consistent
			// with the rest of the rounded GUI. No more flat ctx.fill squares.
			SettingRenderer.fillRoundedRect(ctx, sx - 1, sy - 1, 14, 14, 3, ColorUtil.withAlpha(outlineColor, alpha));
			SettingRenderer.fillRoundedRect(ctx, sx, sy, 12, 12, 2, ColorUtil.withAlpha(color, alpha));
		}
		return pickerH + 4;
	}

	private static void renderKeybind(GuiGraphics ctx, Module module, int x, int rowY, int w, double alpha) {
		int color;
		Object text;
		boolean binding;
		binding = FableClient.CLICK_GUI != null && FableClient.CLICK_GUI.isBinding();
		if (binding) {
			text = "[ ... ]";
			color = ACCENT_SILVER;
		} else if (module.getKeybind() == -1) {
			text = "[ unbound ]";
			color = TEXT_MUTED;
		} else {
			text = "[ " + module.getKeyName() + " ]";
			color = TEXT_PRIMARY;
		}
		int tw = FableClient.MC.font.width((String) text);
		ctx.drawString(FableClient.MC.font, (String) text, x + w - tw, rowY + (ROW_HEIGHT - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(color, alpha), false);
	}

	private static void renderTextPill(GuiGraphics ctx, TextSetting ts, int x, int rowY, int w, double alpha) {
		String value = ts.getValue();
		int maxChars = 18;
		String display;
		if (value.isEmpty()) {
			display = "(empty)";
		} else if (value.length() > maxChars) {
			display = value.substring(0, maxChars - 1) + "\u2026";
		} else {
			display = value;
		}
		int displayW = FableClient.MC.font.width(display);
		int pillW = displayW + 14;
		int pillH = 16;
		int pillX = x + w - pillW;
		int pillY = rowY + (20 - pillH) / 2;
		int bgColor = value.isEmpty() ? -15066598 : -14341072;
		int textColor = value.isEmpty() ? TEXT_MUTED : TEXT_PRIMARY;
		SettingRenderer.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(bgColor, alpha));
		SettingRenderer.strokeRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(BORDER_DIM, alpha));
		ctx.drawString(FableClient.MC.font, display, pillX + 7, pillY + (pillH - FableClient.MC.font.lineHeight) / 2 + 1, ColorUtil.withAlpha(textColor, alpha), false);
	}

	static boolean onMouseClicked(Module module, int x, int bodyStartY, int w, double mouseX, double mouseY, int button, SettingHost host) {
		int rowY = bodyStartY;
		for (Setting s : module.getSettings()) {
			// Skip keybind row entirely when the module is unbound (-1).
			// (Hover/click detection passes through to the row beneath.)
			if (s instanceof KeybindSetting && module.getKeybind() == -1) continue;
			if (mouseX >= (double) (x - 4) && mouseX <= (double) (x + w + 4) && mouseY >= (double) rowY && mouseY < (double) (rowY + 20)) {
				if (s instanceof CheckboxSetting) {
					((CheckboxSetting) s).toggle();
					FableClient.CONFIG.scheduleSave();
					return true;
				}
				if (s instanceof SliderSetting) {
					int trackX1;
					SliderSetting sl = (SliderSetting) s;
					String valText = sl.getDisplayValue();
					int valW = FableClient.MC.font.width(valText);
					int trackX2 = x + w - valW - 6;
					if (trackX2 > (trackX1 = x + 50)) {
						double frac = (mouseX - (double) trackX1) / (double) (trackX2 - trackX1);
						sl.setByFraction(frac);
						draggedSlider = sl;
						sliderTrackX = trackX1;
						sliderTrackWidth = trackX2 - trackX1;
						FableClient.CONFIG.scheduleSave();
					}
					return true;
				}
				if (s instanceof CycleSetting) {
					CycleSetting cy = (CycleSetting) s;
					String val = cy.getSelected();
					String label = val + " " + DROPDOWN_CHEVRON;
					int labelW = FableClient.MC.font.width(label);
					int pillW = labelW + 14;
					int pillX = x + w - pillW;
					int pillH = 16;
					int pillY = rowY + (20 - pillH) / 2;
					if (mouseX >= (double) pillX && mouseX <= (double) (pillX + pillW) && mouseY >= (double) pillY && mouseY <= (double) (pillY + pillH)) {
						// LMB cycles forward, RMB cycles backward.
						if (button == 1) {
							cy.cycleBackward();
						} else {
							cy.cycleForward();
						}
						FableClient.CONFIG.scheduleSave();
						return true;
					}
					// Whole-row click also cycles (legacy behavior).
					cy.cycleForward();
					FableClient.CONFIG.scheduleSave();
					return true;
				}
				if (s instanceof ColorSetting) {
					ColorSetting co = (ColorSetting) s;
					if (host.isColorPickerOpenFor(co)) {
						host.closeColorPicker();
					} else {
						host.openColorPicker(co);
					}
					return true;
				}
				if (s instanceof KeybindSetting) {
					if (FableClient.CLICK_GUI != null) {
						FableClient.CLICK_GUI.beginBinding(module);
					}
					return true;
				}
				return true;
			}
			if (s instanceof ColorSetting && host.isColorPickerOpenFor((ColorSetting) s)) {
				int pickerY = rowY + 20 + 4;
				int pickerRows = (int) Math.ceil((double) COLOR_PRESETS.length / 4.0);
				int pickerH = pickerRows * 14 + 10;
				if (mouseX >= (double) (x - 4) && mouseX <= (double) (x + w + 4) && mouseY >= (double) pickerY && mouseY < (double) (pickerY + pickerH)) {
					int gridX = x + 6;
					int gridY = pickerY + 5;
					for (int i = 0; i < COLOR_PRESETS.length; ++i) {
						int col = i % 4;
						int row = i / 4;
						int sx = gridX + col * 14;
						int sy = gridY + row * 14;
						if (!(mouseX >= (double) sx) || !(mouseX <= (double) (sx + 12)) || !(mouseY >= (double) sy) || !(mouseY <= (double) (sy + 12))) continue;
						((ColorSetting) s).setColor(COLOR_PRESETS[i]);
						FableClient.CONFIG.scheduleSave();
						host.closeColorPicker();
						return true;
					}
					host.closeColorPicker();
					return true;
				}
				rowY += 56;
			}
			rowY += 20;
		}
		return false;
	}

	static boolean onMouseReleased(double mouseX, double mouseY, int button, SettingHost host) {
		if (draggedSlider != null) {
			draggedSlider = null;
			FableClient.CONFIG.scheduleSave();
			return true;
		}
		return false;
	}

	static void onMouseDragged(double mouseX, double mouseY, SettingHost host) {
		if (draggedSlider != null && sliderTrackWidth > 0) {
			double frac = (mouseX - (double) sliderTrackX) / (double) sliderTrackWidth;
			draggedSlider.setByFraction(frac);
		}
	}

	static boolean onMouseScrolled(Module module, int x, int bodyStartY, int w, double mouseX, double mouseY, double amount) {
		int rowY = bodyStartY;
		for (Setting s : module.getSettings()) {
			if (s instanceof KeybindSetting && module.getKeybind() == -1) continue;
			if (mouseX >= x - 4 && mouseX <= x + w + 4 && mouseY >= rowY && mouseY < rowY + 20) {
				if (s instanceof SliderSetting) {
					SliderSetting sl = (SliderSetting) s;
					// Scroll up = increase, scroll down = decrease
					double step = sl.getStep();
					double newVal = sl.getValue() + (amount > 0 ? step : -step);
					sl.setValue(newVal);
					FableClient.CONFIG.scheduleSave();
					return true;
				}
			}
			rowY += 20;
			if (s instanceof ColorSetting) {
				// Skip color picker height if open
				// (not needed for scroll — color picker is handled elsewhere)
			}
		}
		return false;
	}

	private static void fillRoundedRect(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
		for (int row = 0; row < h; ++row) {
			int inset;
			int xStart = x;
			int xEnd = x + w;
			if (row < r) {
				inset = r - row;
				xStart = x + inset;
				xEnd = x + w - inset;
			}
			if (row >= h - r) {
				inset = row - (h - r) + 1;
				xStart = x + inset;
				xEnd = x + w - inset;
			}
			ctx.fill(xStart, y + row, xEnd, y + row + 1, color);
		}
	}

	private static void strokeRoundedRect(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
		ctx.fill(x + r, y, x + w - r, y + 1, color);
		ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
		ctx.fill(x, y + r, x + 1, y + h - r, color);
		ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r; ++i) {
			int inset = r - i;
			ctx.fill(x + inset, y + i, x + inset + 1, y + i + 1, color);
			ctx.fill(x + i, y + inset, x + i + 1, y + inset + 1, color);
			ctx.fill(x + w - inset - 1, y + i, x + w - inset, y + i + 1, color);
			ctx.fill(x + w - i - 1, y + inset, x + w - i, y + inset + 1, color);
			ctx.fill(x + inset, y + h - i - 1, x + inset + 1, y + h - i, color);
			ctx.fill(x + i, y + h - inset - 1, x + i + 1, y + h - inset, color);
			ctx.fill(x + w - inset - 1, y + h - i - 1, x + w - inset, y + h - i, color);
			ctx.fill(x + w - i - 1, y + h - inset - 1, x + w - i, y + h - inset, color);
		}
	}
}
