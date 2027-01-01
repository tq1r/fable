package dev.fable.client.module;

import dev.fable.client.FableClient;
import dev.fable.client.event.KeyEventListener;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.settings.KeybindSetting;
import dev.fable.client.modules.client.FontModule;
import dev.fable.client.modules.client.SoundModule;
import dev.fable.client.modules.client.ThemeCustomColorsModule;
import dev.fable.client.modules.client.ThemePresetModule;
import dev.fable.client.modules.hud.ActiveModules;
import dev.fable.client.modules.hud.ArmorHUD;
import dev.fable.client.modules.hud.CoordLog;
import dev.fable.client.modules.hud.CoordSnapper;
import dev.fable.client.modules.hud.Coordinates;
import dev.fable.client.modules.hud.DeathCounter;
import dev.fable.client.modules.hud.PingHud;
import dev.fable.client.modules.hud.Radar;
import dev.fable.client.modules.hud.RegionMap;
import dev.fable.client.modules.hud.RenderDistanceIndicator;
import dev.fable.client.modules.hud.SpotifyHud;
import dev.fable.client.modules.hud.StaffWatch;
import dev.fable.client.modules.hud.StreamerBlocks;
import dev.fable.client.modules.hud.TotemCounter;
import dev.fable.client.modules.hud.Watermark;
import dev.fable.client.modules.render.AntiBlind;
import dev.fable.client.modules.render.BaseFinder;
import dev.fable.client.modules.render.BlockOutline;
import dev.fable.client.modules.render.Bypass;
import dev.fable.client.modules.render.Chams;
import dev.fable.client.modules.render.ChunkBorders;
import dev.fable.client.modules.render.ChunkInspector;
import dev.fable.client.modules.render.Crosshair;
import dev.fable.client.modules.render.CustomSky;
import dev.fable.client.modules.render.Freecam;
import dev.fable.client.modules.render.Fullbright;
import dev.fable.client.modules.render.GeodeChecker;
import dev.fable.client.modules.render.HealthTags;
import dev.fable.client.modules.render.HiveFinder;
import dev.fable.client.modules.render.ItemESP;
import dev.fable.client.modules.render.LightFinder;
import dev.fable.client.modules.render.MobESP;
import dev.fable.client.modules.render.MotionBlur;
import dev.fable.client.modules.render.NameHider;
import dev.fable.client.modules.render.NameProtect;
import dev.fable.client.modules.render.Nametags;
import dev.fable.client.modules.render.NoArmor;
import dev.fable.client.modules.render.NoBossBar;
import dev.fable.client.modules.render.NoFireOverlay;
import dev.fable.client.modules.render.NoFog;
import dev.fable.client.modules.render.NoGlint;
import dev.fable.client.modules.render.NoHurtCam;
import dev.fable.client.modules.render.NoParticles;
import dev.fable.client.modules.render.NoVignette;
import dev.fable.client.modules.render.NoWeather;
import dev.fable.client.modules.render.PlayerESP;
import dev.fable.client.modules.render.SearchBlocks;
import dev.fable.client.modules.render.SpawnerNametags;
import dev.fable.client.modules.render.StorageESP;
import dev.fable.client.modules.render.SuspiciousChunks;
import dev.fable.client.modules.render.SwingSpeed;
import dev.fable.client.modules.render.TrailBreadcrumbs;
import dev.fable.client.modules.render.Trajectories;
import dev.fable.client.modules.render.Waypoints;
import dev.fable.client.modules.render.Zoom;
import dev.fable.client.theme.Theme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
   private final List<Module> modules = new ArrayList<>();

   public void registerModules() {
      this.register(new Fullbright());
      this.register(new PlayerESP());
      this.register(new MobESP());
      this.register(new Nametags());
      this.register(new StorageESP());
      this.register(new Chams());
      this.register(new NoWeather());
      this.register(new CustomSky());
      this.register(new ItemESP());
      this.register(new NoFog());
      this.register(new Zoom());
      this.register(new Trajectories());
      this.register(new Crosshair());
      this.register(new BlockOutline());
      this.register(new Waypoints());
      this.register(new AntiBlind());
      this.register(new NoBossBar());
      this.register(new NoFireOverlay());
      this.register(new SearchBlocks());
      this.register(new TrailBreadcrumbs());
      this.register(new Freecam());
      this.register(new SuspiciousChunks());
      this.register(new BaseFinder());
      this.register(new Bypass());
      this.register(new LightFinder());
      this.register(new GeodeChecker());
      this.register(new ChunkInspector());
      this.register(new HiveFinder());
      this.register(new SpawnerNametags());
      this.register(new Watermark());
      this.register(new ActiveModules());
      this.register(new Coordinates());
      this.register(new PingHud());
      this.register(new CoordLog());
      this.register(new RenderDistanceIndicator());
      this.register(new NoHurtCam());
      this.register(new NoVignette());
      this.register(new ChunkBorders());
      this.register(new HealthTags());
      this.register(new TotemCounter());
      this.register(new NameProtect());
      this.register(new NameHider());
      this.register(new SwingSpeed());
      this.register(new NoGlint());
      this.register(new NoParticles());
      this.register(new NoArmor());
      this.register(new ArmorHUD());
      this.register(new DeathCounter());
      this.register(new StreamerBlocks());
      this.register(new Radar());
      this.register(new StaffWatch());
      this.register(new MotionBlur());
      this.register(new SpotifyHud());
      this.register(new RegionMap());
      this.register(new CoordSnapper());
      this.register(new ThemeCustomColorsModule());

      for (Theme theme : Theme.presets()) {
         this.register(new ThemePresetModule(theme));
      }

      this.register(new SoundModule());
      this.register(new FontModule());
      ThemePresetModule.activatePresetById("fable");
      FableClient.EVENTS.add(KeyEventListener.class, this::onKeyPress);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onKeyPress(KeyEventListener.KeyPressEvent event) {
      if (HudEditor.isEditMode()
         && event.action == 1
         && (event.key == 262 || event.key == 263 || event.key == 264 || event.key == 265)
         && HudEditor.onKeyPressed(event.key, event.action)) {
         event.setCancelled();
      } else if (HudEditor.isEditMode() && event.key == 256 && event.action == 1) {
         event.setCancelled();
         HudEditor.toggleEditMode();
      } else {
         if (!FableClient.isGuiOpen() || !FableClient.CLICK_GUI.isBinding()) {
            if (event.key == FableClient.getGuiKey()) {
               event.setCancelled();
               if (event.action == 1) {
                  if (FableClient.isGuiOpen()) {
                     FableClient.closeGui();
                  } else {
                     FableClient.openGui();
                  }
               }
            } else if (event.key == FableClient.getHudEditKey() && event.action == 1) {
               event.setCancelled();
               HudEditor.toggleEditMode();
            } else if (!FableClient.isGuiOpen()) {
               if (event.key == FableClient.getHudEditKey() || event.key == -1) {
                  event.setCancelled();
                  return;
               }

               if (event.action != 1) {
                  if (event.action == 0) {
                     for (Module module : new ArrayList<>(this.modules)) {
                        if (module.getKeybind() == event.key) {
                           try {
                              module.onKeyUp();
                           } catch (Exception e) {
                              FableClient.LOGGER.error("[Fable] Keybind error: {} key={}", new Object[]{module.getName(), event.key, e});
                           }
                        }
                     }
                  }

                  return;
               }

               for (Module module : new ArrayList<>(this.modules)) {
                  if (module.getKeybind() == event.key) {
                     try {
                        module.onKeyDown();
                     } catch (Exception e) {
                        FableClient.LOGGER.error("[Fable] Keybind error: {} key={}", new Object[]{module.getName(), event.key, e});
                     }
                  }
               }
            }
         }
      }
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      for (Module module : this.modules) {
         module.getHudAnimation().update(0.05);
      }
   }

   private void register(Module module) {
      module.addSetting(new KeybindSetting(module));
      this.modules.add(module);
   }

   public List<Module> getModules() {
      return Collections.unmodifiableList(this.modules);
   }

   public List<Module> getModulesByCategory(Category category) {
      ArrayList<Module> filtered = new ArrayList<>();

      for (Module module : this.modules) {
         if (module.getCategory() == category) {
            filtered.add(module);
         }
      }

      return filtered;
   }

   public Module getByName(String name) {
      for (Module module : this.modules) {
         if (module.getName().equalsIgnoreCase(name)) {
            return module;
         }
      }

      return null;
   }

   public boolean isNull() {
      return false;
   }
}
