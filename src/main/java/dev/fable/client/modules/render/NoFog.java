package dev.fable.client.modules.render;

import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;

public final class NoFog extends Module {
   private final CheckboxSetting water = new CheckboxSetting("Water", "See clearly underwater.", true);
   private final CheckboxSetting lava = new CheckboxSetting("Lava", "See through lava.", false);
   private final CheckboxSetting powderSnow = new CheckboxSetting("Powder Snow", "See through powder snow.", false);
   private final CheckboxSetting blindness = new CheckboxSetting("Blindness", "Also remove blindness and darkness fog.", false);

   public NoFog() {
      super("No Fog", "Removes distance fog for clear far sight.", Category.VISUAL);
      this.addSetting(this.water);
      this.addSetting(this.lava);
      this.addSetting(this.powderSnow);
      this.addSetting(this.blindness);
   }

   public boolean isWaterCleared() {
      return this.water.isChecked();
   }

   public boolean isLavaCleared() {
      return this.lava.isChecked();
   }

   public boolean isPowderSnowCleared() {
      return this.powderSnow.isChecked();
   }

   public boolean isBlindnessCleared() {
      return this.blindness.isChecked();
   }
}
