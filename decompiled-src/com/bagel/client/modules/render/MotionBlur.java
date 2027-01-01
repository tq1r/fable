package com.bagel.client.modules.render;

import com.bagel.client.gui.ClickGui;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.render.MotionBlurRenderer;

public final class MotionBlur extends Module {
   public final SliderSetting strength = new SliderSetting("Strength", "Blur strength", 30.0, 5.0, 100.0, 5.0, "%");
   public final CheckboxSetting fpsCompensated = new CheckboxSetting("FPS Compensated", "Keep blur consistent across framerates", true);
   public final CheckboxSetting accentTint = new CheckboxSetting("Accent Tint", "Tint trails with theme accent", true);
   public final SliderSetting tintAmount = new SliderSetting("Tint", "How strongly trails take the accent color", 30.0, 0.0, 100.0, 5.0, "%");

   public MotionBlur() {
      super("Motion Blur", "Cinematic motion blur effect.", Category.RENDER);
      this.addSetting(this.strength);
      this.addSetting(this.fpsCompensated);
      this.addSetting(this.accentTint);
      this.addSetting(this.tintAmount);
   }

   public double retention() {
      double s = this.strength.getValue() / 100.0;
      return 0.05 + s * 0.92;
   }

   public int accentColor() {
      return ClickGui.CREAM;
   }

   public float tintAmountValue() {
      return (float)(this.tintAmount.getValue() / 100.0);
   }

   public boolean fpsCompensated() {
      return this.fpsCompensated.isChecked();
   }

   @Override
   protected void onDisable() {
      MotionBlurRenderer.reset();
   }
}
