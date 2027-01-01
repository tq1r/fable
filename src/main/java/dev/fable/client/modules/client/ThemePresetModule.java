package dev.fable.client.modules.client;

import dev.fable.client.FableClient;
import dev.fable.client.gui.ClickGui;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.theme.Theme;
import dev.fable.client.theme.ThemeManager;

public final class ThemePresetModule extends Module {
   private final Theme preset;

   public ThemePresetModule(Theme preset) {
      super(preset.displayName, "Switch the Fable Client UI theme to " + preset.displayName + ".", Category.THEME);
      this.preset = preset;
   }

   public Theme getPreset() {
      return this.preset;
   }

   @Override
   public void toggle() {
      this.setEnabled(true);
   }

   @Override
   public void onKeyDown() {
   }

   @Override
   public void setEnabled(boolean on) {
      if (on) {
         if (this.isEnabled()) {
            this.applyTheme();
            if (FableClient.CONFIG != null) {
               FableClient.CONFIG.scheduleSave();
            }
         } else {
            if (FableClient.MODULES != null) {
               for (Module m : FableClient.MODULES.getModules()) {
                  if (m instanceof ThemePresetModule && m != this && m.isEnabled()) {
                     m.setEnabledSilently(false);
                  }
               }
            }

            this.setEnabledSilently(true);
         }
      }
   }

   @Override
   protected void onEnable() {
      this.applyTheme();
   }

   @Override
   protected void onDisable() {
   }

   private void applyTheme() {
      ThemeManager.setThemeById(this.preset.id);
      ClickGui.reloadTheme();
      if (FableClient.CONFIG != null) {
         FableClient.CONFIG.scheduleSave();
      }
   }

   public static ThemePresetModule getActivePresetModule() {
      if (FableClient.MODULES == null) {
         return null;
      }

      for (Module m : FableClient.MODULES.getModules()) {
         if (m instanceof ThemePresetModule && m.isEnabled()) {
            return (ThemePresetModule)m;
         }
      }

      return null;
   }

   public static void activatePresetById(String id) {
      if (FableClient.MODULES != null && id != null) {
         for (Module m : FableClient.MODULES.getModules()) {
            if (m instanceof ThemePresetModule tpm && tpm.preset.id.equals(id)) {
               tpm.setEnabled(true);
               return;
            }
         }
      }
   }

   public static void normalizeActivePreset() {
      if (FableClient.MODULES != null) {
         ThemePresetModule active = null;

         for (Module m : FableClient.MODULES.getModules()) {
            if (m instanceof ThemePresetModule tpm && tpm.isEnabled()) {
               if (active == null) {
                  active = tpm;
               } else {
                  tpm.setEnabledSilently(false);
               }
            }
         }

         if (active == null) {
            activatePresetById("fable");
         } else {
            active.applyTheme();
         }
      }
   }
}
