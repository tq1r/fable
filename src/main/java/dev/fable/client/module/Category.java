package dev.fable.client.module;

public enum Category {
   ESP("ESP", -5723984),
   VISUAL("Visual", -5723984),
   WORLD("World", -5723984),
   RENDER("Render", -5723984),
   HUD("HUD", -5723984),
   THEME("Theme", -5723984);

   private final String displayName;
   private final int accentColor;

   Category(String displayName, int accentColor) {
      this.displayName = displayName;
      this.accentColor = accentColor;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getAccentColor() {
      return this.accentColor;
   }
}
