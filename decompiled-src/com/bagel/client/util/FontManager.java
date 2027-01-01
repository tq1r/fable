package com.bagel.client.util;

import com.bagel.client.BagelClient;
import java.io.InputStream;

public final class FontManager {
   private static String currentFont = "Minecraft";
   private static boolean monocraftLoaded = false;

   private FontManager() {
   }

   public static String getCurrentFont() {
      return currentFont;
   }

   public static void setFont(String fontName) {
      currentFont = fontName;
      if ("Monocraft".equals(fontName) && !monocraftLoaded) {
         loadMonocraft();
      }

      BagelClient.LOGGER.info("[Font] Switched to: {}", fontName);
   }

   private static void loadMonocraft() {
      try {
         InputStream in = FontManager.class.getResourceAsStream("/assets/bagel-client/fonts/monocraft.ttf");
         if (in != null) {
            byte[] data = in.readAllBytes();
            in.close();
            monocraftLoaded = true;
            BagelClient.LOGGER.info("[Font] Monocraft loaded ({} bytes)", data.length);
         } else {
            BagelClient.LOGGER.warn("[Font] monocraft.ttf not found on classpath");
         }
      } catch (Exception e) {
         BagelClient.LOGGER.warn("[Font] Failed to load monocraft: {}", e.getMessage());
      }
   }

   public static boolean isMonocraftActive() {
      return "Monocraft".equals(currentFont) && monocraftLoaded;
   }
}
