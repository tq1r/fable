package com.bagel.client.modules.render;

import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;

public final class CustomSky extends Module {
   private final CycleSetting theme = new CycleSetting("Theme", "Sky color theme.", new String[]{"Midnight", "Storm", "Void", "Aurora", "Custom"}, 0);
   private final SliderSetting skyRed = new SliderSetting("Sky R", "Sky color red channel.", 10.0, 0.0, 255.0, 1.0, "");
   private final SliderSetting skyGreen = new SliderSetting("Sky G", "Sky color green channel.", 10.0, 0.0, 255.0, 1.0, "");
   private final SliderSetting skyBlue = new SliderSetting("Sky B", "Sky color blue channel.", 12.0, 0.0, 255.0, 1.0, "");

   public CustomSky() {
      super("Custom Sky", "Replaces the sky with a configurable color.", Category.VISUAL);
      this.addSetting(this.theme);
      this.addSetting(this.skyRed);
      this.addSetting(this.skyGreen);
      this.addSetting(this.skyBlue);
   }

   public int getTopColor() {
      String t = this.theme.getSelected();
      if (t.equals("Midnight")) {
         return 657932;
      }

      if (t.equals("Storm")) {
         return 1710622;
      }

      if (t.equals("Void")) {
         return 0;
      }

      if (t.equals("Aurora")) {
         return 662046;
      }

      int r = (int)this.skyRed.getValue();
      int g = (int)this.skyGreen.getValue();
      int b = (int)this.skyBlue.getValue();
      return r << 16 | g << 8 | b;
   }

   public int getBottomColor() {
      return this.getTopColor();
   }

   public boolean isCustomMode() {
      return this.theme.getSelected().equals("Custom");
   }
}
