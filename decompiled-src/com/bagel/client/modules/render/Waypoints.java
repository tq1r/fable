package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.KeyEventListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.RenderUtils;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_243;
import net.minecraft.class_4184;

public final class Waypoints extends Module {
   private final SliderSetting range = new SliderSetting("Range", "How far to render waypoints.", 256.0, 32.0, 1024.0, 16.0, " blocks");
   private static final List<Waypoints.Waypoint> waypoints = new ArrayList<>();
   private int waypointCounter = 1;
   private static final Path WAYPOINT_FILE = Paths.get("bagel-waypoints.json");

   public Waypoints() {
      super("Waypoints", "Renders floating text at saved coordinates. Press key to save current position.", Category.WORLD);
      this.addSetting(this.range);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      BagelClient.EVENTS.add(KeyEventListener.class, this::onKeyPress);
      this.setDefaultKeybind(311);
      this.loadWaypoints();
   }

   @Override
   public void onKeyDown() {
      if (BagelClient.MC.field_1724 != null) {
         int x = BagelClient.MC.field_1724.method_31477();
         int y = BagelClient.MC.field_1724.method_31478();
         int z = BagelClient.MC.field_1724.method_31479();
         String name = "WP" + this.waypointCounter++;
         waypoints.add(new Waypoints.Waypoint(name, x, y, z));
         this.saveWaypoints();
      }
   }

   private void onKeyPress(KeyEventListener.KeyPressEvent event) {
   }

   public static void addWaypoint(String name, int x, int y, int z) {
      waypoints.add(new Waypoints.Waypoint(name, x, y, z));
      saveWaypointsStatic();
   }

   public static void clearWaypoints() {
      waypoints.clear();
      saveWaypointsStatic();
   }

   public static List<Waypoints.Waypoint> getWaypoints() {
      return new ArrayList<>(waypoints);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         class_4184 camera = BagelClient.MC.field_1773.method_19418();
         class_243 camPos = new class_243(
            BagelClient.MC.field_1724.method_23317(), BagelClient.MC.field_1724.method_23320(), BagelClient.MC.field_1724.method_23321()
         );
         double maxDistSq = this.range.getValue() * this.range.getValue();

         for (Waypoints.Waypoint wp : waypoints) {
            double dx = wp.x - camPos.field_1352;
            double dy = wp.y - camPos.field_1351;
            double dz = wp.z - camPos.field_1350;
            if (!(dx * dx + dy * dy + dz * dz > maxDistSq)) {
               RenderUtils.drawWorldLabel(event.matrices, wp.x, wp.z, wp.y, wp.name + " (" + (int)dx + ", " + (int)dy + ", " + (int)dz + ")", -5723984);
            }
         }
      }
   }

   private void loadWaypoints() {
      if (Files.exists(WAYPOINT_FILE)) {
         try {
            String json = Files.readString(WAYPOINT_FILE);
            JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
            waypoints.clear();
            int maxNum = 0;

            for (JsonElement elem : arr) {
               try {
                  JsonObject obj = elem.getAsJsonObject();
                  String name = obj.has("name") ? obj.get("name").getAsString() : "WP";
                  int x = obj.get("x").getAsInt();
                  int y = obj.get("y").getAsInt();
                  int z = obj.get("z").getAsInt();
                  waypoints.add(new Waypoints.Waypoint(name, x, y, z));
                  if (name.startsWith("WP")) {
                     try {
                        int num = Integer.parseInt(name.substring(2));
                        if (num > maxNum) {
                           maxNum = num;
                        }
                     } catch (NumberFormatException var12) {
                     }
                  }
               } catch (Exception e) {
                  BagelClient.LOGGER.warn("[Waypoints] Skipped malformed waypoint: {}", e.getMessage());
               }
            }

            this.waypointCounter = maxNum + 1;
            BagelClient.LOGGER.info("[Waypoints] Loaded {} waypoints from {}", waypoints.size(), WAYPOINT_FILE.toAbsolutePath());
         } catch (Exception e) {
            BagelClient.LOGGER.warn("[Waypoints] Failed to load waypoints: {}", e.getMessage());
         }
      }
   }

   private void saveWaypoints() {
      saveWaypointsStatic();
   }

   private static void saveWaypointsStatic() {
      try {
         JsonArray arr = new JsonArray();

         for (Waypoints.Waypoint wp : waypoints) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", wp.name);
            obj.addProperty("x", wp.x);
            obj.addProperty("y", wp.y);
            obj.addProperty("z", wp.z);
            arr.add(obj);
         }

         Files.writeString(WAYPOINT_FILE, arr.toString());
      } catch (IOException e) {
         BagelClient.LOGGER.warn("[Waypoints] Failed to save waypoints: {}", e.getMessage());
      }
   }

   public static class Waypoint {
      public final String name;
      public final int x;
      public final int y;
      public final int z;

      public Waypoint(String name, int x, int y, int z) {
         this.name = name;
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }
}
