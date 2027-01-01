package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.util.Animation;

public final class Fullbright extends Module {
   private final CheckboxSetting fade = new CheckboxSetting("Fade", "Smoothly fade in and out.", true);
   private final Animation strength = new Animation(8.0);

   public Fullbright() {
      super("Fullbright", "Lets you see everything as if it were daylight.", Category.VISUAL);
      this.addSetting(this.fade);
      this.setDefaultKeybind(66);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      this.strength.setTarget(this.isEnabled() ? 1.0 : 0.0);
      this.strength.update(this.fade.isChecked() ? 0.05 : 0.5);
   }

   public boolean isNightVisionForced() {
      return this.isEnabled() || this.strength.getValue() > 0.001;
   }

   public float getNightVisionStrength() {
      return !this.isEnabled() && this.strength.getValue() <= 0.001 ? -1.0F : (float)this.strength.getValue();
   }
}
