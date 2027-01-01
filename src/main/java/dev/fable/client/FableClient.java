package dev.fable.client;

import dev.fable.client.event.EventManager;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.gui.ChangelogScreen;
import dev.fable.client.gui.ClickGui;
import dev.fable.client.gui.ClickGuiScreen;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.license.LicenseManager;
import dev.fable.client.module.ModuleManager;
import dev.fable.client.modules.hud.HudLayout;
import dev.fable.client.modules.render.MotionBlur;
import dev.fable.client.render.MotionBlurRenderer;
import dev.fable.client.security.JarIntegrity;
import dev.fable.client.security.SessionManager;
import dev.fable.client.security.UpdateChecker;
import dev.fable.client.toast.ToastManager;
import dev.fable.client.util.Config;
import dev.fable.client.util.FpsCounter;
import dev.fable.client.util.SpotifyService;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Date;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AfterEntities;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FableClient implements ClientModInitializer {
   public static final String NAME = "Fable";
   public static final String VERSION = "1.0.0";
   public static final Logger LOGGER = LoggerFactory.getLogger("fable-client");
   public static final MinecraftClient MC = MinecraftClient.getInstance();
   public static final long STARTUP_MS = System.currentTimeMillis();
   public static int hudEditKey = 296;
   public static final int HUD_EDIT_KEY = 296;
   public static EventManager EVENTS;
   public static ModuleManager MODULES;
   public static ToastManager TOASTS;
   public static ClickGui CLICK_GUI;
   public static Config CONFIG;
   public static FpsCounter FPS;
   public static LicenseManager LICENSE;
   private static boolean firstLaunch;
   private static boolean changelogShown;

   public void onInitializeClient() {
      try {
         this.doInit();
      } catch (Throwable var5) {
         Throwable t = var5;

         try {
            FileWriter fw = new FileWriter("fable-crash.txt");
            fw.write("=== Fable Client Crash Dump ===\n");
            fw.write("Version: 1.0.0\n");
            fw.write("Time: " + new Date() + "\n");
            fw.write("MC: 1.21.11\n");
            fw.write("\n=== Stack Trace ===\n");
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            fw.write(sw.toString());
            fw.close();
         } catch (Throwable var4) {
         }

         LOGGER.error("Fable Client failed to initialize", var5);
      }
   }

   private void doInit() {
      EVENTS = new EventManager();
      EVENTS.add(GuiRenderListener.class, event -> HudEditor.startFrame());
      CONFIG = new Config();
      TOASTS = new ToastManager();
      FPS = new FpsCounter();
      MODULES = new ModuleManager();
      MODULES.registerModules();
      CLICK_GUI = new ClickGui();
      LICENSE = LicenseManager.get();
      LICENSE.init();
      SessionManager.init();
      JarIntegrity.getJarHash();
      CONFIG.load();
      ClickGui.reloadTheme();
      EVENTS.add(GuiRenderListener.class, event -> {
         TOASTS.render(event.context);
         HudEditor.renderEditOverlay(event.context);
         HudLayout.endFrame();
      });
      EVENTS.add(GuiRenderListener.class, event -> {
         MotionBlur module = (MotionBlur)MODULES.getByName("MotionBlur");
         if (module != null && module.isEnabled()) {
            if (MC.currentScreen == null) {
               if (MC.player != null && MC.world != null) {
                  if (MC.getFramebuffer() != null) {
                     int w = MC.getWindow().getFramebufferWidth();
                     int h = MC.getWindow().getFramebufferHeight();
                     if (w > 0 && h > 0) {
                        MotionBlurRenderer.render();
                     }
                  }
               }
            }
         }
      });
      SpotifyService.get().start();
      firstLaunch = !CONFIG.hasSeenWelcome();
      EVENTS.add(UpdateListener.class, this::onTick);
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> {
         if (MC.player != null && MC.world != null) {
            float tickDelta = MC.getRenderTickCounter().getTickProgress(true);
            new WorldRenderListener.WorldRenderEvent(context.matrices(), tickDelta).fire(EVENTS);
         }
      });
   }

   private void onTick(UpdateListener.UpdateEvent event) {
      FPS.tick();
      TOASTS.update();
      CONFIG.tick();
      if (LICENSE != null) {
         LICENSE.tickSession();
      }

      if (!LicenseManager.PERSONAL_MODE) {
         UpdateChecker.tick("1.21.11");
      }

      if (firstLaunch && MC.player != null && MC.world != null) {
         firstLaunch = false;
         CONFIG.setSeenWelcome();
         CONFIG.setSeenVersion("1.0.0");
         String var2 = LICENSE.getState() == LicenseManager.LicenseState.VALID ? "License: active" : "License: check button on title screen";
      }

      if (!changelogShown && !firstLaunch && CONFIG.hasNewChangelog() && MC.player != null && MC.world != null && MC.currentScreen == null) {
         changelogShown = true;
         MC.setScreen(new ChangelogScreen("1.0.0"));
      }
   }

   public static void openGui() {
      MC.setScreen(CLICK_GUI.createScreen());
   }

   public static void closeGui() {
      if (MC.currentScreen instanceof ClickGuiScreen) {
         CLICK_GUI.requestClose();
      }
   }

   public static void closeGuiInstantly() {
      if (isGuiOpen()) {
         MC.setScreen(null);
      }
   }

   public static boolean isGuiOpen() {
      return MC.currentScreen instanceof ClickGuiScreen;
   }

   public static int getGuiKey() {
      return 344;
   }

   public static int getHudEditKey() {
      return hudEditKey;
   }

   public static void setHudEditKey(int key) {
      hudEditKey = key;
   }

   public static boolean isDebugHudOpen() {
      return MC.inGameHud != null && MC.inGameHud.getDebugHud().shouldShowDebugHud();
   }
}
