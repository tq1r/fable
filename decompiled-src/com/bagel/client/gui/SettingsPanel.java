package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.ColorSetting;
import com.bagel.client.util.Animation;
import com.bagel.client.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

public final class SettingsPanel implements SettingHost {
   public static final int WIDTH = 220;
   public static final int HEADER_H = 28;
   public static final int SUB_HEADER_H = 30;
   public static final int MAX_BODY_H = 260;
   public static final int PADDING_X = 8;
   public static final int SCROLLBAR_W = 3;
   public static final int SETTINGS_W = 204;
   public static final int CLOSE_SIZE = 16;
   public static final int CLOSE_MARGIN = 6;
   private static final String GEAR_GLYPH = "⚙";
   private static final int PILL_W = 30;
   private static final int PILL_H = 16;
   private static final int PILL_KNOB = 10;
   private static final int PILL_KNOB_INSET = 3;
   private static final int PILL_TRACK_OFF = -12827319;
   private static final int PILL_MARGIN = 8;
   private Module module;
   private double x;
   private double y;
   private ColorSetting colorPickerOpenFor = null;
   private boolean dragging = false;
   private double dragOffsetX;
   private double dragOffsetY;
   private boolean movedDuringDrag = false;
   private double pressMouseX;
   private double pressMouseY;
   private double scrollOffset = 0.0;
   private double scrollTargetOffset = 0.0;
   private int maxScroll = 0;
   private long lastFrameNanos = 0L;
   private final Animation masterToggleAnim = new Animation(14.0);

   public SettingsPanel(Module module, double x, double y) {
      this.module = module;
      this.x = x;
      this.y = y;
      this.masterToggleAnim.jump(module != null && module.isEnabled() ? 1.0 : 0.0);
   }

   public Module getModule() {
      return this.module;
   }

   public double getX() {
      return this.x;
   }

   public double getY() {
      return this.y;
   }

   public void setPosition(double x, double y) {
      this.x = x;
      this.y = y;
   }

   public boolean isDragging() {
      return this.dragging;
   }

   @Override
   public boolean isColorPickerOpenFor(ColorSetting setting) {
      return this.colorPickerOpenFor == setting;
   }

   @Override
   public void openColorPicker(ColorSetting setting) {
      this.colorPickerOpenFor = setting;
   }

   @Override
   public void closeColorPicker() {
      this.colorPickerOpenFor = null;
   }

   private int computeContentHeight() {
      return SettingRenderer.measureSettingsHeight(this.module, 204) + 8;
   }

   public int getHeight() {
      return 58 + Math.min(260, this.computeContentHeight());
   }

   public boolean contains(double mouseX, double mouseY) {
      return mouseX >= this.x && mouseX <= this.x + 220.0 && mouseY >= this.y && mouseY <= this.y + this.getHeight();
   }

   private int closeX() {
      return (int)this.x + 220 - 16 - 6;
   }

   private int closeY() {
      return (int)this.y + 6;
   }

   private int pillX() {
      return (int)this.x + 220 - 30 - 8;
   }

   private int pillY() {
      return (int)this.y + 28 + 7;
   }

   private double frameDt() {
      long now = System.nanoTime();
      double dt = this.lastFrameNanos == 0L ? 0.016 : (now - this.lastFrameNanos) / 1.0E9;
      this.lastFrameNanos = now;
      if (dt < 0.0) {
         dt = 0.0;
      }

      if (dt > 0.1) {
         dt = 0.1;
      }

      return dt;
   }

   public void render(DrawContext ctx, double alpha, int mouseX, int mouseY) {
      if (this.module != null) {
         double dt = this.frameDt();
         double scrollFactor = 1.0 - Math.exp(-15.0 * dt);
         this.scrollOffset = this.scrollOffset + (this.scrollTargetOffset - this.scrollOffset) * scrollFactor;
         if (Math.abs(this.scrollTargetOffset - this.scrollOffset) < 0.5) {
            this.scrollOffset = this.scrollTargetOffset;
         }

         this.masterToggleAnim.setTarget(this.module.isEnabled() ? 1.0 : 0.0);
         this.masterToggleAnim.update(dt);
         int ix = (int)this.x;
         int iy = (int)this.y;
         int panelH = this.getHeight();
         int subY = iy + 28;
         int bodyY = iy + 28 + 30;
         int bodyH = panelH - 28 - 30;
         ClickGui.fillRoundedRect(ctx, ix, iy, 220, panelH, 8, ColorUtil.withAlpha(ClickGui.PANEL, alpha));
         ctx.method_25294(ix + 1, subY, ix + 220 - 1, subY + 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.5));
         ctx.method_25294(ix + 1, bodyY, ix + 220 - 1, bodyY + 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.5));
         ClickGui.strokeRoundedRect(ctx, ix, iy, 220, panelH, 8, ColorUtil.withAlpha(ClickGui.LINE, alpha));
         this.renderHeader(ctx, ix, iy, alpha, mouseX, mouseY);
         this.renderSubHeader(ctx, ix, iy, alpha, mouseX, mouseY);
         int contentH = this.computeContentHeight();
         this.maxScroll = Math.max(0, contentH - bodyH);
         if (this.scrollOffset > this.maxScroll) {
            this.scrollOffset = this.maxScroll;
            this.scrollTargetOffset = this.maxScroll;
         }

         if (this.scrollOffset < 0.0) {
            this.scrollOffset = 0.0;
            this.scrollTargetOffset = 0.0;
         }

         ctx.method_44379(ix, bodyY, ix + 220, bodyY + bodyH);

         try {
            int rowY = bodyY + 4 - (int)Math.round(this.scrollOffset);
            SettingRenderer.render(ctx, this.module, ix + 8, rowY, 204, alpha, mouseX, mouseY, this);
            if (this.maxScroll > 0) {
               int trackX = ix + 220 - 3 - 2;
               int trackY = bodyY + 2;
               int trackH = bodyH - 4;
               ClickGui.fillRoundedRect(ctx, trackX, trackY, 3, trackH, 2, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.4));
               double thumbFrac = this.scrollOffset / this.maxScroll;
               int thumbH = Math.max(20, (int)((double)trackH * bodyH / (bodyH + this.maxScroll)));
               int thumbY = trackY + (int)((trackH - thumbH) * thumbFrac);
               ClickGui.fillRoundedRect(ctx, trackX, thumbY, 3, thumbH, 2, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
            }
         } finally {
            ctx.method_44380();
         }
      }
   }

   private void renderHeader(DrawContext ctx, int ix, int iy, double alpha, int mouseX, int mouseY) {
      int glyphY = iy + (28 - 9) / 2 + 1;
      ctx.method_51433(BagelClient.MC.field_1772, "⚙", ix + 12, glyphY, ColorUtil.withAlpha(ClickGui.CREAM, alpha), false);
      int gearW = BagelClient.MC.field_1772.method_1727("⚙");
      String title = "Settings";
      ctx.method_51433(BagelClient.MC.field_1772, title, ix + 12 + gearW + 6, glyphY, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
      int cx = this.closeX();
      int cy = this.closeY();
      boolean closeHover = mouseX >= cx && mouseX <= cx + 16 && mouseY >= cy && mouseY <= cy + 16;
      if (closeHover) {
         ClickGui.fillRoundedRect(ctx, cx, cy, 16, 16, 4, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.18));
      }

      int glyphW = BagelClient.MC.field_1772.method_1727("×");
      int glyphX = cx + (16 - glyphW) / 2;
      int glyphY2 = cy + (16 - 9) / 2 + 1;
      ctx.method_51433(BagelClient.MC.field_1772, "×", glyphX, glyphY2, ColorUtil.withAlpha(closeHover ? ClickGui.CREAM : ClickGui.MUTED, alpha), false);
   }

   private void renderSubHeader(DrawContext ctx, int ix, int iy, double alpha, int mouseX, int mouseY) {
      int subY = iy + 28;
      int pillX = this.pillX();
      int pillY = this.pillY();
      boolean pillHover = mouseX >= pillX && mouseX <= pillX + 30 && mouseY >= pillY && mouseY <= pillY + 16;
      if (pillHover) {
         ClickGui.fillRoundedRect(ctx, pillX - 3, pillY - 3, 36, 22, 6, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.1));
      }

      String name = this.module.getName();
      int nameY = subY + (30 - 9) / 2 + 1;
      ctx.method_51433(BagelClient.MC.field_1772, name, ix + 12, nameY, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
      ctx.method_51433(BagelClient.MC.field_1772, name, ix + 13, nameY, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
      double toggleT = this.masterToggleAnim.getValue();
      int offR = 60;
      int offG = 69;
      int offB = 73;
      int onR = ClickGui.CREAM >> 16 & 0xFF;
      int onG = ClickGui.CREAM >> 8 & 0xFF;
      int onB = ClickGui.CREAM & 0xFF;
      int pillR = (int)Math.round(offR + (onR - offR) * toggleT);
      int pillG = (int)Math.round(offG + (onG - offG) * toggleT);
      int pillB = (int)Math.round(offB + (onB - offB) * toggleT);
      int pillColor = pillR << 16 | pillG << 8 | pillB;
      ClickGui.fillRoundedRect(ctx, pillX, pillY, 30, 16, 8, ColorUtil.withAlpha(pillColor, alpha));
      int knobRange = 14;
      int knobX = pillX + 3 + (int)Math.round(knobRange * toggleT);
      int knobY = pillY + 3;
      ClickGui.fillRoundedRect(ctx, knobX, knobY, 10, 10, 5, ColorUtil.withAlpha(ClickGui.TEXT, alpha));
   }

   public boolean onMouseClicked(double mouseX, double mouseY, int button) {
      if (!this.contains(mouseX, mouseY)) {
         return false;
      }

      int cx = this.closeX();
      int cy = this.closeY();
      if (mouseX >= cx && mouseX <= cx + 16 && mouseY >= cy && mouseY <= cy + 16) {
         return true;
      }

      int pillX = this.pillX();
      int pillY = this.pillY();
      if (mouseX >= pillX && mouseX <= pillX + 30 && mouseY >= pillY && mouseY <= pillY + 16) {
         if (button == 0) {
            this.module.toggle();
            BagelClient.CONFIG.scheduleSave();
         }

         return true;
      } else if (mouseX >= this.x && mouseX <= this.x + 220.0 && mouseY >= this.y && mouseY <= this.y + 58.0) {
         if (button == 0) {
            this.dragging = true;
            this.movedDuringDrag = false;
            this.pressMouseX = mouseX;
            this.pressMouseY = mouseY;
            this.dragOffsetX = mouseX - this.x;
            this.dragOffsetY = mouseY - this.y;
         }

         return true;
      } else {
         int bodyY = (int)this.y + 28 + 30;
         int rowX = (int)this.x + 8;
         int entryY = bodyY + 4 - (int)Math.round(this.scrollOffset);
         return SettingRenderer.onMouseClicked(this.module, rowX, entryY, 204, mouseX, mouseY, button, this);
      }
   }

   public void onMouseDragged(double mouseX, double mouseY, int button) {
      if (this.dragging) {
         double dx = mouseX - this.pressMouseX;
         double dy = mouseY - this.pressMouseY;
         if (Math.abs(dx) > 3.0 || Math.abs(dy) > 3.0) {
            this.movedDuringDrag = true;
         }

         if (this.movedDuringDrag) {
            this.x = mouseX - this.dragOffsetX;
            this.y = mouseY - this.dragOffsetY;
            int sw = BagelClient.MC.method_22683().method_4486();
            int sh = BagelClient.MC.method_22683().method_4502();
            if (this.x < 0.0) {
               this.x = 0.0;
            }

            if (this.y < 0.0) {
               this.y = 0.0;
            }

            if (this.x + 220.0 > sw) {
               this.x = sw - 220;
            }

            if (this.y + 28.0 > sh) {
               this.y = sh - 28;
            }
         }
      }
   }

   public void onMouseDraggedSettings(double mouseX, double mouseY) {
      SettingRenderer.onMouseDragged(mouseX, mouseY, this);
   }

   public boolean onMouseReleased(double mouseX, double mouseY, int button) {
      if (this.dragging) {
         this.dragging = false;
         this.movedDuringDrag = false;
         return true;
      } else {
         SettingRenderer.onMouseReleased(mouseX, mouseY, button, this);
         return false;
      }
   }

   public boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
      if (!this.contains(mouseX, mouseY)) {
         return false;
      }

      if (this.maxScroll <= 0) {
         return false;
      }

      this.scrollTargetOffset -= amount * 24.0;
      this.scrollTargetOffset = Math.max(0.0, Math.min(this.maxScroll, this.scrollTargetOffset));
      return true;
   }
}
