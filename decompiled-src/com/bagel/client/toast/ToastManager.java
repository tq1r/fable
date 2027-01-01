package com.bagel.client.toast;

import com.bagel.client.BagelClient;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.NameSanitizer;
import com.bagel.client.util.SoundManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;

public final class ToastManager {
   private static final int MAX_TOASTS = 5;
   private static final int HEIGHT = 20;
   private static final int CORNER_RADIUS = 6;
   private static final int ICON_SIZE = 12;
   private static final int ICON_X = 10;
   private static final int ICON_Y = 4;
   private static final int ICON_RADIUS = 3;
   private static final int TEXT_X = 28;
   private static final int TEXT_Y = 6;
   private static final int TEXT_GAP = 4;
   private static final int RIGHT_PAD = 10;
   private static final int SLIDE_OFFSET = 8;
   private static final int COLOR_BG = -652929768;
   private static final int COLOR_OUTLINE = 1308622847;
   private static final int COLOR_WHITE = -1;
   private static final int COLOR_MUTED = -5723984;
   private final List<Toast> toasts = new ArrayList<>();
   private final Map<String, Long> lastChimeMs = new HashMap<>();
   private ToastManager.Placement placement = ToastManager.Placement.TOP_CENTER;
   private boolean soundEnabled = true;
   private float volume = 0.5F;
   private boolean progressBar = true;
   private final Map<Toast, Float> smoothedY = new HashMap<>();
   private long lastFrameTime = 0L;

   public void setPlacement(ToastManager.Placement p) {
      this.placement = p;
   }

   public ToastManager.Placement getPlacement() {
      return this.placement;
   }

   public void setSoundEnabled(boolean v) {
      this.soundEnabled = v;
   }

   public boolean isSoundEnabled() {
      return this.soundEnabled;
   }

   public void setVolume(float v) {
      this.volume = Math.max(0.0F, Math.min(1.0F, v));
   }

   public float getVolume() {
      return this.volume;
   }

   public void setProgressBar(boolean v) {
      this.progressBar = v;
   }

   public boolean isProgressBar() {
      return this.progressBar;
   }

   public void add(Toast toast) {
      String key = toastKey(toast);

      for (int i = 0; i < this.toasts.size(); i++) {
         Toast existing = this.toasts.get(i);
         if (toastKey(existing).equals(key) && !existing.isExpired(System.currentTimeMillis())) {
            this.toasts.set(i, toast);
            this.maybeChime(toast);
            return;
         }
      }

      if (this.toasts.size() >= 5) {
         this.toasts.remove(0);
      }

      this.toasts.add(toast);
      this.maybeChime(toast);
   }

   public void clear() {
      this.toasts.clear();
      this.lastChimeMs.clear();
      this.smoothedY.clear();
   }

   public void update() {
      long now = System.currentTimeMillis();
      this.toasts.removeIf(t -> t.isExpired(now));
      if (this.lastChimeMs.size() > 64) {
         this.lastChimeMs.values().removeIf(ts -> now - ts > 100L);
      }

      this.smoothedY.keySet().removeIf(t -> !this.toasts.contains(t));
   }

   private static String toastKey(Toast t) {
      return (t.title == null ? "" : t.title) + "\u0000" + (t.subtitle == null ? "" : t.subtitle);
   }

   private void maybeChime(Toast toast) {
      if (this.soundEnabled && !(this.volume <= 0.0F)) {
         if (toast.tone != null) {
            long now = System.currentTimeMillis();
            String key = toastKey(toast);
            Long last = this.lastChimeMs.get(key);
            if (last == null || now - last >= 100L) {
               this.lastChimeMs.put(key, now);
               float pitch = Math.max(0.5F, Math.min(2.0F, toast.tone.pitch));
               SoundManager.get().playNotify(pitch);
            }
         }
      }
   }

   private static float smoothstep(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static float getProgress(long age) {
      if (age >= 2700L) {
         float t = (float)(age - 200L - 2500L) / 200.0F;
         return 1.0F - smoothstep(Math.max(0.0F, Math.min(1.0F, t)));
      } else {
         float t = (float)age / 200.0F;
         return smoothstep(Math.max(0.0F, Math.min(1.0F, t)));
      }
   }

   private static float getAlpha(long age) {
      float progress = getProgress(age);
      if (age >= 2700L) {
         return progress * progress * (3.0F - 2.0F * progress);
      }

      float inv = 1.0F - progress;
      return 1.0F - inv * inv * inv;
   }

   public void render(DrawContext context) {
      if (!this.toasts.isEmpty()) {
         int screenWidth = BagelClient.MC.method_22683().method_4486();
         int screenHeight = BagelClient.MC.method_22683().method_4502();
         long now = System.currentTimeMillis();
         long frameDelta = this.lastFrameTime == 0L ? 16L : Math.min(50L, now - this.lastFrameTime);
         this.lastFrameTime = now;
         float smoothFactor = 1.0F - (float)Math.exp(-frameDelta / 55.0);
         boolean isBottom = this.placement == ToastManager.Placement.BOTTOM_CENTER || this.placement == ToastManager.Placement.BOTTOM_RIGHT;
         boolean isCenter = this.placement == ToastManager.Placement.TOP_CENTER || this.placement == ToastManager.Placement.BOTTOM_CENTER;
         boolean isRight = this.placement == ToastManager.Placement.TOP_RIGHT || this.placement == ToastManager.Placement.BOTTOM_RIGHT;
         float targetY = 0.0F;
         int visibleCount = 0;

         for (int i = 0; i < this.toasts.size(); i++) {
            Toast toast = this.toasts.get(i);
            long age = now - toast.created;
            float alpha = getAlpha(age);
            if (!(alpha <= 0.02F)) {
               if (++visibleCount <= 5) {
                  String seg1 = NameSanitizer.sanitize(toast.title != null ? toast.title : "");
                  String seg2 = NameSanitizer.sanitize(toast.subtitle != null ? toast.subtitle : "");
                  String seg3 = toast.tone != null ? toast.tone.name() : "";
                  int seg1W = BagelClient.MC.field_1772.method_1727(seg1);
                  int seg2W = BagelClient.MC.field_1772.method_1727(seg2);
                  int seg3W = seg3.isEmpty() ? 0 : BagelClient.MC.field_1772.method_1727(seg3);
                  int toastW = 28 + seg1W + 4 + seg2W + (seg3.isEmpty() ? 0 : 4 + seg3W) + 10;
                  toastW = Math.max(120, toastW);
                  float progress = getProgress(age);
                  float slideOffset = (1.0F - progress) * 8.0F;
                  int x;
                  if (isCenter) {
                     x = (screenWidth - toastW) / 2;
                  } else if (isRight) {
                     x = screenWidth - 6 - toastW + (int)slideOffset;
                  } else {
                     x = 6 - (int)slideOffset;
                  }

                  float baseY;
                  if (isBottom) {
                     baseY = screenHeight - 6 - 20 - targetY;
                  } else {
                     baseY = 6.0F + targetY;
                  }

                  Float prevY = this.smoothedY.get(toast);
                  float actualY;
                  if (prevY == null) {
                     actualY = baseY;
                  } else {
                     actualY = prevY + (baseY - prevY) * smoothFactor;
                  }

                  this.smoothedY.put(toast, actualY);
                  int y = Math.round(actualY);
                  targetY += 24.0F;
                  this.renderToast(context, toast, x, y, toastW, alpha, age, seg1, seg2, seg3, seg1W, seg2W, seg3W);
               }
            }
         }
      }
   }

   private void renderToast(
      DrawContext ctx, Toast toast, int x, int y, int w, float alpha, long age, String seg1, String seg2, String seg3, int seg1W, int seg2W, int seg3W
   ) {
      int toneColor = toast.tone != null ? toast.tone.color : -5723984;
      fillRoundedRect(ctx, x, y, w, 20, 6, ColorUtil.withAlpha(-652929768, alpha));
      strokeRoundedRect(ctx, x, y, w, 20, 6, ColorUtil.withAlpha(1308622847, alpha));
      String glyph = toast.tone != null ? toast.tone.glyph : "";
      if (!glyph.isEmpty()) {
         int iconX = x + 10;
         int iconY = y + 4;
         fillRoundedRect(ctx, iconX, iconY, 12, 12, 3, ColorUtil.withAlpha(toneColor, alpha * 0.18F));
         int glyphW = BagelClient.MC.field_1772.method_1727(glyph);
         int glyphX = iconX + (12 - glyphW + 1) / 2;
         int glyphY = iconY + 2 + 1;
         ctx.method_51433(BagelClient.MC.field_1772, glyph, glyphX, glyphY, ColorUtil.withAlpha(toneColor, alpha), false);
      }

      int textX = x + 28;
      int textY = y + 6;
      if (!seg1.isEmpty()) {
         ctx.method_51433(BagelClient.MC.field_1772, seg1, textX, textY, ColorUtil.withAlpha(-1, alpha), false);
         textX += seg1W + 4;
      }

      if (!seg2.isEmpty()) {
         ctx.method_51433(BagelClient.MC.field_1772, seg2, textX, textY, ColorUtil.withAlpha(toast.accent, alpha), false);
         textX += seg2W + 4;
      }

      if (!seg3.isEmpty()) {
         ctx.method_51433(BagelClient.MC.field_1772, seg3, textX, textY, ColorUtil.withAlpha(toneColor, alpha), false);
      }

      if (this.progressBar && age < 2700L) {
         long elapsed = age;
         long total = 2700L;
         float progress = 1.0F - Math.min(1.0F, (float)elapsed / (float)total);
         if (progress > 0.0F) {
            int barW = w - 12;
            int barX = x + 6;
            int barY = y + 20 - 2;
            int filledW = (int)(barW * progress);
            ctx.method_25294(barX, barY, barX + filledW, barY + 1, ColorUtil.withAlpha(toneColor, alpha * 0.85F));
         }
      }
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
         ctx.method_25294(x + w - inset - 1, y + i, x + w - inset, y + i + 1, color);
         ctx.method_25294(x + inset, y + h - i - 1, x + inset + 1, y + h - i, color);
         ctx.method_25294(x + w - inset - 1, y + h - i - 1, x + w - inset, y + h - i, color);
      }
   }

   public enum Placement {
      TOP_CENTER,
      BOTTOM_CENTER,
      TOP_RIGHT,
      BOTTOM_RIGHT;
   }
}
