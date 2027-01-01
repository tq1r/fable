package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.Setting;
import dev.fable.client.modules.client.ThemePresetModule;
import dev.fable.client.theme.Theme;
import dev.fable.client.theme.ThemeManager;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.SoundManager;
import net.minecraft.text.Text;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;

public final class SettingsOverlay extends Screen {
   private static final int PANEL_W = 320;
   private static final int PANEL_H = 280;
   private static final int HEADER_H = 36;
   private static final int SIDEBAR_W = 80;
   private static final int CLOSE_SIZE = 18;
   private static final int TAB_H = 28;
   private static final int CONTENT_PAD = 12;
   private final ClickGui gui;
   private int panelX;
   private int panelY;
   private int activeTab = 0;
   private int selectedThemeIdx = 0;
   private double scrollOffset = 0.0;
   private double scrollTarget = 0.0;
   private int contentHeight = 0;
   private static final String[] TAB_NAMES = new String[]{"Themes", "Font", "Sounds", "HUD"};

   public SettingsOverlay(ClickGui gui) {
      super(Text.literal("Fable Settings"));
      this.gui = gui;
      Theme current = ThemeManager.getActiveTheme();
      Theme[] presets = Theme.presets();

      for (int i = 0; i < presets.length; i++) {
         if (presets[i].id.equals(current.id)) {
            this.selectedThemeIdx = i;
            break;
         }
      }
   }

   public boolean shouldPause() {
      return false;
   }

   protected void init() {
      this.panelX = (this.width - 320) / 2;
      this.panelY = (this.height - 280) / 2;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      ctx.fill(0, 0, this.width, this.height, Integer.MIN_VALUE);
      fillRounded(ctx, this.panelX, this.panelY, 320, 280, 10, ColorUtil.withAlpha(ClickGui.PANEL, 0.96));
      strokeRounded(ctx, this.panelX, this.panelY, 320, 280, 10, ColorUtil.withAlpha(ClickGui.CREAM, 0.3));
      fillRounded(ctx, this.panelX, this.panelY, 320, 36, 10, ColorUtil.withAlpha(ClickGui.CREAM, 0.06));
      ctx.drawText(FableClient.MC.textRenderer, "Settings", this.panelX + 14, this.panelY + 14 + 1, ColorUtil.withAlpha(ClickGui.TEXT, 0.95), false);
      int cx = this.panelX + 320 - 24;
      int cy = this.panelY + 9;
      boolean cHover = mouseX >= cx && mouseX <= cx + 18 && mouseY >= cy && mouseY <= cy + 18;
      fillCircle(ctx, cx + 9, cy + 9, 9, cHover ? 1086679902 : 553648127);
      ctx.drawText(FableClient.MC.textRenderer, "✕", cx + 6, cy + 5 + 1, -855638017, false);
      int sbX = this.panelX + 1;
      int sbY = this.panelY + 36 + 1;
      int sbH = 242;
      fillRounded(ctx, sbX, sbY, 80, sbH, 8, ColorUtil.withAlpha(0, 0.15));

      for (int i = 0; i < TAB_NAMES.length; i++) {
         int tabY = sbY + 8 + i * 32;
         boolean tabActive = i == this.activeTab;
         boolean tabHover = mouseX >= sbX + 4 && mouseX <= sbX + 80 - 4 && mouseY >= tabY && mouseY <= tabY + 28;
         if (tabActive) {
            fillRounded(ctx, sbX + 4, tabY, 72, 28, 6, ColorUtil.withAlpha(ClickGui.CREAM, 0.15));
         } else if (tabHover) {
            fillRounded(ctx, sbX + 4, tabY, 72, 28, 6, ColorUtil.withAlpha(16777215, 0.05));
         }

         int textColor = tabActive ? ClickGui.CREAM : ClickGui.TEXT;
         int tw = FableClient.MC.textRenderer.getWidth(TAB_NAMES[i]);
         ctx.drawText(FableClient.MC.textRenderer, TAB_NAMES[i], sbX + (80 - tw) / 2, tabY + 10 + 1, ColorUtil.withAlpha(textColor, 0.9), false);
      }

      int contentX = this.panelX + 80 + 12;
      int contentW = 216;
      int contentY = this.panelY + 36 + 12;
      int contentH = 220;
      ctx.enableScissor(contentX - 4, contentY - 4, contentX + contentW + 4, contentY + contentH + 4);

      try {
         this.contentHeight = this.renderTab(ctx, mouseX, mouseY, contentX, contentY, contentW);
      } finally {
         ctx.disableScissor();
      }

      int maxScroll = Math.max(0, this.contentHeight - contentH);
      if (maxScroll > 0) {
         this.scrollOffset = this.scrollOffset + (this.scrollTarget - this.scrollOffset) * 0.3;
         if (Math.abs(this.scrollTarget - this.scrollOffset) < 0.5) {
            this.scrollOffset = this.scrollTarget;
         }

         int sb2X = this.panelX + 320 - 6;
         int sb2Y = contentY;
         int sb2H = contentH;
         int thumbH = Math.max(20, sb2H * contentH / this.contentHeight);
         int thumbY = sb2Y + (int)((sb2H - thumbH) * (this.scrollOffset / maxScroll));
         fillRounded(ctx, sb2X, sb2Y, 3, sb2H, 1, ColorUtil.withAlpha(ClickGui.LINE, 0.2));
         fillRounded(ctx, sb2X, thumbY, 3, thumbH, 1, ColorUtil.withAlpha(ClickGui.CREAM, 0.5));
      }
   }

   private int renderTab(DrawContext ctx, int mx, int my, int x, int y, int w) {
      int startY = y - (int)this.scrollOffset;
      int rowY = startY;
      Theme[] presets = Theme.presets();
      if (this.activeTab == 0) {
         int btnW = (w - 8) / 2;
         int btnH = 26;

         for (int i = 0; i < presets.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int bx = x + col * (btnW + 8);
            int by = rowY + row * (btnH + 4);
            boolean active = i == this.selectedThemeIdx;
            boolean hover = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
            fillRounded(ctx, bx, by, btnW, btnH, 5, ColorUtil.withAlpha(active ? ClickGui.CREAM : 0, active ? 0.2 : (hover ? 285212671 : 150994943)));
            if (active) {
               strokeRounded(ctx, bx, by, btnW, btnH, 5, ColorUtil.withAlpha(ClickGui.CREAM, 0.5));
            }

            ctx.drawText(
               FableClient.MC.textRenderer,
               presets[i].displayName,
               bx + 8,
               by + (btnH - 8) / 2 + 1,
               ColorUtil.withAlpha(active ? ClickGui.CREAM : ClickGui.TEXT, 0.9),
               false
            );
            fillCircle(ctx, bx + btnW - 14, by + btnH / 2, 4, presets[i].accent | 0xFF000000);
         }

         rowY += (presets.length + 1) / 2 * (btnH + 4);
      } else if (this.activeTab == 1) {
         String[] fonts = new String[]{"Minecraft", "Monocraft"};
         Module fontMod = FableClient.MODULES.getByName("Font");
         String current = "Minecraft";
         if (fontMod != null) {
            for (Setting s : fontMod.getSettings()) {
               if (s instanceof CycleSetting) {
                  current = ((CycleSetting)s).getSelected();
                  break;
               }
            }
         }

         for (String f : fonts) {
            boolean active = current.equals(f);
            boolean hover = mx >= x && mx <= x + w && my >= rowY && my < rowY + 26;
            fillRounded(ctx, x, rowY, w, 24, 5, ColorUtil.withAlpha(active ? ClickGui.CREAM : 0, active ? 0.2 : (hover ? 285212671 : 0)));
            ctx.drawText(FableClient.MC.textRenderer, f, x + 10, rowY + 8 + 1, ColorUtil.withAlpha(active ? ClickGui.CREAM : ClickGui.TEXT, 0.9), false);
            rowY += 28;
         }
      } else if (this.activeTab == 2) {
         Module soundMod = FableClient.MODULES.getByName("Sounds");
         if (soundMod != null) {
            for (Setting s : soundMod.getSettings()) {
               if (s instanceof CheckboxSetting cb) {
                  boolean hover = mx >= x && mx <= x + w && my >= rowY && my < rowY + 26;
                  fillRounded(ctx, x, rowY, w, 24, 5, ColorUtil.withAlpha(16777215, hover ? 8 : 0));
                  int tx = x + w - 32;
                  int ty = rowY + 5;
                  fillRounded(ctx, tx, ty, 28, 14, 7, ColorUtil.withAlpha(cb.isChecked() ? ClickGui.CREAM : ClickGui.LINE, 0.5));
                  fillCircle(ctx, cb.isChecked() ? tx + 21 : tx + 7, ty + 7, 5, -1);
                  ctx.drawText(FableClient.MC.textRenderer, s.getName(), x + 10, rowY + 8 + 1, ColorUtil.withAlpha(ClickGui.TEXT, 0.9), false);
                  rowY += 28;
               }
            }
         }
      } else if (this.activeTab == 3) {
         boolean editHover = mx >= x && mx <= x + w && my >= rowY && my < rowY + 32;
         fillRounded(ctx, x, rowY, w, 30, 6, ColorUtil.withAlpha(editHover ? ClickGui.CREAM : ClickGui.LINE, editHover ? 0.2 : 0.12));
         String label = HudEditor.isEditMode() ? "Stop Editing" : "Edit HUD Layout";
         ctx.drawText(
            FableClient.MC.textRenderer,
            label,
            x + (w - FableClient.MC.textRenderer.getWidth(label)) / 2,
            rowY + 11 + 1,
            ColorUtil.withAlpha(ClickGui.TEXT, 0.95),
            false
         );
         rowY += 36;
         ctx.drawText(FableClient.MC.textRenderer, "Press F8 to toggle edit mode", x + 4, rowY, ColorUtil.withAlpha(ClickGui.MUTED, 0.7), false);
         rowY += 20;
         ctx.drawText(FableClient.MC.textRenderer, "Drag HUD elements while in edit mode", x + 4, rowY, ColorUtil.withAlpha(ClickGui.MUTED, 0.7), false);
         rowY += 20;
      }

      return rowY - startY + 20;
   }

   public boolean mouseClicked(Click click, boolean doubled) {
      double mouseX = click.x();
      double mouseY = click.y();
      int button = click.button();
      if (button != 0) {
         return true;
      }

      int cx = this.panelX + 320 - 24;
      int cy = this.panelY + 9;
      if (mouseX >= cx && mouseX <= cx + 18 && mouseY >= cy && mouseY <= cy + 18) {
         SoundManager.get().click();
         this.client.setScreen(null);
         return true;
      }

      int sbX = this.panelX + 1;
      int sbY = this.panelY + 36 + 1;

      for (int i = 0; i < TAB_NAMES.length; i++) {
         int tabY = sbY + 8 + i * 32;
         if (mouseX >= sbX + 4 && mouseX <= sbX + 80 - 4 && mouseY >= tabY && mouseY <= tabY + 28) {
            this.activeTab = i;
            this.scrollOffset = 0.0;
            this.scrollTarget = 0.0;
            SoundManager.get().click();
            return true;
         }
      }

      int contentX = this.panelX + 80 + 12;
      int contentW = 216;
      int contentY = this.panelY + 36 + 12;
      int adjY = (int)mouseY + (int)this.scrollOffset - contentY;
      if (this.activeTab == 0) {
         Theme[] presets = Theme.presets();
         int btnW = (contentW - 8) / 2;
         int btnH = 26;

         for (int i = 0; i < presets.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int bx = contentX + col * (btnW + 8);
            int by = contentY + row * (btnH + 4) - (int)this.scrollOffset;
            if (mouseX >= bx && mouseX <= bx + btnW && mouseY >= by && mouseY <= by + btnH) {
               this.selectedThemeIdx = i;
               ThemePresetModule.activatePresetById(presets[i].id);
               ClickGui.reloadTheme();
               SoundManager.get().click();
               FableClient.CONFIG.scheduleSave();
               return true;
            }
         }
      } else if (this.activeTab == 1) {
         String[] fonts = new String[]{"Minecraft", "Monocraft"};
         Module fontMod = FableClient.MODULES.getByName("Font");

         for (int i = 0; i < fonts.length; i++) {
            int by = contentY + i * 28 - (int)this.scrollOffset;
            if (mouseX >= contentX && mouseX <= contentX + contentW && mouseY >= by && mouseY < by + 26) {
               if (fontMod != null) {
                  for (Setting s : fontMod.getSettings()) {
                     if (s instanceof CycleSetting cs) {
                        while (!cs.getSelected().equals(fonts[i])) {
                           cs.cycleForward();
                        }

                        SoundManager.get().click();
                        FableClient.CONFIG.scheduleSave();
                        break;
                     }
                  }
               }

               return true;
            }
         }
      } else if (this.activeTab == 2) {
         Module soundMod = FableClient.MODULES.getByName("Sounds");
         if (soundMod != null) {
            int idx = 0;

            for (Setting s : soundMod.getSettings()) {
               if (s instanceof CheckboxSetting) {
                  int by = contentY + idx * 28 - (int)this.scrollOffset;
                  if (mouseX >= contentX && mouseX <= contentX + contentW && mouseY >= by && mouseY < by + 26) {
                     ((CheckboxSetting)s).toggle();
                     SoundManager.get().click();
                     FableClient.CONFIG.scheduleSave();
                     return true;
                  }

                  idx++;
               }
            }
         }
      } else if (this.activeTab == 3) {
         int by = contentY - (int)this.scrollOffset;
         if (mouseX >= contentX && mouseX <= contentX + contentW && mouseY >= by && mouseY < by + 32) {
            HudEditor.toggleEditMode();
            SoundManager.get().click();
            this.client.setScreen(null);
            return true;
         }
      }

      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
      int contentH = 220;
      if (this.contentHeight > contentH) {
         this.scrollTarget -= vAmount * 25.0;
         this.scrollTarget = Math.max(0.0, Math.min(this.contentHeight - contentH, this.scrollTarget));
      }

      return true;
   }

   public boolean keyPressed(KeyInput input) {
      if (input.key() == 256) {
         this.client.setScreen(null);
         return true;
      } else {
         return super.keyPressed(input);
      }
   }

   private static void fillRounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      if (r <= 0) {
         ctx.fill(x, y, x + w, y + h, color);
      } else {
         for (int row = 0; row < h; row++) {
            int xS = x;
            int xE = x + w;
            if (row < r) {
               int i = r - row;
               xS = x + i;
               xE = x + w - i;
            }

            if (row >= h - r) {
               int i = row - (h - r) + 1;
               xS = x + i;
               xE = x + w - i;
            }

            if (xS < xE) {
               ctx.fill(xS, y + row, xE, y + row + 1, color);
            }
         }
      }
   }

   private static void strokeRounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      ctx.fill(x + r, y, x + w - r, y + 1, color);
      ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
      ctx.fill(x, y + r, x + 1, y + h - r, color);
      ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);

      for (int i = 0; i < r; i++) {
         int in = r - i;
         ctx.fill(x + in, y + i, x + in + 1, y + i + 1, color);
         ctx.fill(x + w - in - 1, y + i, x + w - in, y + i + 1, color);
         ctx.fill(x + in, y + h - i - 1, x + in + 1, y + h - i, color);
         ctx.fill(x + w - in - 1, y + h - i - 1, x + w - in, y + h - i, color);
      }
   }

   private static void fillCircle(DrawContext ctx, int cx, int cy, int r, int color) {
      for (int dy = -r; dy <= r; dy++) {
         for (int dx = -r; dx <= r; dx++) {
            if (dx * dx + dy * dy <= r * r) {
               ctx.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
            }
         }
      }
   }
}
