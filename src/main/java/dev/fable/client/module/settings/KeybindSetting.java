package dev.fable.client.module.settings;

import dev.fable.client.module.Module;

public final class KeybindSetting extends Setting {
   private final Module module;

   public KeybindSetting(Module module) {
      super("Keybind", "Left-click to rebind, right-click to clear.");
      this.module = module;
   }

   public Module getModule() {
      return this.module;
   }

   @Override
   public String save() {
      return "";
   }

   @Override
   public void load(String value) {
   }
}
