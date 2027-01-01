package com.bagel.client.util;

import java.awt.Color;

public final class ColorUtil {
   public static final int SILVER = -5723984;
   public static final int SILVER_DARK = -9934736;
   public static final int BG = -535555050;
   public static final int BG_LIGHT = -535028704;
   public static final int TEXT = -2565924;
   public static final int TEXT_MUTED = -9934736;
   public static final int GOLD = -5723984;
   public static final int GOLD_DARK = -9934736;

   private ColorUtil() {
   }

   public static int silverSweep(double pos) {
      double t = (pos % 1.0 + 1.0) % 1.0;
      int r = (int)Math.round(104.0 + 112.0 * t);
      int g = (int)Math.round(104.0 + 112.0 * t);
      int b = (int)Math.round(112.0 + 116.0 * t);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int goldSweep(double pos) {
      return silverSweep(pos);
   }

   public static int withAlpha(int color, double alpha) {
      int a = Math.max(0, Math.min(255, (int)(alpha * 255.0)));
      return a << 24 | color & 16777215;
   }

   public static int withAlpha(int color, int alpha) {
      int a = Math.max(0, Math.min(255, alpha));
      return a << 24 | color & 16777215;
   }

   public static int rainbow(double pos, float alpha) {
      Color hsb = Color.getHSBColor((float)((pos % 1.0 + 1.0) % 1.0), 0.6F, 1.0F);
      int a = Math.max(0, Math.min(255, (int)(alpha * 255.0F)));
      return a << 24 | hsb.getRed() << 16 | hsb.getGreen() << 8 | hsb.getBlue();
   }
}
