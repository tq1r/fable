package com.bagel.client.module;

import com.bagel.client.BagelClient;
import com.bagel.client.event.KeyEventListener;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.KeybindSetting;
import com.bagel.client.modules.client.FontModule;
import com.bagel.client.modules.client.SoundModule;
import com.bagel.client.modules.client.ThemeCustomColorsModule;
import com.bagel.client.modules.client.ThemePresetModule;
import com.bagel.client.modules.hud.ActiveModules;
import com.bagel.client.modules.hud.ArmorHUD;
import com.bagel.client.modules.hud.CoordLog;
import com.bagel.client.modules.hud.CoordSnapper;
import com.bagel.client.modules.hud.Coordinates;
import com.bagel.client.modules.hud.DeathCounter;
import com.bagel.client.modules.hud.PingHud;
import com.bagel.client.modules.hud.Radar;
import com.bagel.client.modules.hud.RegionMap;
import com.bagel.client.modules.hud.RenderDistanceIndicator;
import com.bagel.client.modules.hud.SpotifyHud;
import com.bagel.client.modules.hud.StaffWatch;
import com.bagel.client.modules.hud.StreamerBlocks;
import com.bagel.client.modules.hud.TotemCounter;
import com.bagel.client.modules.hud.Watermark;
import com.bagel.client.modules.render.AntiBlind;
import com.bagel.client.modules.render.BaseFinder;
import com.bagel.client.modules.render.BlockOutline;
import com.bagel.client.modules.render.Bypass;
import com.bagel.client.modules.render.Chams;
import com.bagel.client.modules.render.ChunkBorders;
import com.bagel.client.modules.render.ChunkInspector;
import com.bagel.client.modules.render.Crosshair;
import com.bagel.client.modules.render.CustomSky;
import com.bagel.client.modules.render.Freecam;
import com.bagel.client.modules.render.Fullbright;
import com.bagel.client.modules.render.GeodeChecker;
import com.bagel.client.modules.render.HealthTags;
import com.bagel.client.modules.render.HiveFinder;
import com.bagel.client.modules.render.ItemESP;
import com.bagel.client.modules.render.LightFinder;
import com.bagel.client.modules.render.MobESP;
import com.bagel.client.modules.render.MotionBlur;
import com.bagel.client.modules.render.NameHider;
import com.bagel.client.modules.render.NameProtect;
import com.bagel.client.modules.render.Nametags;
import com.bagel.client.modules.render.NoArmor;
import com.bagel.client.modules.render.NoBossBar;
import com.bagel.client.modules.render.NoFireOverlay;
import com.bagel.client.modules.render.NoFog;
import com.bagel.client.modules.render.NoGlint;
import com.bagel.client.modules.render.NoHurtCam;
import com.bagel.client.modules.render.NoParticles;
import com.bagel.client.modules.render.NoVignette;
import com.bagel.client.modules.render.NoWeather;
import com.bagel.client.modules.render.PlayerESP;
import com.bagel.client.modules.render.SearchBlocks;
import com.bagel.client.modules.render.SpawnerNametags;
import com.bagel.client.modules.render.StorageESP;
import com.bagel.client.modules.render.SuspiciousChunks;
import com.bagel.client.modules.render.SwingSpeed;
import com.bagel.client.modules.render.TrailBreadcrumbs;
import com.bagel.client.modules.render.Trajectories;
import com.bagel.client.modules.render.Waypoints;
import com.bagel.client.modules.render.Zoom;
import com.bagel.client.theme.Theme;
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
      ThemePresetModule.activatePresetById("bagel");
      BagelClient.EVENTS.add(KeyEventListener.class, this::onKeyPress);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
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
         if (!BagelClient.isGuiOpen() || !BagelClient.CLICK_GUI.isBinding()) {
            if (event.key == BagelClient.getGuiKey()) {
               event.setCancelled();
               if (event.action == 1) {
                  if (BagelClient.isGuiOpen()) {
                     BagelClient.closeGui();
                  } else {
                     BagelClient.openGui();
                  }
               }
            } else if (event.key == BagelClient.getHudEditKey() && event.action == 1) {
               event.setCancelled();
               HudEditor.toggleEditMode();
            } else if (!BagelClient.isGuiOpen()) {
               if (event.key == BagelClient.getHudEditKey() || event.key == -1) {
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
                              BagelClient.LOGGER.error("[Bagel] Keybind error: {} key={}", new Object[]{module.getName(), event.key, e});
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
                        BagelClient.LOGGER.error("[Bagel] Keybind error: {} key={}", new Object[]{module.getName(), event.key, e});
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
