package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;

public final class Nametags extends Module {
   private final SliderSetting range = new SliderSetting("Range", "How far away name tags stay visible.", 128.0, 64.0, 256.0, 16.0, " blocks");
   private final CheckboxSetting sneaking = new CheckboxSetting("Sneaking Players", "Show sneaking players' name tags through walls too.", true);

   public Nametags() {
      super("Nametags", "Extends nametag visibility range and reveals sneaking players.", Category.ESP);
      this.addSetting(this.range);
      this.addSetting(this.sneaking);
   }

   public static Nametags get() {
      return (Nametags)FableClient.MODULES.getByName("Nametags");
   }

   public double clampDistance(double distanceSq) {
      if (!this.isEnabled()) {
         return distanceSq;
      }

      double limitSq = this.range.getValue() * this.range.getValue();
      return distanceSq > limitSq ? Double.MAX_VALUE : Math.min(distanceSq, 4095.9);
   }

   public boolean isSeeThroughForced() {
      return this.isEnabled() && this.sneaking.isChecked();
   }
}
