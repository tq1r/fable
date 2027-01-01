package dev.fable.client.gui;

import dev.fable.client.FableClient;

public final class GuiScale {
   private static final int REFERENCE_WIDTH = 854;
   private static final int TOTAL_PANEL_WIDTH = 938;
   private static float scale = 1.0F;

   private GuiScale() {
   }

   public static void update() {
      int screenWidth = FableClient.MC.getWindow().getScaledWidth();
      float fitScale = (screenWidth - 20) / 938.0F;
      scale = Math.min(1.0F, fitScale);
      scale = Math.max(0.5F, scale);
   }

   public static float get() {
      return scale;
   }

   public static int s(int value) {
      return (int)(value * scale);
   }

   public static float sf(float value) {
      return value * scale;
   }
}
