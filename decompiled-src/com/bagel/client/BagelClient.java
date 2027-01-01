package com.bagel.client;

import com.bagel.client.event.EventManager;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.gui.ChangelogScreen;
import com.bagel.client.gui.ClickGui;
import com.bagel.client.gui.ClickGuiScreen;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.license.LicenseManager;
import com.bagel.client.module.ModuleManager;
import com.bagel.client.modules.hud.HudLayout;
import com.bagel.client.modules.render.MotionBlur;
import com.bagel.client.render.MotionBlurRenderer;
import com.bagel.client.security.JarIntegrity;
import com.bagel.client.security.SessionManager;
import com.bagel.client.security.UpdateChecker;
import com.bagel.client.toast.ToastManager;
import com.bagel.client.util.Config;
import com.bagel.client.util.FpsCounter;
import com.bagel.client.util.SpotifyService;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Date;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AfterEntities;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BagelClient implements ClientModInitializer {
   public static final String NAME = "Bagel";
   public static final String VERSION = "1.0.0";
   public static final Logger LOGGER = LoggerFactory.getLogger("bagel-client");
   public static final MinecraftClient MC = MinecraftClient.method_1551();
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
            FileWriter fw = new FileWriter("bagel-crash.txt");
            fw.write("=== Bagel Client Crash Dump ===\n");
            fw.write("Version: 1.0.0\n");
            fw.write("Time: " + new Date() + "\n");
            fw.write("MC: 1.21\n");
            fw.write("\n=== Stack Trace ===\n");
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            fw.write(sw.toString());
            fw.close();
         } catch (Throwable var4) {
         }

         LOGGER.error("Bagel Client failed to initialize", var5);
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
            if (MC.field_1755 == null) {
               if (MC.field_1724 != null && MC.field_1687 != null) {
                  if (MC.method_1522() != null) {
                     int w = MC.method_22683().method_4489();
                     int h = MC.method_22683().method_4506();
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
         if (MC.field_1724 != null && MC.field_1687 != null) {
            float tickDelta = MC.method_60646().method_60637(true);
            new WorldRenderListener.WorldRenderEvent(context.matrixStack(), tickDelta).fire(EVENTS);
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

      UpdateChecker.tick("1.21");
      if (firstLaunch && MC.field_1724 != null && MC.field_1687 != null) {
         firstLaunch = false;
         CONFIG.setSeenWelcome();
         CONFIG.setSeenVersion("1.0.0");
         String var2 = LICENSE.getState() == LicenseManager.LicenseState.VALID ? "License: active" : "License: check button on title screen";
      }

      if (!changelogShown && !firstLaunch && CONFIG.hasNewChangelog() && MC.field_1724 != null && MC.field_1687 != null && MC.field_1755 == null) {
         changelogShown = true;
         MC.method_1507(new ChangelogScreen("1.0.0"));
      }
   }

   public static void openGui() {
      MC.method_1507(CLICK_GUI.createScreen());
   }

   public static void closeGui() {
      if (MC.field_1755 instanceof ClickGuiScreen) {
         CLICK_GUI.requestClose();
      }
   }

   public static void closeGuiInstantly() {
      if (isGuiOpen()) {
         MC.method_1507(null);
      }
   }

   public static boolean isGuiOpen() {
      return MC.field_1755 instanceof ClickGuiScreen;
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
      return MC.field_1705 != null && MC.field_1705.method_53531().method_53536();
   }
}
