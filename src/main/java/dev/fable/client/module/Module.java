package dev.fable.client.module;

import dev.fable.client.FableClient;
import dev.fable.client.module.settings.Setting;
import dev.fable.client.toast.Toast;
import dev.fable.client.util.Animation;
import dev.fable.client.util.KeyNames;
import dev.fable.client.util.SoundManager;
import java.util.ArrayList;
import java.util.List;

public abstract class Module {
   private final String name;
   private final String description;
   private final Category category;
   private final List<Setting> settings = new ArrayList<>();
   private boolean enabled;
   private int keybind = -1;
   private final Animation hudAnimation = new Animation(3.0);
   private boolean favorite = false;

   public Module(String name, String description, Category category) {
      this.name = name;
      this.description = description;
      this.category = category;
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public Category getCategory() {
      return this.category;
   }

   public List<Setting> getSettings() {
      return this.settings;
   }

   public boolean isSettingWindowEmpty() {
      return this.settings.isEmpty();
   }

   public void addSetting(Setting setting) {
      this.settings.add(setting);
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean on) {
      if (on && !this.canEnable()) {
         if (FableClient.TOASTS != null && FableClient.LICENSE != null) {
            FableClient.TOASTS.add(new Toast("License required", switch (FableClient.LICENSE.getState()) {
               case NO_KEY -> "No license key — click License on title screen";
               case INVALID_KEY -> "License key invalid or revoked";
               case HWID_MISMATCH -> "License bound to another machine";
               case UNREACHABLE -> "License server unreachable — try again in a moment";
               default -> "License required to enable modules";
            }, Toast.Tone.LICENSE));
         }
      } else {
         if (this.enabled != on) {
            this.enabled = on;

            try {
               if (on) {
                  this.onEnable();
               } else {
                  this.onDisable();
               }
            } catch (RuntimeException var3) {
               FableClient.LOGGER.error("Module " + this.name + " failed to " + (on ? "enable" : "disable"), var3);
            }

            this.notifyHud();
            FableClient.CONFIG.scheduleSave();
            if (on) {
               SoundManager.get().toggleOn();
               FableClient.TOASTS.add(Toast.activated(this.name));
            } else {
               SoundManager.get().toggleOff();
               FableClient.TOASTS.add(Toast.deactivated(this.name));
            }
         }
      }
   }

   public void setEnabledSilently(boolean on) {
      if (this.enabled != on) {
         this.enabled = on;

         try {
            if (on) {
               this.onEnable();
            } else {
               this.onDisable();
            }
         } catch (RuntimeException var3) {
            FableClient.LOGGER.error("Module " + this.name + " failed to " + (on ? "enable" : "disable"), var3);
         }

         this.notifyHud();
         this.getHudAnimation().jump(this.enabled ? 1.0 : 0.0);
      }
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void onKeyDown() {
      this.toggle();
   }

   public void onKeyUp() {
   }

   protected void onEnable() {
   }

   protected void onDisable() {
   }

   public int getKeybind() {
      return this.keybind;
   }

   public void setKeybind(int keybind) {
      this.keybind = keybind;
      FableClient.CONFIG.scheduleSave();
   }

   protected void setDefaultKeybind(int keybind) {
      this.keybind = keybind;
   }

   public String getKeyName() {
      return KeyNames.getKeyName(this.keybind);
   }

   protected void notifyHud() {
      this.hudAnimation.setTarget(this.enabled ? 1.0 : 0.0);
   }

   public Animation getHudAnimation() {
      return this.hudAnimation;
   }

   public boolean isFavorite() {
      return this.favorite;
   }

   public void setFavorite(boolean fav) {
      this.favorite = fav;
      FableClient.CONFIG.scheduleSave();
   }

   public static int getFps() {
      return FableClient.FPS.get();
   }

   private boolean canEnable() {
      return FableClient.LICENSE == null ? true : FableClient.LICENSE.isLicensed();
   }
}
