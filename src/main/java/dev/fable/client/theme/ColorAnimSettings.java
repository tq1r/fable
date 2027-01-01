package dev.fable.client.theme;

import dev.fable.client.module.Module;
import dev.fable.client.module.settings.ColorSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.SliderSetting;

public final class ColorAnimSettings {
   public final CycleSetting colorMode;
   public final ColorSetting staticColor;
   public final ColorSetting gradientStart;
   public final ColorSetting gradientEnd;
   public final SliderSetting speed;
   public final SliderSetting saturation;
   public final SliderSetting brightness;
   public final SliderSetting alpha;

   public ColorAnimSettings(String prefix) {
      this.colorMode = new CycleSetting(
         prefix + " Color Mode",
         "Animation mode: Static, Rainbow, Gradient, Pulse, or Theme (follows active GUI theme).",
         new String[]{"Static", "Rainbow", "Gradient", "Pulse", "Theme"},
         0
      );
      this.staticColor = new ColorSetting(prefix + " Static Color", "Color used in Static and Pulse modes.", -858940);
      this.gradientStart = new ColorSetting(prefix + " Gradient Start", "Start color for Gradient mode.", -858940);
      this.gradientEnd = new ColorSetting(prefix + " Gradient End", "End color for Gradient mode.", -8607520);
      this.speed = new SliderSetting(prefix + " Speed", "Animation speed — full cycles per second.", 1.0, 0.1, 5.0, 0.1, "x");
      this.saturation = new SliderSetting(prefix + " Saturation", "Color saturation for Rainbow mode.", 80.0, 0.0, 100.0, 5.0, "%");
      this.brightness = new SliderSetting(prefix + " Brightness", "Color brightness for Rainbow mode.", 90.0, 0.0, 100.0, 5.0, "%");
      this.alpha = new SliderSetting(prefix + " Alpha", "Line opacity.", 75.0, 0.0, 100.0, 5.0, "%");
   }

   public void addSettingsTo(Module module) {
      module.addSetting(this.colorMode);
      module.addSetting(this.staticColor);
      module.addSetting(this.gradientStart);
      module.addSetting(this.gradientEnd);
      module.addSetting(this.speed);
      module.addSetting(this.saturation);
      module.addSetting(this.brightness);
      module.addSetting(this.alpha);
   }

   public ColorMode getMode() {
      switch (this.colorMode.getSelected()) {
         case "Rainbow":
            return ColorMode.RAINBOW;
         case "Gradient":
            return ColorMode.GRADIENT;
         case "Pulse":
            return ColorMode.PULSE;
         case "Theme":
            return ColorMode.THEME;
         default:
            return ColorMode.STATIC;
      }
   }

   public ColorModeContext buildContext(ColorModeContext reusable, long renderTimeMs, int themeAccent) {
      reusable.reset(renderTimeMs, themeAccent);
      reusable.staticColor = this.staticColor.getColor();
      reusable.gradientStart = this.gradientStart.getColor();
      reusable.gradientEnd = this.gradientEnd.getColor();
      reusable.speed = this.speed.getValue();
      reusable.saturation = (float)(this.saturation.getValue() / 100.0);
      reusable.brightness = (float)(this.brightness.getValue() / 100.0);
      reusable.alpha = (int)(this.alpha.getValue() / 100.0 * 255.0);
      return reusable;
   }
}
