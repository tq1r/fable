package dev.fable.client.modules.client;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.SoundManager;

public final class SoundModule extends Module {
   public final CheckboxSetting enabled = new CheckboxSetting("Enabled", "Master toggle for all UI sounds.", true);
   public final SliderSetting volume = new SliderSetting("Volume", "Master volume for UI sounds.", 0.6, 0.0, 1.0, 0.05, "");
   public final CheckboxSetting toggleSounds = new CheckboxSetting("Toggle Sounds", "Chime when a module is enabled or disabled.", true);
   public final CheckboxSetting clickSounds = new CheckboxSetting("Click Sounds", "Soft click when GUI elements are clicked.", true);
   public final CheckboxSetting toastChimes = new CheckboxSetting("Toast Chimes", "Bell chime when a toast notification appears.", true);

   public SoundModule() {
      super("Sounds", "Control FableClient's custom UI sound effects.", Category.THEME);
      this.addSetting(this.enabled);
      this.addSetting(this.volume);
      this.addSetting(this.toggleSounds);
      this.addSetting(this.clickSounds);
      this.addSetting(this.toastChimes);
      this.syncToSoundManager();
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         this.syncToSoundManager();
      } else {
         SoundManager.get().setEnabled(false);
      }
   }

   public void syncToSoundManager() {
      SoundManager sm = SoundManager.get();
      sm.setEnabled(this.enabled.isChecked());
      sm.setVolume((float)this.volume.getValue());
      sm.setToggleSoundsEnabled(this.toggleSounds.isChecked());
      sm.setClickSoundsEnabled(this.clickSounds.isChecked());
      sm.setToastChimesEnabled(this.toastChimes.isChecked());
   }
}
