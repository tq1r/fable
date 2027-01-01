package com.bagel.client.theme;

public final class ThemeManager {
   private static Theme activeTheme = Theme.bagel();
   private static String activeThemeId = "bagel";
   private static int customPrimary = -1;
   private static int customAccent = -1;
   private static int customBackground = -1;

   private ThemeManager() {
   }

   public static Theme getActiveTheme() {
      return activeTheme;
   }

   public static String getActiveThemeId() {
      return activeThemeId;
   }

   public static int getPrimary() {
      return customPrimary >= 0 ? customPrimary : activeTheme.primary;
   }

   public static int getSecondary() {
      return activeTheme.secondary;
   }

   public static int getAccent() {
      return customAccent >= 0 ? customAccent : activeTheme.accent;
   }

   public static int getAccentDark() {
      return activeTheme.accentDark;
   }

   public static int getBackground() {
      return customBackground >= 0 ? customBackground : activeTheme.background;
   }

   public static int getPanel() {
      return activeTheme.panel;
   }

   public static int getPanelHover() {
      return activeTheme.panelHover;
   }

   public static int getBorder() {
      return activeTheme.border;
   }

   public static int getText() {
      return activeTheme.text;
   }

   public static int getTextMuted() {
      return activeTheme.textMuted;
   }

   public static int getEnabledColor() {
      return activeTheme.enabled;
   }

   public static int getDisabledColor() {
      return activeTheme.disabled;
   }

   public static int getWarning() {
      return activeTheme.warning;
   }

   public static int getError() {
      return activeTheme.error;
   }

   public static int getCustomPrimary() {
      return customPrimary;
   }

   public static int getCustomAccent() {
      return customAccent;
   }

   public static int getCustomBackground() {
      return customBackground;
   }

   public static void setThemeById(String id) {
      Theme t = Theme.byId(id);
      if (t == null) {
         t = Theme.bagel();
         id = "bagel";
      }

      activeTheme = t;
      activeThemeId = id;
      customPrimary = -1;
      customAccent = -1;
      customBackground = -1;
   }

   public static void setCustomPrimary(int argb) {
      customPrimary = argb;
   }

   public static void setCustomAccent(int argb) {
      customAccent = argb;
   }

   public static void setCustomBackground(int argb) {
      customBackground = argb;
   }

   public static void clearCustomOverrides() {
      customPrimary = -1;
      customAccent = -1;
      customBackground = -1;
   }

   public static String save() {
      return activeThemeId + "|" + customPrimary + "|" + customAccent + "|" + customBackground;
   }

   public static void load(String saved) {
      if (saved != null && !saved.isEmpty()) {
         String[] parts = saved.split("\\|");
         if (parts.length == 0) {
            setThemeById("bagel");
         } else {
            setThemeById(parts[0]);
            if (parts.length >= 2) {
               try {
                  customPrimary = Integer.parseInt(parts[1]);
               } catch (NumberFormatException var5) {
               }
            }

            if (parts.length >= 3) {
               try {
                  customAccent = Integer.parseInt(parts[2]);
               } catch (NumberFormatException var4) {
               }
            }

            if (parts.length >= 4) {
               try {
                  customBackground = Integer.parseInt(parts[3]);
               } catch (NumberFormatException var3) {
               }
            }
         }
      } else {
         setThemeById("bagel");
      }
   }
}
