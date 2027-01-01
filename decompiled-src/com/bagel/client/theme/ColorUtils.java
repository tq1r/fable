package com.bagel.client.theme;

import java.awt.Color;

public final class ColorUtils {
   private ColorUtils() {
   }

   public static int fromHsv(float h, float s, float v, int alpha) {
      Color c = Color.getHSBColor(snap01(h), snap01(s), snap01(v));
      return clampAlpha(alpha) << 24 | c.getRGB() & 16777215;
   }

   public static int fromHsv(float h, float s, float v, float alpha) {
      return fromHsv(h, s, v, (int)(alpha * 255.0F));
   }

   public static float[] toHsv(int argb) {
      int r = argb >> 16 & 0xFF;
      int g = argb >> 8 & 0xFF;
      int b = argb & 0xFF;
      float[] hsv = new float[3];
      Color.RGBtoHSB(r, g, b, hsv);
      return hsv;
   }

   public static int lerp(int start, int end, double t, int alpha) {
      if (t < 0.0) {
         t = 0.0;
      }

      if (t > 1.0) {
         t = 1.0;
      }

      int sr = start >> 16 & 0xFF;
      int sg = start >> 8 & 0xFF;
      int sb = start & 0xFF;
      int er = end >> 16 & 0xFF;
      int eg = end >> 8 & 0xFF;
      int eb = end & 0xFF;
      int r = (int)(sr + (er - sr) * t);
      int g = (int)(sg + (eg - sg) * t);
      int b = (int)(sb + (eb - sb) * t);
      int a = alpha < 0 ? (int)((start >> 24 & 0xFF) + ((end >> 24 & 0xFF) - (start >> 24 & 0xFF)) * t) : alpha;
      return clampAlpha(a) << 24 | r << 16 | g << 8 | b;
   }

   public static int withAlpha(int argb, int alpha) {
      return clampAlpha(alpha) << 24 | argb & 16777215;
   }

   public static int withAlpha(int argb, double alpha) {
      return withAlpha(argb, (int)(alpha * 255.0));
   }

   public static int withAlpha(int argb, float alpha) {
      return withAlpha(argb, (int)(alpha * 255.0F));
   }

   private static float snap01(float v) {
      if (v < 0.0F) {
         return 0.0F;
      } else {
         return v > 1.0F ? 1.0F : v;
      }
   }

   private static int clampAlpha(int a) {
      if (a < 0) {
         return 0;
      } else {
         return a > 255 ? 255 : a;
      }
   }
}
