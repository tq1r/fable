package com.bagel.client.util;

import com.bagel.client.BagelClient;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.Module;
import com.bagel.client.module.ModuleManager;
import com.bagel.client.module.settings.KeybindSetting;
import com.bagel.client.module.settings.Setting;
import com.bagel.client.modules.client.ThemeCustomColorsModule;
import com.bagel.client.modules.client.ThemePresetModule;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
   private static final Path CONFIG_DIR = Path.of("config");
   private static final Path CONFIG_FILE = Path.of("config", "bagel-client.json");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private boolean seenWelcome;
   private String seenVersion = "";
   private boolean saveQueued;

   public synchronized boolean hasSeenWelcome() {
      return this.seenWelcome;
   }

   public synchronized void setSeenWelcome() {
      this.seenWelcome = true;
      this.scheduleSave();
   }

   public synchronized String getSeenVersion() {
      return this.seenVersion;
   }

   public synchronized void setSeenVersion(String version) {
      this.seenVersion = version;
      this.scheduleSave();
   }

   public synchronized boolean hasNewChangelog() {
      return !"1.0.0".equals(this.seenVersion);
   }

   public void scheduleSave() {
      this.saveQueued = true;
   }

   public synchronized void tick() {
      if (this.saveQueued) {
         this.saveQueued = false;
         this.save();
      }
   }

   public synchronized void save() {
      try {
         if (Files.notExists(CONFIG_DIR)) {
            Files.createDirectories(CONFIG_DIR);
         }

         JsonObject root = new JsonObject();
         root.addProperty("version", "1.0.0");
         root.addProperty("welcome", this.seenWelcome);
         root.addProperty("seen_version", this.seenVersion);
         JsonArray modulesArray = new JsonArray();

         for (Module module : BagelClient.MODULES.getModules()) {
            JsonObject moduleJson = new JsonObject();
            moduleJson.addProperty("name", module.getName());
            moduleJson.addProperty("enabled", module.isEnabled());
            moduleJson.addProperty("keybind", module.getKeybind());
            moduleJson.addProperty("favorite", module.isFavorite());
            if (!module.getSettings().isEmpty()) {
               JsonObject settingsJson = new JsonObject();

               for (Setting setting : module.getSettings()) {
                  if (!(setting instanceof KeybindSetting)) {
                     settingsJson.addProperty(setting.getName(), setting.save());
                  }
               }

               moduleJson.add("settings", settingsJson);
            }

            modulesArray.add(moduleJson);
         }

         root.add("modules", modulesArray);
         root.add("hud_positions", HudEditor.savePositions());
         JsonObject guiJson = new JsonObject();
         BagelClient.CLICK_GUI.save(guiJson);
         root.add("gui", guiJson);
         root.add("theme", new JsonObject());
         Files.writeString(CONFIG_FILE, GSON.toJson(root), StandardCharsets.UTF_8);
      } catch (IOException var9) {
         BagelClient.LOGGER.error("Failed to save config", var9);
      }
   }

   public synchronized void load() {
      try {
         if (Files.notExists(CONFIG_FILE)) {
            return;
         }

         JsonObject root = JsonParser.parseString(Files.readString(CONFIG_FILE, StandardCharsets.UTF_8)).getAsJsonObject();
         this.seenWelcome = root.has("welcome") && root.get("welcome").getAsBoolean();
         boolean bl = this.seenWelcome;
         String string = this.seenVersion = root.has("seen_version") ? root.get("seen_version").getAsString() : "";
         if (!root.has("modules")) {
            return;
         }

         for (JsonElement element : root.getAsJsonArray("modules")) {
            JsonObject moduleJson = element.getAsJsonObject();
            Module module = BagelClient.MODULES.getByName(moduleJson.get("name").getAsString());
            if (module != null) {
               if (moduleJson.has("enabled")) {
                  module.setEnabledSilently(moduleJson.get("enabled").getAsBoolean());
               }

               int savedKeybind;
               if (moduleJson.has("keybind") && (savedKeybind = moduleJson.get("keybind").getAsInt()) != -1) {
                  if (savedKeybind == 296) {
                     BagelClient.LOGGER.warn("[Config] Migrating keybind F8 (296) → unbound for module '{}'", module.getName());
                     module.setKeybind(-1);
                  } else {
                     module.setKeybind(savedKeybind);
                  }
               }

               if (moduleJson.has("settings")) {
                  JsonObject settingsJson = moduleJson.getAsJsonObject("settings");

                  for (Setting setting : module.getSettings()) {
                     if (!(setting instanceof KeybindSetting) && settingsJson.has(setting.getName())) {
                        setting.load(settingsJson.get(setting.getName()).getAsString());
                     }
                  }
               }
            }
         }

         if (root.has("hud_edit_key")) {
            BagelClient.setHudEditKey(root.get("hud_edit_key").getAsInt());
         }

         if (root.has("gui")) {
            BagelClient.CLICK_GUI.load(root.getAsJsonObject("gui"));
         }

         if (root.has("hud_positions")) {
            HudEditor.loadPositions(root.getAsJsonObject("hud_positions"));
         }

         ThemePresetModule.normalizeActivePreset();
         Module customColors = BagelClient.MODULES.getByName("Custom Colors");
         if (customColors instanceof ThemeCustomColorsModule) {
            ((ThemeCustomColorsModule)customColors).applyOverrides();
         }
      } catch (Exception var11) {
         BagelClient.LOGGER.error("Failed to load config", var11);
      }
   }

   public ModuleManager getModuleManager() {
      return BagelClient.MODULES;
   }
}
