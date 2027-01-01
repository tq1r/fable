package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;

public final class RadialMenu {
   private static final int RADIUS = 110;
   private static final int HUB_RADIUS = 32;
   private static final int HUB_STROKE_RADIUS = 35;
   private static final int GAP_RADIUS = 40;
   private static final int MAX_PER_PAGE = 8;
   private static final int COLOR_SEGMENT_INACTIVE = -2144719564;
   private static final int COLOR_SEGMENT_HOVER = -1339413180;
   private static final int COLOR_SEGMENT_ACTIVE = -867074601;
   private static final int COLOR_SEGMENT_ENABLED = -867074601;
   private static final int COLOR_SEGMENT_ENABLED_HOVER = -529821720;
   private static final int COLOR_SEGMENT_INNER_GLOW = 1079082455;
   private static final int COLOR_HUB = -15921382;
   private static final int COLOR_HUB_INNER = -15592150;
   private static final int COLOR_HUB_STROKE = -11436585;
   private static final int COLOR_HUB_STROKE_INNER = -15061680;
   private static final int COLOR_TEXT = -1;
   private static final int COLOR_TEXT_MUTED = -5592406;
   private static final int COLOR_TEXT_GOLD = -4021414;
   private static final int COLOR_DIVIDER = 1615953367;
   private static final int COLOR_OUTER_RING = 1079082455;
   private static final int COLOR_GOLD_DOT = -4021414;
   private static final String[] SYMBOLS = new String[]{">", "/", "+", "#", "|", "~", "*", "="};
   private RadialMenu.State state = RadialMenu.State.CATEGORY_VIEW;
   private Category activeCategory = Category.ESP;
   private int modulePage = 0;
   private int hoveredSegment = -1;
   private boolean hoveredHub = false;
   private boolean hoveredNext = false;
   private List<Module> currentModules = new ArrayList<>();

   public Category getActiveCategory() {
      return this.activeCategory;
   }

   public void setActiveCategory(Category c) {
      this.activeCategory = c;
      this.updateModuleList();
   }

   private void updateModuleList() {
      this.currentModules = new ArrayList<>(BagelClient.MODULES.getModulesByCategory(this.activeCategory));
      this.currentModules.sort((a, b) -> {
         if (a.isFavorite() && !b.isFavorite()) {
            return -1;
         } else {
            return !a.isFavorite() && b.isFavorite() ? 1 : a.getName().compareToIgnoreCase(b.getName());
         }
      });
      this.modulePage = 0;
   }

   public boolean isModuleView() {
      return this.state == RadialMenu.State.MODULE_VIEW;
   }

   public void render(DrawContext ctx, int centerX, int centerY, double alpha) {
      int bw = 0;
      int numSegments = this.state == RadialMenu.State.CATEGORY_VIEW ? Category.values().length : Math.min(8, this.getModulePageCount());
      if (numSegments == 0) {
         this.fillCircle(ctx, centerX, centerY, 110, ColorUtil.withAlpha(-2144719564, alpha));
         this.fillCircle(ctx, centerX, centerY, 32, ColorUtil.withAlpha(-15921382, alpha));
         this.drawRing(ctx, centerX, centerY, 32, 35, ColorUtil.withAlpha(-11436585, alpha));
         String msg = "Empty";
         int mw = BagelClient.MC.field_1772.method_1727(msg);
         ctx.method_51433(BagelClient.MC.field_1772, msg, centerX - mw / 2, centerY - 4, ColorUtil.withAlpha(-5592406, alpha), false);
      } else {
         double segAngle = (Math.PI * 2) / numSegments;

         for (int seg = 0; seg < numSegments; seg++) {
            double angleStart = (-Math.PI / 2) + seg * segAngle;
            double angleEnd = angleStart + segAngle;
            int color;
            if (this.state == RadialMenu.State.CATEGORY_VIEW) {
               boolean isActive = Category.values()[seg] == this.activeCategory;
               boolean isHovered = seg == this.hoveredSegment;
               color = isActive ? (isHovered ? -529821720 : -867074601) : (isHovered ? -1339413180 : -2144719564);
            } else {
               Module m = this.getModuleOnPage(seg);
               boolean isEnabled = m != null && m.isEnabled();
               boolean isHovered = seg == this.hoveredSegment;
               color = isEnabled ? (isHovered ? -529821720 : -867074601) : (isHovered ? -1339413180 : -2144719564);
            }

            color = ColorUtil.withAlpha(color, alpha);
            this.drawPieSegment(ctx, centerX, centerY, 110, 40, angleStart, angleEnd, color);
            this.drawPieSegment(ctx, centerX, centerY, 52, 40, angleStart, angleEnd, ColorUtil.withAlpha(1079082455, alpha));
         }

         for (int var24 = 0; var24 <= numSegments; var24++) {
            double angle = (-Math.PI / 2) + var24 * segAngle;
            int x1 = centerX + (int)(40.0 * Math.cos(angle));
            int y1 = centerY + (int)(40.0 * Math.sin(angle));
            int x2 = centerX + (int)(110.0 * Math.cos(angle));
            int y2 = centerY + (int)(110.0 * Math.sin(angle));
            this.drawLine(ctx, x1, y1, x2, y2, ColorUtil.withAlpha(1615953367, alpha));
         }

         this.fillCircle(ctx, centerX, centerY, 32, ColorUtil.withAlpha(-15921382, alpha));
         this.fillCircle(ctx, centerX, centerY, 28, ColorUtil.withAlpha(-15592150, alpha));
         this.drawRing(ctx, centerX, centerY, 32, 35, ColorUtil.withAlpha(-11436585, alpha));
         this.drawRing(ctx, centerX, centerY, 29, 31, ColorUtil.withAlpha(-15061680, alpha));
         this.drawRing(ctx, centerX, centerY, 109, 110, ColorUtil.withAlpha(1079082455, alpha));
         if (this.state == RadialMenu.State.MODULE_VIEW) {
            String back = "<";
            bw = BagelClient.MC.field_1772.method_1727(back);
            ctx.method_51433(BagelClient.MC.field_1772, back, centerX - bw / 2, centerY - 4, ColorUtil.withAlpha(-1, alpha), false);
         } else {
            String b = "B";
            bw = BagelClient.MC.field_1772.method_1727(b);
            ctx.method_51433(BagelClient.MC.field_1772, b, centerX - bw / 2, centerY - 4, ColorUtil.withAlpha(-4021414, alpha), false);
         }

         for (int seg2 = 0; seg2 < numSegments; seg2++) {
            double midAngle = (-Math.PI / 2) + (seg2 + 0.5) * segAngle;
            int labelRadius = 75;
            int lx = centerX + (int)(labelRadius * Math.cos(midAngle));
            int ly = centerY + (int)(labelRadius * Math.sin(midAngle));
            boolean isHighlight;
            Object label;
            if (this.state == RadialMenu.State.CATEGORY_VIEW) {
               label = Category.values()[seg2].getDisplayName();
               isHighlight = Category.values()[seg2] == this.activeCategory;
            } else {
               Module m2 = this.getModuleOnPage(seg2);
               if (m2 == null) {
                  continue;
               }

               label = m2.getName();
               isHighlight = m2.isEnabled();
            }

            int labelColor = isHighlight ? ColorUtil.withAlpha(-1, alpha) : ColorUtil.withAlpha(-5592406, alpha);
            int maxW = 90;

            while (BagelClient.MC.field_1772.method_1727((String)label) > maxW && ((String)label).length() > 3) {
               label = ((String)label).substring(0, ((String)label).length() - 1);
            }

            if (BagelClient.MC.field_1772.method_1727((String)label) >= maxW && ((String)label).length() > 3) {
               label = ((String)label).substring(0, ((String)label).length() - 3) + "..";
            }

            int lw = BagelClient.MC.field_1772.method_1727((String)label);
            ctx.method_51433(BagelClient.MC.field_1772, (String)label, lx - lw / 2, ly - 4, labelColor, false);
            Module m;
            if (this.state == RadialMenu.State.MODULE_VIEW && (m = this.getModuleOnPage(seg2)) != null && m.isEnabled()) {
               ctx.method_25294(lx - 1, ly + 6, lx + 2, ly + 9, ColorUtil.withAlpha(-4021414, alpha));
            }
         }

         String title = this.state == RadialMenu.State.CATEGORY_VIEW
            ? this.activeCategory.getDisplayName().toUpperCase()
            : this.activeCategory.getDisplayName().toUpperCase();
         int tw = BagelClient.MC.field_1772.method_1727(title);
         ctx.method_51433(BagelClient.MC.field_1772, title, centerX - tw / 2, centerY + 110 + 10, ColorUtil.withAlpha(-1, alpha), false);
         if (this.state == RadialMenu.State.MODULE_VIEW && this.getModulePageCount() > 8) {
            int totalPages = (int)Math.ceil(this.currentModules.size() / 8.0);
            String pageText = "Page " + (this.modulePage + 1) + "/" + totalPages;
            int pw = BagelClient.MC.field_1772.method_1727(pageText);
            ctx.method_51433(BagelClient.MC.field_1772, pageText, centerX - pw / 2, centerY + 110 + 24, ColorUtil.withAlpha(-5592406, alpha), false);
            if (this.modulePage < totalPages - 1) {
               String nextText = "Next >";
               int nxW = BagelClient.MC.field_1772.method_1727(nextText);
               int btnX = centerX - nxW / 2;
               int btnY = centerY + 110 + 38;
               int bgColor = this.hoveredNext ? -868598460 : -1289081548;
               this.fillRoundedRect(ctx, btnX - 8, btnY - 2, nxW + 16, 14, 4, ColorUtil.withAlpha(bgColor, alpha));
               ctx.method_51433(BagelClient.MC.field_1772, nextText, btnX, btnY + 1, ColorUtil.withAlpha(-1, alpha), false);
            }

            if (this.modulePage > 0) {
               String prevText = "< Prev";
               int pxW = BagelClient.MC.field_1772.method_1727(prevText);
               int btnX = centerX - pxW / 2;
               int btnY = centerY + 110 + 56;
               this.fillRoundedRect(ctx, btnX - 8, btnY - 2, pxW + 16, 14, 4, ColorUtil.withAlpha(-1289081548, alpha));
               ctx.method_51433(BagelClient.MC.field_1772, prevText, btnX, btnY + 1, ColorUtil.withAlpha(-1, alpha), false);
            }
         }
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int centerX, int centerY) {
      double dx = mouseX - centerX;
      double dy = mouseY - centerY;
      double dist = Math.sqrt(dx * dx + dy * dy);
      if (dist < 35.0) {
         if (this.state == RadialMenu.State.MODULE_VIEW) {
            this.state = RadialMenu.State.CATEGORY_VIEW;
            return "back" != null;
         } else {
            return false;
         }
      } else {
         if (this.state == RadialMenu.State.MODULE_VIEW && this.getModulePageCount() > 8) {
            int totalPages = (int)Math.ceil(this.currentModules.size() / 8.0);
            if (this.modulePage < totalPages - 1) {
               String nextText = "Next >";
               int nxW = BagelClient.MC.field_1772.method_1727(nextText);
               int btnX = centerX - nxW / 2;
               int btnY = centerY + 110 + 38;
               if (mouseX >= btnX - 8 && mouseX <= btnX + nxW + 8 && mouseY >= btnY - 2 && mouseY <= btnY + 12) {
                  this.modulePage++;
                  return true;
               }
            }

            if (this.modulePage > 0) {
               String prevText = "< Prev";
               int pxW = BagelClient.MC.field_1772.method_1727(prevText);
               int btnX = centerX - pxW / 2;
               int btnY = centerY + 110 + 56;
               if (mouseX >= btnX - 8 && mouseX <= btnX + pxW + 8 && mouseY >= btnY - 2 && mouseY <= btnY + 12) {
                  this.modulePage--;
                  return true;
               }
            }
         }

         if (!(dist > 110.0) && !(dist < 40.0)) {
            int numSegments = this.state == RadialMenu.State.CATEGORY_VIEW ? Category.values().length : Math.min(8, this.getModulePageCount());
            if (numSegments == 0) {
               return false;
            }

            double segAngle = (Math.PI * 2) / numSegments;
            double angle = Math.atan2(dy, dx) + (Math.PI / 2);

            while (angle < 0.0) {
               angle += Math.PI * 2;
            }

            while (angle >= Math.PI * 2) {
               angle -= Math.PI * 2;
            }

            int seg = (int)(angle / segAngle);
            if (seg < 0 || seg >= numSegments) {
               return false;
            } else if (this.state == RadialMenu.State.CATEGORY_VIEW) {
               this.activeCategory = Category.values()[seg];
               this.updateModuleList();
               this.state = RadialMenu.State.MODULE_VIEW;
               return true;
            } else {
               return true;
            }
         } else {
            return false;
         }
      }
   }

   public String mouseRightClicked(double mouseX, double mouseY, int centerX, int centerY) {
      if (this.state != RadialMenu.State.MODULE_VIEW) {
         return null;
      }

      double dx = mouseX - centerX;
      double dy = mouseY - centerY;
      double dist = Math.sqrt(dx * dx + dy * dy);
      if (!(dist < 40.0) && !(dist > 110.0)) {
         int numSegments = Math.min(8, this.getModulePageCount());
         if (numSegments == 0) {
            return null;
         }

         double segAngle = (Math.PI * 2) / numSegments;
         double angle = Math.atan2(dy, dx) + (Math.PI / 2);

         while (angle < 0.0) {
            angle += Math.PI * 2;
         }

         while (angle >= Math.PI * 2) {
            angle -= Math.PI * 2;
         }

         int seg = (int)(angle / segAngle);
         if (seg >= 0 && seg < numSegments) {
            Module m = this.getModuleOnPage(seg);
            return m != null ? m.getName() : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public Module getClickedModule() {
      return this.state == RadialMenu.State.MODULE_VIEW && this.hoveredSegment >= 0 ? this.getModuleOnPage(this.hoveredSegment) : null;
   }

   public void updateHover(double mouseX, double mouseY, int centerX, int centerY) {
      double dx = mouseX - centerX;
      double dy = mouseY - centerY;
      double dist = Math.sqrt(dx * dx + dy * dy);
      this.hoveredHub = dist < 35.0;
      this.hoveredNext = false;
      if (!(dist < 40.0) && !(dist > 110.0)) {
         int numSegments = this.state == RadialMenu.State.CATEGORY_VIEW ? Category.values().length : Math.min(8, this.getModulePageCount());
         if (numSegments == 0) {
            this.hoveredSegment = -1;
         } else {
            double segAngle = (Math.PI * 2) / numSegments;
            double angle = Math.atan2(dy, dx) + (Math.PI / 2);

            while (angle < 0.0) {
               angle += Math.PI * 2;
            }

            while (angle >= Math.PI * 2) {
               angle -= Math.PI * 2;
            }

            this.hoveredSegment = (int)(angle / segAngle);
         }
      } else {
         this.hoveredSegment = -1;
         if (this.state == RadialMenu.State.MODULE_VIEW
            && this.getModulePageCount() > 8
            && this.modulePage < (int)Math.ceil(this.currentModules.size() / 8.0) - 1) {
            String nextText = "Next >";
            int nxW = BagelClient.MC.field_1772.method_1727(nextText);
            int btnX = centerX - nxW / 2;
            int btnY = centerY + 110 + 38;
            if (mouseX >= btnX - 8 && mouseX <= btnX + nxW + 8 && mouseY >= btnY - 2 && mouseY <= btnY + 12) {
               this.hoveredNext = true;
            }
         }
      }
   }

   private int getModulePageCount() {
      int total = this.currentModules.size();
      int start = this.modulePage * 8;
      return Math.min(8, total - start);
   }

   private Module getModuleOnPage(int index) {
      int actual = this.modulePage * 8 + index;
      return actual >= 0 && actual < this.currentModules.size() ? this.currentModules.get(actual) : null;
   }

   private void drawPieSegment(DrawContext ctx, int cx, int cy, int outerR, int innerR, double angleStart, double angleEnd, int color) {
      double segSpan = angleEnd - angleStart;
      double cosStart = Math.cos(angleStart);
      double sinStart = Math.sin(angleStart);
      double cosEnd = Math.cos(angleEnd);
      double sinEnd = Math.sin(angleEnd);

      for (int y = -outerR; y <= outerR; y++) {
         int xMaxOuter = (int)Math.sqrt((double)outerR * outerR - (double)y * y);
         if (xMaxOuter != 0) {
            int xMaxInner = (int)Math.sqrt(Math.max(0.0, (double)innerR * innerR - (double)y * y));
            int fillStart = -1;

            for (int x = -xMaxOuter; x <= xMaxOuter; x++) {
               double crossStart = cosStart * y - sinStart * x;
               double crossEnd = cosEnd * y - sinEnd * x;
               boolean inSegment = crossStart >= 0.0 && crossEnd <= 0.0;
               boolean outsideInner = Math.abs(x) >= xMaxInner || innerR == 0;
               if (inSegment && outsideInner) {
                  if (fillStart < 0) {
                     fillStart = x;
                  }
               } else if (fillStart >= 0) {
                  ctx.method_25294(cx + fillStart, cy + y, cx + x, cy + y + 1, color);
                  fillStart = -1;
               }
            }

            if (fillStart >= 0) {
               ctx.method_25294(cx + fillStart, cy + y, cx + xMaxOuter + 1, cy + y + 1, color);
            }
         }
      }
   }

   private void drawRing(DrawContext ctx, int cx, int cy, int innerR, int outerR, int color) {
      for (int y = -outerR; y <= outerR; y++) {
         int xOuter = (int)Math.sqrt((double)outerR * outerR - (double)y * y);
         int xInner = (int)Math.sqrt(Math.max(0.0, (double)innerR * innerR - (double)y * y));
         if (xOuter != 0) {
            if (xInner > 0) {
               ctx.method_25294(cx - xOuter, cy + y, cx - xInner, cy + y + 1, color);
               ctx.method_25294(cx + xInner, cy + y, cx + xOuter + 1, cy + y + 1, color);
            } else {
               ctx.method_25294(cx - xOuter, cy + y, cx + xOuter + 1, cy + y + 1, color);
            }
         }
      }
   }

   private void fillCircle(DrawContext ctx, int cx, int cy, int radius, int color) {
      for (int y = -radius; y <= radius; y++) {
         int xExtent = (int)Math.sqrt((double)radius * radius - (double)y * y);
         ctx.method_25294(cx - xExtent, cy + y, cx + xExtent + 1, cy + y + 1, color);
      }
   }

   private void drawLine(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
      int dx = Math.abs(x2 - x1);
      int dy = Math.abs(y2 - y1);
      int sx = x1 < x2 ? 1 : -1;
      int sy = y1 < y2 ? 1 : -1;
      int err = dx - dy;

      while (true) {
         ctx.method_25294(x1, y1, x1 + 1, y1 + 1, color);
         if (x1 == x2 && y1 == y2) {
            return;
         }

         int e2 = 2 * err;
         if (e2 > -dy) {
            err -= dy;
            x1 += sx;
         }

         if (e2 < dx) {
            err += dx;
            y1 += sy;
         }
      }
   }

   private void fillRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      r = Math.min(r, Math.min(w, h) / 2);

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

   private enum State {
      CATEGORY_VIEW,
      MODULE_VIEW;
   }
}
