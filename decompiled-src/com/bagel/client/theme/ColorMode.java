package com.bagel.client.theme;

public enum ColorMode {
   STATIC,
   RAINBOW,
   GRADIENT,
   PULSE,
   THEME;

   public int resolve(ColorModeContext ctx) {
      switch (this) {
         case RAINBOW:
            return resolveRainbow(ctx);
         case GRADIENT:
            return resolveGradient(ctx);
         case PULSE:
            return resolvePulse(ctx);
         case THEME:
            return ctx.themeAccent;
         default:
            return ctx.staticColor;
      }
   }

   private static int resolveRainbow(ColorModeContext ctx) {
      double phase = (ctx.renderTimeMs * ctx.speed * 0.001 + ctx.targetIndex * 0.07) % 1.0;
      if (phase < 0.0) {
         phase++;
      }

      return ColorUtils.fromHsv((float)phase, ctx.saturation, ctx.brightness, ctx.alpha);
   }

   private static int resolveGradient(ColorModeContext ctx) {
      double timePhase = ctx.renderTimeMs * ctx.speed * 5.0E-4 % 1.0;
      if (timePhase < 0.0) {
         timePhase++;
      }

      double entityOffset = ctx.targetIndex % 8 / 8.0;
      double t = (timePhase + entityOffset) % 1.0;
      return ColorUtils.lerp(ctx.gradientStart, ctx.gradientEnd, t, ctx.alpha);
   }

   private static int resolvePulse(ColorModeContext ctx) {
      double pulse = 0.5 + 0.5 * Math.sin(ctx.renderTimeMs * ctx.speed * 0.001 * Math.PI * 2.0);
      float brightness = (float)(0.6 + 0.4 * pulse);
      float[] hsv = ColorUtils.toHsv(ctx.staticColor);
      return ColorUtils.fromHsv(hsv[0], hsv[1], brightness * hsv[2], ctx.alpha);
   }
}
