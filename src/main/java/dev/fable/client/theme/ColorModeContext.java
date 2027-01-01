package dev.fable.client.theme;

public final class ColorModeContext {
   public long renderTimeMs;
   public int targetIndex;
   public int staticColor;
   public int gradientStart;
   public int gradientEnd;
   public double speed;
   public float saturation;
   public float brightness;
   public int alpha;
   public int themeAccent;

   public void reset(long renderTimeMs, int themeAccent) {
      this.renderTimeMs = renderTimeMs;
      this.themeAccent = themeAccent;
      this.targetIndex = 0;
   }
}
