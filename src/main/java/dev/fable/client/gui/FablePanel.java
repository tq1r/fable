package dev.fable.client.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.modules.client.ThemePresetModule;
import dev.fable.client.render.nanovg.NVGRenderer;
import dev.fable.client.theme.Theme;
import dev.fable.client.util.Animation;
import dev.fable.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;

public final class FablePanel {
   public static final int WIDTH = 140;
   public static final int HEADER_H = 28;
   public static final int MAX_BODY_H = 300;
   public static final int ENTRY_H = 22;
   public static final int PADDING_X = 6;
   public static final int SCROLLBAR_W = 3;
   public static final int RADIUS_TOP = 12;
   public static final int RADIUS_BOTTOM = 12;
   public static final int SETTINGS_W = 128;
   public static final int ROW_W = 125;
   private static final int PILL_W = 28;
   private static final int PILL_H = 14;
   private static final int PILL_KNOB = 8;
   private static final int PILL_KNOB_INSET = 3;
   private static final int PILL_TRACK_OFF = -12827319;
   private final FablePanel.Kind kind;
   private final Category category;
   private final String title;
   private double x;
   private double y;
   private boolean collapsed = false;
   private double scrollOffset = 0.0;
   private double scrollTargetOffset = 0.0;
   private int maxScroll = 0;
   private boolean dragging = false;
   private double dragOffsetX;
   private double dragOffsetY;
   private boolean movedDuringDrag = false;
   private double pressMouseX;
   private double pressMouseY;
   private final Map<String, Animation> moduleToggleAnims = new HashMap<>();
   private final Map<String, Animation> moduleHoverAnims = new HashMap<>();
   private final Animation headerHoverAnim = new Animation(10.0);
   private long lastFrameNanos = 0L;

   public FablePanel(FablePanel.Kind kind, Category category, String title, double x, double y) {
      this.kind = kind;
      this.category = category;
      this.title = title;
      this.x = x;
      this.y = y;
   }

   public FablePanel.Kind getKind() {
      return this.kind;
   }

   public Category getCategory() {
      return this.category;
   }

   public String getTitle() {
      return this.title;
   }

   public double getX() {
      return this.x;
   }

   public double getY() {
      return this.y;
   }

   public boolean isCollapsed() {
      return this.collapsed;
   }

   public boolean isDragging() {
      return this.dragging;
   }

   public void setPosition(double x, double y) {
      this.x = x;
      this.y = y;
   }

   public void setCollapsed(boolean collapsed) {
      this.collapsed = collapsed;
   }

   public int getHeight() {
      return this.collapsed ? 28 : 28 + Math.min(300, this.computeContentHeight());
   }

   private int computeContentHeight() {
      if (this.kind == FablePanel.Kind.CREDITS) {
         return 200;
      }

      List<Module> modules = this.visibleModules(ClickGui.searchQuery);
      return 4 + modules.size() * 22 + 4;
   }

   private List<Module> visibleModules(String searchQuery) {
      ArrayList<Module> all = new ArrayList<>();
      if (this.kind == FablePanel.Kind.CREDITS) {
         return all;
      }

      if (this.kind == FablePanel.Kind.THEME) {
         for (Module m : FableClient.MODULES.getModulesByCategory(Category.THEME)) {
            if (searchQuery == null || searchQuery.isEmpty() || m.getName().toLowerCase().contains(searchQuery.toLowerCase())) {
               all.add(m);
            }
         }

         return all;
      } else {
         if (this.category == null) {
            return all;
         }

         for (Module m : FableClient.MODULES.getModulesByCategory(this.category)) {
            if (searchQuery == null || searchQuery.isEmpty() || m.getName().toLowerCase().contains(searchQuery.toLowerCase())) {
               all.add(m);
            }
         }

         return all;
      }
   }

   private Animation toggleAnimFor(Module m) {
      Animation a = this.moduleToggleAnims.get(m.getName());
      if (a == null) {
         a = new Animation(14.0);
         a.jump(m.isEnabled() ? 1.0 : 0.0);
         this.moduleToggleAnims.put(m.getName(), a);
      }

      return a;
   }

   private Animation hoverAnimFor(Module m) {
      Animation a = this.moduleHoverAnims.get(m.getName());
      if (a == null) {
         a = new Animation(12.0);
         a.jump(0.0);
         this.moduleHoverAnims.put(m.getName(), a);
      }

      return a;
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

   private void tickAnimations(double dt, int mouseX, int mouseY, String searchQuery) {
      double scrollFactor = 1.0 - Math.exp(-15.0 * dt);
      this.scrollOffset = this.scrollOffset + (this.scrollTargetOffset - this.scrollOffset) * scrollFactor;
      if (Math.abs(this.scrollTargetOffset - this.scrollOffset) < 0.5) {
         this.scrollOffset = this.scrollTargetOffset;
      }

      boolean headerHovered = mouseX >= (int)this.x && mouseX <= (int)this.x + 140 && mouseY >= (int)this.y && mouseY <= (int)this.y + 28;
      this.headerHoverAnim.setTarget(headerHovered ? 1.0 : 0.0);
      this.headerHoverAnim.update(dt);
      if (this.kind != FablePanel.Kind.CREDITS) {
         List<Module> modules = this.visibleModules(searchQuery);
         int bodyY = (int)this.y + 28;
         int rowX = (int)this.x + 6;
         int rowW = 125;
         int entryY = bodyY + 4 - (int)Math.round(this.scrollOffset);

         for (Module m : modules) {
            Animation toggle = this.toggleAnimFor(m);
            toggle.setTarget(m.isEnabled() ? 1.0 : 0.0);
            toggle.update(dt);
            boolean hovered = !this.collapsed && mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= entryY && mouseY < entryY + 22;
            Animation hover = this.hoverAnimFor(m);
            hover.setTarget(hovered ? 1.0 : 0.0);
            hover.update(dt);
            entryY += 22;
         }
      }
   }

   public void renderNvg(NVGRenderer vg, double alpha) {
      if (vg != null) {
         int panelH = this.getHeight();
         float a = (float)Math.max(0.0, Math.min(1.0, alpha));
         int glowColor = ColorUtil.withAlpha(ClickGui.CREAM, a * 0.15);
         vg.glow((float)this.x, (float)this.y, 140.0F, panelH, 8.0F, 4.0F, glowColor);
         vg.rect((float)this.x, (float)this.y, 140.0F, panelH, 8.0F, ColorUtil.withAlpha(ClickGui.PANEL, a));
         if (!this.collapsed) {
            vg.line(
               (float)this.x + 1.0F,
               (float)this.y + 28.0F,
               (float)this.x + 140.0F - 1.0F,
               (float)this.y + 28.0F,
               1.0F,
               ColorUtil.withAlpha(ClickGui.LINE, a * 0.5)
            );
         }

         vg.rectOutline((float)this.x, (float)this.y, 140.0F, panelH, 8.0F, 1.0F, ColorUtil.withAlpha(ClickGui.LINE, a));
      }
   }

   public void render(DrawContext ctx, double alpha, int mouseX, int mouseY, String searchQuery) {
      int ix = (int)this.x;
      int iy = (int)this.y;
      this.tickAnimations(this.frameDt(), mouseX, mouseY, searchQuery);
      this.renderHeaderText(ctx, ix, iy, alpha, mouseX, mouseY);
      if (!this.collapsed) {
         int bodyY = iy + 28;
         int bodyH = this.getHeight() - 28;
         if (this.kind == FablePanel.Kind.CREDITS) {
            ctx.enableScissor(ix, bodyY, ix + 140, bodyY + bodyH);

            try {
               this.renderCreditsBody(ctx, ix, bodyY, bodyH, alpha);
            } finally {
               ctx.disableScissor();
            }
         } else {
            List<Module> modules = this.visibleModules(searchQuery);
            if (modules.isEmpty()) {
               String msg = searchQuery != null && !searchQuery.isEmpty() ? "no matches" : "(empty)";
               int w = FableClient.MC.textRenderer.getWidth(msg);
               ctx.enableScissor(ix, bodyY, ix + 140, bodyY + bodyH);

               try {
                  ctx.drawText(FableClient.MC.textRenderer, msg, ix + 70 - w / 2, bodyY + 20, ColorUtil.withAlpha(ClickGui.MUTED, alpha), false);
               } finally {
                  ctx.disableScissor();
               }
            } else {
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

               ctx.enableScissor(ix, bodyY, ix + 140, bodyY + bodyH);

               try {
                  int entryY = bodyY + 4 - (int)Math.round(this.scrollOffset);

                  for (Module m : modules) {
                     if (entryY + 22 < bodyY) {
                        entryY += 22;
                     } else {
                        if (entryY > bodyY + bodyH) {
                           break;
                        }

                        this.renderModuleEntry(ctx, m, ix + 6, entryY, 125, alpha, mouseX, mouseY);
                        entryY += 22;
                     }
                  }

                  if (this.maxScroll > 0) {
                     int trackX = ix + 140 - 3 - 2;
                     int trackY = bodyY + 2;
                     int trackH = bodyH - 4;
                     ClickGui.fillRoundedRect(ctx, trackX, trackY, 3, trackH, 2, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.4));
                     double thumbFrac = this.scrollOffset / this.maxScroll;
                     int thumbH = Math.max(20, (int)((double)trackH * bodyH / (bodyH + this.maxScroll)));
                     int thumbY = trackY + (int)((trackH - thumbH) * thumbFrac);
                     ClickGui.fillRoundedRect(ctx, trackX, thumbY, 3, thumbH, 2, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
                  }
               } finally {
                  ctx.disableScissor();
               }
            }
         }
      }
   }

   private void renderHeaderText(DrawContext ctx, int ix, int iy, double alpha, int mouseX, int mouseY) {
      double hoverT = this.headerHoverAnim.getValue();
      if (hoverT > 0.01) {
         ClickGui.fillRoundedRect(ctx, ix, iy, 140, 28, 8, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.08 * hoverT));
      }

      int iconSize = 14;
      int iconX = ix + 5;
      int iconY = iy + (28 - iconSize) / 2;
      Identifier iconId = getCategoryIcon(this.category, this.kind);
      if (iconId != null) {
         ctx.drawTexture(RenderPipelines.GUI_TEXTURED, iconId, iconX, iconY, 1.0F, 1.0F, iconSize, iconSize, 16, 16);
      } else {
         ctx.fill(iconX, iconY, iconX + iconSize, iconY + iconSize, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
      }

      String name = this.title.toUpperCase();
      ctx.drawText(FableClient.MC.textRenderer, name, ix + 6 + iconSize + 4, iy + (28 - 9) / 2 + 1, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
      int chevronRightEdge = ix + 140 - 8;
      if (this.kind == FablePanel.Kind.STANDARD && this.category != null) {
         int totalCount = FableClient.MODULES.getModulesByCategory(this.category).size();
         int enabledCount = 0;

         for (Module m : FableClient.MODULES.getModulesByCategory(this.category)) {
            if (m.isEnabled()) {
               enabledCount++;
            }
         }

         String countText = String.valueOf(totalCount);
         int countW = FableClient.MC.textRenderer.getWidth(countText);
         int pillW = countW + 10;
         int pillH = 14;
         int pillX = ix + 140 - pillW - 8;
         int pillY = iy + (28 - pillH) / 2;
         int pillBg = enabledCount > 0 ? 545292424 : 268435456;
         ClickGui.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 5, ColorUtil.withAlpha(pillBg, alpha));
         int bColor = enabledCount > 0 ? -11183534 : ClickGui.LINE;
         ClickGui.strokeRoundedRect(ctx, pillX, pillY, pillW, pillH, 5, ColorUtil.withAlpha(bColor, alpha));
         int cColor = enabledCount > 0 ? ClickGui.TEXT : ClickGui.MUTED;
         ctx.drawText(FableClient.MC.textRenderer, countText, pillX + 5, pillY + (pillH - 8) / 2 + 1, ColorUtil.withAlpha(cColor, alpha), false);
         chevronRightEdge = pillX - 4;
      }

      String chevron = this.collapsed ? "▾" : "▸";
      int chevronW = FableClient.MC.textRenderer.getWidth(chevron);
      ctx.drawText(
         FableClient.MC.textRenderer, chevron, chevronRightEdge - chevronW, iy + (28 - 9) / 2 + 1, ColorUtil.withAlpha(ClickGui.MUTED, alpha), false
      );
   }

   private void renderModuleEntry(DrawContext ctx, Module m, int rowX, int rowY, int rowW, double alpha, int mouseX, int mouseY) {
      if (m instanceof ThemePresetModule) {
         this.renderThemePresetEntry(ctx, (ThemePresetModule)m, rowX, rowY, rowW, alpha, mouseX, mouseY);
      } else {
         boolean enabled = m.isEnabled();
         double toggleT = this.toggleAnimFor(m).getValue();
         double hoverT = this.hoverAnimFor(m).getValue();
         if (hoverT > 0.01) {
            ClickGui.fillRoundedRect(ctx, rowX - 2, rowY, rowW + 4, 22, 4, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.08 * hoverT));
         }

         int nameColor = enabled ? ClickGui.TEXT : ClickGui.MUTED;
         ctx.drawText(FableClient.MC.textRenderer, m.getName(), rowX + 4, rowY + (22 - 9) / 2, ColorUtil.withAlpha(nameColor, alpha), false);
         int pillX = rowX + rowW - 28 + 2;
         int pillY = rowY + 4;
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
         ClickGui.fillRoundedRect(ctx, pillX, pillY, 28, 14, 7, ColorUtil.withAlpha(pillColor, alpha));
         int knobRange = 14;
         int knobX = pillX + 3 + (int)Math.round(knobRange * toggleT);
         int knobY = pillY + 3;
         ClickGui.fillRoundedRect(ctx, knobX, knobY, 8, 8, 4, ColorUtil.withAlpha(ClickGui.TEXT, alpha));
      }
   }

   private void renderThemePresetEntry(DrawContext ctx, ThemePresetModule tpm, int rowX, int rowY, int rowW, double alpha, int mouseX, int mouseY) {
      Theme preset = tpm.getPreset();
      boolean active = tpm.isEnabled();
      double hoverT = this.hoverAnimFor(tpm).getValue();
      if (hoverT > 0.01) {
         ClickGui.fillRoundedRect(ctx, rowX - 2, rowY, rowW + 4, 22, 4, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.08 * hoverT));
      }

      int nameColor = active ? ClickGui.TEXT : ClickGui.MUTED;
      ctx.drawText(FableClient.MC.textRenderer, tpm.getName(), rowX + 4, rowY + (22 - 9) / 2, ColorUtil.withAlpha(nameColor, alpha), false);
      int dotSize = 8;
      int dotX = rowX + rowW - dotSize - 6;
      int dotY = rowY + (22 - dotSize) / 2;
      if (active) {
         ClickGui.fillRoundedRect(ctx, dotX, dotY, dotSize, dotSize, dotSize / 2, ColorUtil.withAlpha(preset.accent, alpha));
      } else {
         ClickGui.strokeRoundedRect(ctx, dotX, dotY, dotSize, dotSize, dotSize / 2, ColorUtil.withAlpha(preset.accent, alpha * 0.7));
      }
   }

   private void renderCreditsBody(DrawContext ctx, int ix, int bodyY, int bodyH, double alpha) {
      String[] lines = new String[]{
         "FABLE CLIENT v1.0.0",
         "",
         "Authors:",
         "  tq1r",
         "  b1eed",
         "",
         "Visual-only client for 2b2t.",
         "Zero outbound packets.",
         "",
         "Press RSHIFT to close.",
         "F8 to edit HUD."
      };
      int y = bodyY + 12;

      for (String line : lines) {
         int w = FableClient.MC.textRenderer.getWidth(line);
         ctx.drawText(
            FableClient.MC.textRenderer,
            line,
            ix + 70 - w / 2,
            y,
            ColorUtil.withAlpha(!line.isEmpty() && !line.endsWith(":") ? ClickGui.TEXT : ClickGui.MUTED, alpha),
            false
         );
         y += 12;
      }
   }

   public boolean onMouseClicked(double mouseX, double mouseY, int button) {
      if (mouseX >= this.x && mouseX <= this.x + 140.0 && mouseY >= this.y && mouseY <= this.y + 28.0) {
         if (button == 0) {
            this.dragging = true;
            this.movedDuringDrag = false;
            this.pressMouseX = mouseX;
            this.pressMouseY = mouseY;
            this.dragOffsetX = mouseX - this.x;
            this.dragOffsetY = mouseY - this.y;
         }

         if (button == 1) {
            this.collapsed = !this.collapsed;
         }

         return true;
      } else {
         if (this.collapsed) {
            return false;
         }

         if (!(mouseX < this.x) && !(mouseX > this.x + 140.0)) {
            if (!(mouseY < this.y + 28.0) && !(mouseY > this.y + this.getHeight())) {
               if (this.kind == FablePanel.Kind.CREDITS) {
                  return false;
               }

               List<Module> modules = this.visibleModules(ClickGui.searchQuery);
               int bodyY = (int)this.y + 28;
               int rowX = (int)this.x + 6;
               int rowW = 125;
               int entryY = bodyY + 4 - (int)Math.round(this.scrollOffset);

               for (Module m : modules) {
                  if (mouseX >= rowX - 2 && mouseX <= rowX + rowW + 2 && mouseY >= entryY && mouseY < entryY + 22) {
                     if (button == 0) {
                        m.toggle();
                     } else if (button == 1) {
                        if (FableClient.CLICK_GUI != null) {
                           FableClient.CLICK_GUI.openSettings(m);
                        }
                     } else if (button == 2) {
                        m.setFavorite(!m.isFavorite());
                     }

                     return true;
                  }

                  entryY += 22;
               }

               return false;
            } else {
               return false;
            }
         } else {
            return false;
         }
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
            int sw = FableClient.MC.getWindow().getScaledWidth();
            int sh = FableClient.MC.getWindow().getScaledHeight();
            if (this.x < 0.0) {
               this.x = 0.0;
            }

            if (this.y < 0.0) {
               this.y = 0.0;
            }

            if (this.x + 140.0 > sw) {
               this.x = sw - 140;
            }

            if (this.y + 28.0 > sh) {
               this.y = sh - 28;
            }
         }
      }
   }

   public void onMouseReleased(double mouseX, double mouseY, int button) {
      if (this.dragging) {
         if (!this.movedDuringDrag) {
            this.collapsed = !this.collapsed;
         }

         this.dragging = false;
         this.movedDuringDrag = false;
      }
   }

   public boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
      if (this.collapsed) {
         return false;
      }

      if (!(mouseX < this.x) && !(mouseX > this.x + 140.0)) {
         if (mouseY < this.y + 28.0 || mouseY > this.y + this.getHeight()) {
            return false;
         }

         if (this.kind == FablePanel.Kind.CREDITS) {
            return false;
         }

         if (this.maxScroll <= 0) {
            return false;
         }

         this.scrollTargetOffset -= amount * 24.0;
         this.scrollTargetOffset = Math.max(0.0, Math.min(this.maxScroll, this.scrollTargetOffset));
         return true;
      } else {
         return false;
      }
   }

   public void onSearchChanged(String searchQuery) {
      this.scrollOffset = 0.0;
      this.scrollTargetOffset = 0.0;
   }

   private static Identifier getCategoryIcon(Category category, FablePanel.Kind kind) {
      if (kind == FablePanel.Kind.CREDITS) {
         return Identifier.of("minecraft", "textures/item/enchanted_book.png");
      }

      if (category == null) {
         return null;
      }

      switch (category) {
         case ESP:
            return Identifier.of("minecraft", "textures/item/ender_eye.png");
         case VISUAL:
            return Identifier.of("minecraft", "textures/item/spyglass.png");
         case WORLD:
            return Identifier.of("minecraft", "textures/item/map.png");
         case RENDER:
            return Identifier.of("minecraft", "textures/item/amethyst_shard.png");
         case HUD:
            return Identifier.of("minecraft", "textures/item/clock_00.png");
         case THEME:
            return Identifier.of("minecraft", "textures/item/nether_star.png");
         default:
            return null;
      }
   }

   public enum Kind {
      STANDARD,
      THEME,
      CREDITS;
   }
}
