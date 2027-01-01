package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.ColorSetting;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.KeybindSetting;
import com.bagel.client.module.settings.Setting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.module.settings.TextSetting;
import com.bagel.client.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

final class SettingRenderer {
   static final int ROW_HEIGHT = 20;
   static final int ROW_GAP = 4;
   static final int COLOR_PICKER_HEIGHT = 56;
   private static final int[] COLOR_PRESETS = new int[]{
      -1448488, -924474, -4608620, -4621976, -7381676, -4150880, -9603976, -7300710, -10127494, -8878978, -7891841, -1513502
   };
   private static final int SWATCH_SIZE = 12;
   private static final int SWATCH_GAP = 2;
   private static final int SWATCHES_PER_ROW = 4;
   private static final int TEXT_PRIMARY = ClickGui.TEXT;
   private static final int TEXT_MUTED = ClickGui.MUTED;
   private static final int TEXT_DIM = ClickGui.DIM;
   private static final int ACCENT_BLUE = ClickGui.CREAM_DIM;
   private static final int ACCENT_GOLD = -4021414;
   private static final int ACCENT_SILVER = ClickGui.CREAM;
   private static final int BORDER_DIM = ClickGui.LINE;
   private static final int BORDER_BRIGHT = -11906993;
   private static final int TOGGLE_ON = ClickGui.CREAM_DIM;
   private static final int TOGGLE_OFF = -14341072;
   private static final int TOGGLE_TRACK_ON = -11843265;
   private static final int ROW_HOVER_TINT = 184549375;
   private static final int SLIDER_TRACK = ClickGui.CREAM_DIM;
   private static final int SLIDER_FILL = ClickGui.CREAM;
   private static final int SLIDER_THUMB = ClickGui.TEXT;
   private static final String DROPDOWN_CHEVRON = "▾";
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
         if (!(s instanceof KeybindSetting) || module.getKeybind() != -1) {
            if (settingIdx > 0 && settingIdx % 5 == 0) {
               rowY += 3;
            }

            settingIdx++;
            rowY += 20;
         }
      }

      return rowY > 0 ? rowY - 4 : 0;
   }

   static int render(DrawContext ctx, Module module, int x, int y, int w, double alpha, int mouseX, int mouseY, SettingHost host) {
      int rowY = y;
      int settingIdx = 0;

      for (Setting s : module.getSettings()) {
         if (!(s instanceof KeybindSetting) || module.getKeybind() != -1) {
            if (settingIdx > 0 && settingIdx % 5 == 0) {
               int divY = rowY - 1;
               ctx.method_25294(x - 4, divY, x + w + 4, divY + 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.5));
               rowY += 3;
            }

            settingIdx++;
            boolean hovered = mouseX >= x - 4 && mouseX <= x + w + 4 && mouseY >= rowY && mouseY < rowY + 20;
            if (hovered) {
               fillRoundedRect(ctx, x - 4, rowY, w + 8, 20, 4, ColorUtil.withAlpha(184549375, alpha));
            }

            ctx.method_51433(BagelClient.MC.field_1772, s.getName(), x, rowY + (20 - 9) / 2, ColorUtil.withAlpha(TEXT_PRIMARY, alpha), false);
            if (s instanceof CheckboxSetting) {
               renderToggleSwitch(ctx, (CheckboxSetting)s, x, rowY, w, alpha);
            } else if (s instanceof SliderSetting) {
               renderSlider(ctx, (SliderSetting)s, x, rowY, w, alpha);
            } else if (s instanceof CycleSetting) {
               renderCyclePill(ctx, (CycleSetting)s, x, rowY, w, alpha, mouseX, mouseY);
            } else if (s instanceof ColorSetting) {
               renderColorSetting(ctx, (ColorSetting)s, x, rowY, w, alpha, mouseX, mouseY, host);
            } else if (s instanceof KeybindSetting) {
               renderKeybind(ctx, module, x, rowY, w, alpha);
            } else if (s instanceof TextSetting) {
               renderTextPill(ctx, (TextSetting)s, x, rowY, w, alpha);
            } else {
               String fallback = "...";
               int fw = BagelClient.MC.field_1772.method_1727(fallback);
               ctx.method_51433(BagelClient.MC.field_1772, fallback, x + w - fw, rowY + (20 - 9) / 2, ColorUtil.withAlpha(TEXT_MUTED, alpha), false);
            }

            rowY += 20;
            if (s instanceof ColorSetting && host.isColorPickerOpenFor((ColorSetting)s)) {
               rowY += renderColorPicker(ctx, (ColorSetting)s, x, rowY, w, alpha, mouseX, mouseY, host);
            }
         }
      }

      return rowY - y;
   }

   private static void renderToggleSwitch(DrawContext ctx, CheckboxSetting cb, int x, int rowY, int w, double alpha) {
      boolean on = cb.isChecked();
      int switchW = 28;
      int switchH = 16;
      int sx = x + w - switchW;
      int sy = rowY + (20 - switchH) / 2;
      int trackColor = on ? ColorUtil.withAlpha(TOGGLE_ON, alpha) : ColorUtil.withAlpha(-14341072, alpha);
      fillRoundedRect(ctx, sx, sy, switchW, switchH, 7, trackColor);
      int knobSize = 12;
      int knobX = on ? sx + switchW - knobSize - 2 : sx + 2;
      int knobY = sy + (switchH - knobSize) / 2;
      int knobColor = on ? ClickGui.CREAM : ClickGui.MUTED;
      fillRoundedRect(ctx, knobX, knobY, knobSize, knobSize, knobSize / 2, ColorUtil.withAlpha(knobColor, alpha));
      if (on) {
         fillRoundedRect(ctx, knobX + 3, knobY + 3, knobSize - 6, knobSize - 6, (knobSize - 6) / 2, ColorUtil.withAlpha(ClickGui.TEXT, alpha * 0.4));
      }
   }

   private static void renderSlider(DrawContext ctx, SliderSetting sl, int x, int rowY, int w, double alpha) {
      String valText = sl.getDisplayValue();
      int valW = BagelClient.MC.field_1772.method_1727(valText);
      int valX = x + w - valW;
      ctx.method_51433(BagelClient.MC.field_1772, valText, valX, rowY + (20 - 9) / 2, ColorUtil.withAlpha(TEXT_MUTED, alpha), false);
      int trackX1 = x + 60;
      int trackX2 = valX - 8;
      int trackY = rowY + 20 - 5;
      if (trackX2 > trackX1 + 8) {
         fillRoundedRect(ctx, trackX1, trackY - 1, trackX2 - trackX1, 3, 2, ColorUtil.withAlpha(SLIDER_TRACK, alpha));
         double frac = sl.getFraction();
         int thumbX = trackX1 + (int)(frac * (trackX2 - trackX1));
         fillRoundedRect(ctx, trackX1, trackY - 1, Math.max(2, thumbX - trackX1), 3, 2, ColorUtil.withAlpha(SLIDER_FILL, alpha));
         int thumbSize = 8;
         int thumbY = trackY - thumbSize / 2 + 1;
         fillRoundedRect(ctx, thumbX - thumbSize / 2, thumbY, thumbSize, thumbSize, thumbSize / 2, ColorUtil.withAlpha(SLIDER_THUMB, alpha));
         if (draggedSlider == sl) {
            sliderTrackX = trackX1;
            sliderTrackWidth = trackX2 - trackX1;
         }
      }
   }

   private static void renderCyclePill(DrawContext ctx, CycleSetting cy, int x, int rowY, int w, double alpha, int mouseX, int mouseY) {
      String val = cy.getSelected();
      String label = val + " ▾";
      int labelW = BagelClient.MC.field_1772.method_1727(label);
      int pillW = labelW + 14;
      int pillH = 16;
      int pillX = x + w - pillW;
      int pillY = rowY + (20 - pillH) / 2;
      fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(-14341072, alpha));
      strokeRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(BORDER_DIM, alpha));
      boolean hovered = mouseX >= pillX && mouseX <= pillX + pillW && mouseY >= pillY && mouseY <= pillY + pillH;
      if (hovered) {
         fillRoundedRect(ctx, pillX + 1, pillY + 1, pillW - 2, pillH - 2, 5, ColorUtil.withAlpha(184549375, alpha));
      }

      ctx.method_51433(BagelClient.MC.field_1772, val, pillX + 7, pillY + (pillH - 9) / 2 + 1, ColorUtil.withAlpha(TEXT_PRIMARY, alpha), false);
      int chevronW = BagelClient.MC.field_1772.method_1727("▾");
      ctx.method_51433(BagelClient.MC.field_1772, "▾", pillX + pillW - chevronW - 7, pillY + (pillH - 9) / 2 + 1, ColorUtil.withAlpha(TEXT_MUTED, alpha), false);
   }

   private static void renderColorSetting(DrawContext ctx, ColorSetting co, int x, int rowY, int w, double alpha, int mouseX, int mouseY, SettingHost host) {
      boolean pickerOpen = host.isColorPickerOpenFor(co);
      int chevronW = BagelClient.MC.field_1772.method_1727(">");
      int swatchSize = 10;
      int chevronX = x + w - chevronW;
      int swatchX = chevronX - 4 - swatchSize;
      int swatchY = rowY + (20 - swatchSize) / 2;
      fillRoundedRect(ctx, swatchX, swatchY, swatchSize, swatchSize, 2, ColorUtil.withAlpha(co.getColor() | 0xFF000000, alpha));
      strokeRoundedRect(ctx, swatchX - 1, swatchY - 1, swatchSize + 2, swatchSize + 2, 2, ColorUtil.withAlpha(BORDER_DIM, alpha));
      String hex = String.format("#%06X", co.getColor() & 16777215);
      int hexW = BagelClient.MC.field_1772.method_1727(hex);
      ctx.method_51433(
         BagelClient.MC.field_1772, hex, swatchX - 6 - hexW, rowY + (20 - 9) / 2, ColorUtil.withAlpha(pickerOpen ? ACCENT_SILVER : TEXT_PRIMARY, alpha), false
      );
      int chevronColor = pickerOpen ? ACCENT_SILVER : TEXT_MUTED;
      ctx.method_51433(BagelClient.MC.field_1772, ">", chevronX, rowY + (20 - 9) / 2, ColorUtil.withAlpha(chevronColor, alpha), false);
   }

   private static int renderColorPicker(DrawContext ctx, ColorSetting setting, int x, int y, int w, double alpha, int mouseX, int mouseY, SettingHost host) {
      int rows = (int)Math.ceil(COLOR_PRESETS.length / 4.0);
      int pickerH = rows * 14 + 10;
      fillRoundedRect(ctx, x - 2, y, w + 4, pickerH, 4, ColorUtil.withAlpha(-266724834, alpha));
      strokeRoundedRect(ctx, x - 2, y, w + 4, pickerH, 4, ColorUtil.withAlpha(BORDER_DIM, alpha));
      int gridX = x + 6;
      int gridY = y + 5;

      for (int i = 0; i < COLOR_PRESETS.length; i++) {
         int col = i % 4;
         int row = i / 4;
         int sx = gridX + col * 14;
         int sy = gridY + row * 14;
         int color = COLOR_PRESETS[i];
         boolean hovered = mouseX >= sx && mouseX <= sx + 12 && mouseY >= sy && mouseY <= sy + 12;
         int outlineColor = hovered ? ACCENT_SILVER : 553648127;
         fillRoundedRect(ctx, sx - 1, sy - 1, 14, 14, 3, ColorUtil.withAlpha(outlineColor, alpha));
         fillRoundedRect(ctx, sx, sy, 12, 12, 2, ColorUtil.withAlpha(color, alpha));
      }

      return pickerH + 4;
   }

   private static void renderKeybind(DrawContext ctx, Module module, int x, int rowY, int w, double alpha) {
      boolean binding = BagelClient.CLICK_GUI != null && BagelClient.CLICK_GUI.isBinding();
      int color;
      Object text;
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

      int tw = BagelClient.MC.field_1772.method_1727((String)text);
      ctx.method_51433(BagelClient.MC.field_1772, (String)text, x + w - tw, rowY + (20 - 9) / 2, ColorUtil.withAlpha(color, alpha), false);
   }

   private static void renderTextPill(DrawContext ctx, TextSetting ts, int x, int rowY, int w, double alpha) {
      String value = ts.getValue();
      int maxChars = 18;
      String display;
      if (value.isEmpty()) {
         display = "(empty)";
      } else if (value.length() > maxChars) {
         display = value.substring(0, maxChars - 1) + "…";
      } else {
         display = value;
      }

      int displayW = BagelClient.MC.field_1772.method_1727(display);
      int pillW = displayW + 14;
      int pillH = 16;
      int pillX = x + w - pillW;
      int pillY = rowY + (20 - pillH) / 2;
      int bgColor = value.isEmpty() ? -15066598 : -14341072;
      int textColor = value.isEmpty() ? TEXT_MUTED : TEXT_PRIMARY;
      fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(bgColor, alpha));
      strokeRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, ColorUtil.withAlpha(BORDER_DIM, alpha));
      ctx.method_51433(BagelClient.MC.field_1772, display, pillX + 7, pillY + (pillH - 9) / 2 + 1, ColorUtil.withAlpha(textColor, alpha), false);
   }

   static boolean onMouseClicked(Module module, int x, int bodyStartY, int w, double mouseX, double mouseY, int button, SettingHost host) {
      int rowY = bodyStartY;

      for (Setting s : module.getSettings()) {
         if (!(s instanceof KeybindSetting) || module.getKeybind() != -1) {
            if (mouseX >= x - 4 && mouseX <= x + w + 4 && mouseY >= rowY && mouseY < rowY + 20) {
               if (s instanceof CheckboxSetting) {
                  ((CheckboxSetting)s).toggle();
                  BagelClient.CONFIG.scheduleSave();
                  return true;
               }

               if (s instanceof SliderSetting sl) {
                  String valText = sl.getDisplayValue();
                  int valW = BagelClient.MC.field_1772.method_1727(valText);
                  int trackX2 = x + w - valW - 6;
                  int trackX1;
                  if (trackX2 > (trackX1 = x + 50)) {
                     double frac = (mouseX - trackX1) / (trackX2 - trackX1);
                     sl.setByFraction(frac);
                     draggedSlider = sl;
                     sliderTrackX = trackX1;
                     sliderTrackWidth = trackX2 - trackX1;
                     BagelClient.CONFIG.scheduleSave();
                  }

                  return true;
               }

               if (s instanceof CycleSetting cy) {
                  String val = cy.getSelected();
                  String label = val + " ▾";
                  int labelW = BagelClient.MC.field_1772.method_1727(label);
                  int pillW = labelW + 14;
                  int pillX = x + w - pillW;
                  int pillH = 16;
                  int pillY = rowY + (20 - pillH) / 2;
                  if (mouseX >= pillX && mouseX <= pillX + pillW && mouseY >= pillY && mouseY <= pillY + pillH) {
                     if (button == 1) {
                        cy.cycleBackward();
                     } else {
                        cy.cycleForward();
                     }

                     BagelClient.CONFIG.scheduleSave();
                     return true;
                  }

                  cy.cycleForward();
                  BagelClient.CONFIG.scheduleSave();
                  return true;
               }

               if (s instanceof ColorSetting co) {
                  if (host.isColorPickerOpenFor(co)) {
                     host.closeColorPicker();
                  } else {
                     host.openColorPicker(co);
                  }

                  return true;
               }

               if (s instanceof KeybindSetting) {
                  if (BagelClient.CLICK_GUI != null) {
                     BagelClient.CLICK_GUI.beginBinding(module);
                  }

                  return true;
               }

               return true;
            }

            if (s instanceof ColorSetting && host.isColorPickerOpenFor((ColorSetting)s)) {
               int pickerY = rowY + 20 + 4;
               int pickerRows = (int)Math.ceil(COLOR_PRESETS.length / 4.0);
               int pickerH = pickerRows * 14 + 10;
               if (mouseX >= x - 4 && mouseX <= x + w + 4 && mouseY >= pickerY && mouseY < pickerY + pickerH) {
                  int gridX = x + 6;
                  int gridY = pickerY + 5;

                  for (int i = 0; i < COLOR_PRESETS.length; i++) {
                     int col = i % 4;
                     int row = i / 4;
                     int sx = gridX + col * 14;
                     int sy = gridY + row * 14;
                     if (mouseX >= sx && mouseX <= sx + 12 && mouseY >= sy && mouseY <= sy + 12) {
                        ((ColorSetting)s).setColor(COLOR_PRESETS[i]);
                        BagelClient.CONFIG.scheduleSave();
                        host.closeColorPicker();
                        return true;
                     }
                  }

                  host.closeColorPicker();
                  return true;
               }

               rowY += 56;
            }

            rowY += 20;
         }
      }

      return false;
   }

   static boolean onMouseReleased(double mouseX, double mouseY, int button, SettingHost host) {
      if (draggedSlider != null) {
         draggedSlider = null;
         BagelClient.CONFIG.scheduleSave();
         return true;
      } else {
         return false;
      }
   }

   static void onMouseDragged(double mouseX, double mouseY, SettingHost host) {
      if (draggedSlider != null && sliderTrackWidth > 0) {
         double frac = (mouseX - sliderTrackX) / sliderTrackWidth;
         draggedSlider.setByFraction(frac);
      }
   }

   static boolean onMouseScrolled(Module module, int x, int bodyStartY, int w, double mouseX, double mouseY, double amount) {
      int rowY = bodyStartY;

      for (Setting s : module.getSettings()) {
         if (!(s instanceof KeybindSetting) || module.getKeybind() != -1) {
            if (mouseX >= x - 4 && mouseX <= x + w + 4 && mouseY >= rowY && mouseY < rowY + 20 && s instanceof SliderSetting sl) {
               double step = sl.getStep();
               double newVal = sl.getValue() + (amount > 0.0 ? step : -step);
               sl.setValue(newVal);
               BagelClient.CONFIG.scheduleSave();
               return true;
            }

            rowY += 20;
            if (s instanceof ColorSetting) {
            }
         }
      }

      return false;
   }

   private static void fillRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      for (int row = 0; row < h; row++) {
         int xStart = x;
         int xEnd = x + w;
         if (row < r) {
            int inset = r - row;
            xStart = x + inset;
            xEnd = x + w - inset;
         }

         if (row >= h - r) {
            int inset = row - (h - r) + 1;
            xStart = x + inset;
            xEnd = x + w - inset;
         }

         ctx.method_25294(xStart, y + row, xEnd, y + row + 1, color);
      }
   }

   private static void strokeRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      ctx.method_25294(x + r, y, x + w - r, y + 1, color);
      ctx.method_25294(x + r, y + h - 1, x + w - r, y + h, color);
      ctx.method_25294(x, y + r, x + 1, y + h - r, color);
      ctx.method_25294(x + w - 1, y + r, x + w, y + h - r, color);

      for (int i = 0; i < r; i++) {
         int inset = r - i;
         ctx.method_25294(x + inset, y + i, x + inset + 1, y + i + 1, color);
         ctx.method_25294(x + i, y + inset, x + i + 1, y + inset + 1, color);
         ctx.method_25294(x + w - inset - 1, y + i, x + w - inset, y + i + 1, color);
         ctx.method_25294(x + w - i - 1, y + inset, x + w - i, y + inset + 1, color);
         ctx.method_25294(x + inset, y + h - i - 1, x + inset + 1, y + h - i, color);
         ctx.method_25294(x + i, y + h - inset - 1, x + i + 1, y + h - inset, color);
         ctx.method_25294(x + w - inset - 1, y + h - i - 1, x + w - inset, y + h - i, color);
         ctx.method_25294(x + w - i - 1, y + h - inset - 1, x + w - i, y + h - inset, color);
      }
   }
}
