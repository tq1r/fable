package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import java.util.HashMap;
import java.util.Map;

public final class HudLayout {
   private static final Map<HudLayout.Anchor, Integer> topOffsets = new HashMap<>();
   private static final Map<HudLayout.Anchor, Integer> bottomOffsets = new HashMap<>();
   private static boolean initialized = false;

   private HudLayout() {
   }

   public static void resetIfNeeded() {
      if (!initialized) {
         for (HudLayout.Anchor a : HudLayout.Anchor.values()) {
            topOffsets.put(a, 4);
            bottomOffsets.put(a, 4);
         }

         initialized = true;
      }
   }

   public static int claim(HudLayout.Anchor anchor, int height) {
      resetIfNeeded();
      int screenHeight = FableClient.MC.getWindow().getScaledHeight();
      if (anchor != HudLayout.Anchor.TOP_LEFT && anchor != HudLayout.Anchor.TOP_RIGHT && anchor != HudLayout.Anchor.TOP_CENTER) {
         int offset = bottomOffsets.get(anchor);
         int y = screenHeight - offset - height;
         bottomOffsets.put(anchor, offset + height + 2);
         return y;
      } else {
         int y = topOffsets.get(anchor);
         topOffsets.put(anchor, y + height + 2);
         return y;
      }
   }

   public static void endFrame() {
      initialized = false;
   }

   public enum Anchor {
      TOP_LEFT,
      TOP_RIGHT,
      BOTTOM_LEFT,
      BOTTOM_RIGHT,
      TOP_CENTER;
   }
}
