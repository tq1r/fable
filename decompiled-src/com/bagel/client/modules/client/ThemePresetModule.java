package com.bagel.client.modules.client;

import com.bagel.client.BagelClient;
import com.bagel.client.gui.ClickGui;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.theme.Theme;
import com.bagel.client.theme.ThemeManager;

public final class ThemePresetModule extends Module {
   private final Theme preset;

   public ThemePresetModule(Theme preset) {
      super(preset.displayName, "Switch the Bagel Client UI theme to " + preset.displayName + ".", Category.THEME);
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
            if (BagelClient.CONFIG != null) {
               BagelClient.CONFIG.scheduleSave();
            }
         } else {
            if (BagelClient.MODULES != null) {
               for (Module m : BagelClient.MODULES.getModules()) {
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
      if (BagelClient.CONFIG != null) {
         BagelClient.CONFIG.scheduleSave();
      }
   }

   public static ThemePresetModule getActivePresetModule() {
      if (BagelClient.MODULES == null) {
         return null;
      }

      for (Module m : BagelClient.MODULES.getModules()) {
         if (m instanceof ThemePresetModule && m.isEnabled()) {
            return (ThemePresetModule)m;
         }
      }

      return null;
   }

   public static void activatePresetById(String id) {
      if (BagelClient.MODULES != null && id != null) {
         for (Module m : BagelClient.MODULES.getModules()) {
            if (m instanceof ThemePresetModule tpm && tpm.preset.id.equals(id)) {
               tpm.setEnabled(true);
               return;
            }
         }
      }
   }

   public static void normalizeActivePreset() {
      if (BagelClient.MODULES != null) {
         ThemePresetModule active = null;

         for (Module m : BagelClient.MODULES.getModules()) {
            if (m instanceof ThemePresetModule tpm && tpm.isEnabled()) {
               if (active == null) {
                  active = tpm;
               } else {
                  tpm.setEnabledSilently(false);
               }
            }
         }

         if (active == null) {
            activatePresetById("bagel");
         } else {
            active.applyTheme();
         }
      }
   }
}
