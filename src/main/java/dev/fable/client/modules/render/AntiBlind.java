package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;

public final class AntiBlind extends Module {
   private final CheckboxSetting blindness = new CheckboxSetting("Blindness", "Remove blindness effect overlay.", true);
   private final CheckboxSetting darkness = new CheckboxSetting("Darkness", "Remove darkness effect overlay.", true);
   private final CheckboxSetting nausea = new CheckboxSetting("Nausea", "Remove nausea effect overlay.", false);

   public AntiBlind() {
      super("Anti Blind", "Removes screen overlays from blindness, darkness, and nausea effects.", Category.VISUAL);
      this.addSetting(this.blindness);
      this.addSetting(this.darkness);
      this.addSetting(this.nausea);
   }

   public boolean shouldCancelBlindness() {
      return this.isEnabled() && this.blindness.isChecked();
   }

   public boolean shouldCancelDarkness() {
      return this.isEnabled() && this.darkness.isChecked();
   }

   public boolean shouldCancelNausea() {
      return this.isEnabled() && this.nausea.isChecked();
   }

   public static AntiBlind get() {
      return (AntiBlind)FableClient.MODULES.getByName("AntiBlind");
   }
}
