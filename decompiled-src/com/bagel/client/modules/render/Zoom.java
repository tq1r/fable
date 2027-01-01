package com.bagel.client.modules.render;

import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.Animation;

public final class Zoom extends Module {
   private final SliderSetting factor = new SliderSetting("Factor", "How far to zoom in. 4x is a good scout mode.", 4.0, 2.0, 10.0, 0.5, "x");
   private final CycleSetting mode = new CycleSetting("Mode", "Hold the key to zoom, or toggle zoom on keypress.", new String[]{"Hold", "Toggle"}, 0);
   private final Animation currentFactor = new Animation(12.0);
   private boolean pressed;

   public Zoom() {
      super("Zoom", "Smoothly zoom the camera in to scout far away.", Category.VISUAL);
      this.addSetting(this.factor);
      this.addSetting(this.mode);
      this.setDefaultKeybind(67);
   }

   @Override
   protected void onEnable() {
      this.pressed = true;
   }

   @Override
   protected void onDisable() {
      this.pressed = false;
   }

   @Override
   public void onKeyDown() {
      if (this.mode.isSelected("Hold")) {
         this.setEnabled(true);
      } else {
         this.toggle();
      }
   }

   @Override
   public void onKeyUp() {
      if (this.mode.isSelected("Hold")) {
         this.setEnabled(false);
      }
   }

   public boolean isZooming() {
      return this.isEnabled();
   }

   public double getCurrentFactor(float tickDelta) {
      this.currentFactor.setTarget(this.isZooming() ? this.factor.getValue() : 1.0);
      this.currentFactor.update(tickDelta * 0.05);
      return Math.max(1.0, this.currentFactor.getValue());
   }

   public double getTargetFactor() {
      return this.factor.getValue();
   }
}
