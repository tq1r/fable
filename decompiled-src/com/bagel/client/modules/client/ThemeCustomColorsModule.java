package com.bagel.client.modules.client;

import com.bagel.client.gui.ClickGui;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.ColorSetting;
import com.bagel.client.theme.ThemeManager;

public final class ThemeCustomColorsModule extends Module {
   private static final int NO_OVERRIDE = -16777216;
   private final ColorSetting customAccent = new ColorSetting("Custom Accent", "Override the active theme's accent color. Solid black = use preset.", -16777216);
   private final ColorSetting customPrimary = new ColorSetting(
      "Custom Primary", "Override the active theme's primary color. Solid black = use preset.", -16777216
   );
   private final ColorSetting customBackground = new ColorSetting(
      "Custom Background", "Override the active theme's deep background color. Solid black = use preset.", -16777216
   );

   public ThemeCustomColorsModule() {
      super("Custom Colors", "Override the active theme's accent, primary, and background colors.", Category.THEME);
      this.addSetting(this.customAccent);
      this.addSetting(this.customPrimary);
      this.addSetting(this.customBackground);
      this.setEnabledSilently(true);
   }

   @Override
   public void toggle() {
   }

   @Override
   public void onKeyDown() {
   }

   @Override
   public void setEnabled(boolean on) {
      if (on && !this.isEnabled()) {
         this.setEnabledSilently(true);
      }
   }

   @Override
   public void setEnabledSilently(boolean on) {
      if (on && !this.isEnabled()) {
         super.setEnabledSilently(true);
      }
   }

   @Override
   protected void onEnable() {
      this.applyOverrides();
   }

   @Override
   protected void onDisable() {
   }

   public void applyOverrides() {
      ThemeManager.setCustomAccent(this.customAccent.getColor() != -16777216 ? this.customAccent.getColor() : -1);
      ThemeManager.setCustomPrimary(this.customPrimary.getColor() != -16777216 ? this.customPrimary.getColor() : -1);
      ThemeManager.setCustomBackground(this.customBackground.getColor() != -16777216 ? this.customBackground.getColor() : -1);
      ClickGui.reloadTheme();
   }

   public int getCustomAccentArgb() {
      return this.customAccent.getColor();
   }

   public int getCustomPrimaryArgb() {
      return this.customPrimary.getColor();
   }

   public int getCustomBackgroundArgb() {
      return this.customBackground.getColor();
   }
}
