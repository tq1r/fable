package com.bagel.client.util;

import java.util.Map;

public final class KeyNames {
   private static final Map<Integer, String> SPECIAL = Map.ofEntries(
      Map.entry(-1, ""),
      Map.entry(32, "Space"),
      Map.entry(340, "LShift"),
      Map.entry(344, "RShift"),
      Map.entry(341, "LCtrl"),
      Map.entry(345, "RCtrl"),
      Map.entry(342, "LAlt"),
      Map.entry(346, "RAlt"),
      Map.entry(258, "Tab"),
      Map.entry(280, "Caps"),
      Map.entry(257, "Enter"),
      Map.entry(256, "Esc"),
      Map.entry(259, "Back"),
      Map.entry(265, "Up"),
      Map.entry(264, "Down"),
      Map.entry(263, "Left"),
      Map.entry(262, "Right"),
      Map.entry(266, "PgUp"),
      Map.entry(267, "PgDn"),
      Map.entry(268, "Home"),
      Map.entry(269, "End"),
      Map.entry(260, "Ins"),
      Map.entry(261, "Del"),
      Map.entry(96, "`"),
      Map.entry(45, "-"),
      Map.entry(61, "="),
      Map.entry(91, "["),
      Map.entry(93, "]"),
      Map.entry(59, ";"),
      Map.entry(39, "'"),
      Map.entry(44, ","),
      Map.entry(46, "."),
      Map.entry(47, "/"),
      Map.entry(92, "\\"),
      Map.entry(334, "Numpad+"),
      Map.entry(333, "Numpad-"),
      Map.entry(332, "Numpad*"),
      Map.entry(331, "Numpad/")
   );

   private KeyNames() {
   }

   public static String getKeyName(int key) {
      String special = SPECIAL.get(key);
      if (special != null) {
         return special;
      } else if (key >= 48 && key <= 57) {
         return String.valueOf((char)(48 + key - 48));
      } else if (key >= 65 && key <= 90) {
         return String.valueOf((char)(65 + key - 65));
      } else {
         return key >= 290 && key <= 314 ? "F" + (key - 290 + 1) : "Key" + key;
      }
   }
}
