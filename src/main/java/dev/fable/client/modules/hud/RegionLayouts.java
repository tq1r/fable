package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RegionLayouts {
   public static final Path REGION_MAP_FILE = Path.of("fable-regionmaps.json");
   private static final List<RegionLayouts.RegionLayout> registered = new ArrayList<>();

   RegionLayouts() {
   }

   public static List<RegionLayouts.RegionLayout> all() {
      return Collections.unmodifiableList(registered);
   }

   public static RegionLayouts.RegionLayout match(String serverPattern) {
      if (serverPattern != null && !serverPattern.isEmpty()) {
         String lower = serverPattern.toLowerCase();
         RegionLayouts.RegionLayout best = null;
         int bestLen = 0;

         for (RegionLayouts.RegionLayout layout : registered) {
            if (layout.serverPattern != null
               && !layout.serverPattern.isEmpty()
               && lower.contains(layout.serverPattern)
               && layout.serverPattern.length() > bestLen) {
               best = layout;
               bestLen = layout.serverPattern.length();
            }
         }

         return best;
      } else {
         return null;
      }
   }

   public static RegionLayouts.RegionLayout current() {
      if (FableClient.MC == null) {
         return null;
      }

      try {
         if (FableClient.MC.getCurrentServerEntry() != null && FableClient.MC.getCurrentServerEntry().address != null) {
            return match(FableClient.MC.getCurrentServerEntry().address);
         }
      } catch (Exception var1) {
      }

      return null;
   }

   public static void registerBuiltinsAndLoadCustom() {
      registered.clear();
      registered.add(donutSmp());
      loadCustom();
   }

   private static void loadCustom() {
      if (Files.exists(REGION_MAP_FILE)) {
         try {
            String json = Files.readString(REGION_MAP_FILE);

            for (JsonElement elem : JsonParser.parseString(json).getAsJsonArray()) {
               try {
                  JsonObject obj = elem.getAsJsonObject();
                  String id = obj.has("id") ? obj.get("id").getAsString() : "custom";
                  String displayName = obj.has("displayName") ? obj.get("displayName").getAsString() : "Custom";
                  String serverPattern = obj.has("serverPattern") ? obj.get("serverPattern").getAsString() : "";
                  int mapSize = obj.has("mapSize") ? obj.get("mapSize").getAsInt() : 9;
                  double regionSize = obj.has("regionSize") ? obj.get("regionSize").getAsDouble() : 50000.0;
                  double mapOffset = obj.has("mapOffset") ? obj.get("mapOffset").getAsDouble() : 225000.0;
                  JsonArray types = obj.getAsJsonArray("types");
                  String[] typeNames = new String[types.size()];
                  int[] typeColors = new int[types.size()];

                  for (int i = 0; i < types.size(); i++) {
                     JsonObject t = types.get(i).getAsJsonObject();
                     typeNames[i] = t.has("name") ? t.get("name").getAsString() : "T" + i;
                     typeColors[i] = t.has("color") ? t.get("color").getAsInt() : -1;
                  }

                  JsonArray grid = obj.getAsJsonArray("layout");
                  int[][] layout = new int[grid.size()][];

                  for (int r = 0; r < grid.size(); r++) {
                     JsonArray row = grid.get(r).getAsJsonArray();
                     layout[r] = new int[row.size()];

                     for (int c = 0; c < row.size(); c++) {
                        layout[r][c] = row.get(c).getAsInt();
                     }
                  }

                  registered.add(new RegionLayouts.RegionLayout(id, displayName, serverPattern, typeNames, typeColors, mapSize, regionSize, mapOffset, layout));
               } catch (Exception ex) {
                  FableClient.LOGGER.warn("[RegionLayouts] Skipped malformed custom layout: {}", ex.getMessage());
               }
            }

            FableClient.LOGGER.info("[RegionLayouts] Loaded {} custom layouts from {}", registered.size() - 1, REGION_MAP_FILE);
         } catch (Exception e) {
            FableClient.LOGGER.warn("[RegionLayouts] Failed to load custom layouts: {}", e.getMessage());
         }
      }
   }

   private static RegionLayouts.RegionLayout donutSmp() {
      String[] typeNames = new String[]{"EU-C", "EU-W", "NA-E", "NA-W", "Asia", "Oce"};
      int[] typeColors = new int[]{10473059, 42595, 5221866, 3108538, 16106050, 16549891};
      int[][] layout = new int[][]{
         {3, 3, 2, 2, 1, 1, 1, 1, 1},
         {3, 3, 2, 2, 1, 0, 0, 0, 1},
         {3, 3, 2, 2, 0, 0, 0, 0, 1},
         {3, 3, 2, 2, 0, 0, 0, 0, 1},
         {3, 3, 2, 2, 0, 0, 0, 0, 1},
         {3, 3, 2, 2, 0, 4, 4, 4, 4},
         {3, 3, 2, 2, 0, 4, 4, 4, 4},
         {5, 5, 2, 2, 0, 4, 4, 4, 4},
         {5, 5, 5, 5, 0, 4, 4, 4, 4}
      };
      return new RegionLayouts.RegionLayout("donutsmp", "DonutSMP", "donutsmp", typeNames, typeColors, 9, 50000.0, 225000.0, layout);
   }

   static {
      registerBuiltinsAndLoadCustom();
   }

   public static final class RegionLayout {
      public final String id;
      public final String displayName;
      public final String serverPattern;
      public final String[] typeNames;
      public final int[] typeColors;
      public final int mapSize;
      public final double regionSize;
      public final double mapOffset;
      public final int[][] layout;

      public RegionLayout(
         String id,
         String displayName,
         String serverPattern,
         String[] typeNames,
         int[] typeColors,
         int mapSize,
         double regionSize,
         double mapOffset,
         int[][] layout
      ) {
         this.id = id;
         this.displayName = displayName;
         this.serverPattern = serverPattern;
         this.typeNames = typeNames;
         this.typeColors = typeColors;
         this.mapSize = mapSize;
         this.regionSize = regionSize;
         this.mapOffset = mapOffset;
         this.layout = layout;
      }

      public int cellTypeAt(double worldX, double worldZ) {
         int cx = (int)Math.floor((worldX + this.mapOffset) / this.regionSize);
         int cz = (int)Math.floor((worldZ + this.mapOffset) / this.regionSize);
         return cx >= 0 && cz >= 0 && cz < this.layout.length && cx < this.layout[cz].length ? this.layout[cz][cx] : -1;
      }

      public int cellIndexX(double worldX) {
         return (int)Math.floor((worldX + this.mapOffset) / this.regionSize);
      }

      public int cellIndexZ(double worldZ) {
         return (int)Math.floor((worldZ + this.mapOffset) / this.regionSize);
      }

      public int cellOriginX(int cellX) {
         return (int)(this.mapOffset * -1.0 + cellX * this.regionSize);
      }

      public int cellOriginZ(int cellZ) {
         return (int)(this.mapOffset * -1.0 + cellZ * this.regionSize);
      }
   }
}
