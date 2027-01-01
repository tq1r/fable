package com.bagel.client.util;

import net.minecraft.text.Text;

public final class NameSanitizer {
   private static volatile String ownName = "";
   private static volatile boolean protectOwn = true;
   private static volatile boolean hideOthers = false;

   private NameSanitizer() {
   }

   public static void setOwnName(String name) {
      ownName = name == null ? "" : name;
   }

   public static void setProtectOwn(boolean v) {
      protectOwn = v;
   }

   public static void setHideOthers(boolean v) {
      hideOthers = v;
   }

   public static String getOwnName() {
      return ownName;
   }

   public static boolean isProtectOwn() {
      return protectOwn;
   }

   public static boolean isHideOthers() {
      return hideOthers;
   }

   public static String sanitize(String text) {
      if (text != null && !text.isEmpty()) {
         if (protectOwn && !ownName.isEmpty()) {
            text = text.replace(ownName, "You");
         }

         return text;
      } else {
         return text;
      }
   }

   public static Text sanitizeText(Text text) {
      if (text == null) {
         return null;
      }

      String original = text.getString();
      String sanitized = sanitize(original);
      return (Text)(sanitized.equals(original) ? text : Text.method_43470(sanitized).method_10862(text.method_10866()));
   }

   public static boolean shouldHideOther(String name) {
      return hideOthers && name != null && !name.isEmpty() ? !name.equals(ownName) : false;
   }

   public static String sanitizePlayerName(String name) {
      if (name == null || name.isEmpty()) {
         return name;
      } else if (protectOwn && !ownName.isEmpty() && name.equals(ownName)) {
         return "You";
      } else {
         return hideOthers && !name.equals(ownName) ? "***" : name;
      }
   }
}
