package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.class_1657;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2586;
import net.minecraft.class_2806;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_638;

public final class Bypass extends Module implements UpdateListener, WorldRenderListener {
   private static Bypass instance;
   private final SliderSetting minDepth = new SliderSetting("Max Depth", "Minimum Y to scan (below this = flagged)", -64.0, -64.0, 320.0, 1.0, "");
   private final SliderSetting maxDepth = new SliderSetting("Min Depth", "Maximum Y to flag (above this = ignored)", 0.0, -64.0, 320.0, 1.0, "");
   private final SliderSetting range = new SliderSetting("Range", "Chunk scan radius", 8.0, 2.0, 16.0, 1.0, " chunks");
   private final CheckboxSetting storageOnly = new CheckboxSetting("Storage Only", "Only flag storage blocks", false);
   private final CheckboxSetting showSpawners = new CheckboxSetting("Spawners", "Flag mob spawners", true);
   private final CheckboxSetting showLabels = new CheckboxSetting("Labels", "Show block type labels", true);
   private final CheckboxSetting keepChunks = new CheckboxSetting("Keep Chunks", "Prevent server from unloading underground chunks", true);
   private final SliderSetting maxRetained = new SliderSetting("Max Retained", "Maximum chunks to keep loaded (HARD CAP)", 256.0, 16.0, 1024.0, 16.0, " chunks");
   private final CheckboxSetting loadedOnly = new CheckboxSetting("Loaded Only", "Only show block entities in currently loaded chunks", false);
   private final List<Bypass.BypassEntry> entries = new ArrayList<>();
   private final Map<Long, Long> retainedChunks = new LinkedHashMap<>(64, 0.75F, true);
   private String currentDimension = "";
   private int scanCooldown = 0;

   public static boolean isBypassEnabled() {
      return instance != null && instance.isEnabled();
   }

   public static boolean shouldRetainChunk(int cx, int cz, String chunkDim) {
      if (instance == null || !instance.isEnabled()) {
         return false;
      }

      if (!instance.keepChunks.isChecked()) {
         return false;
      }

      if (instance.currentDimension != null && instance.currentDimension.equals(chunkDim)) {
         long key = (long)cx << 32 | cz & 4294967295L;
         instance.retainedChunks.get(key);
         if (instance.retainedChunks.containsKey(key)) {
            return true;
         }

         if (instance.retainedChunks.size() >= (int)instance.maxRetained.getValue()) {
            Iterator<Long> it = instance.retainedChunks.keySet().iterator();
            if (it.hasNext()) {
               it.next();
               it.remove();
            }
         }

         instance.retainedChunks.put(key, System.currentTimeMillis());
         return true;
      } else {
         return false;
      }
   }

   public static void onWorldChanged(String newDim) {
      if (instance != null) {
         instance.retainedChunks.clear();
         instance.currentDimension = newDim;
         instance.entries.clear();
      }
   }

   public static String getCurrentDimension() {
      if (instance == null) {
         return "";
      } else {
         return instance.currentDimension == null ? "" : instance.currentDimension;
      }
   }

   public Bypass() {
      super("Bypass", "ESP for block entities below deepslate level", Category.RENDER);
      instance = this;
      this.addSetting(this.minDepth);
      this.addSetting(this.maxDepth);
      this.addSetting(this.range);
      this.addSetting(this.storageOnly);
      this.addSetting(this.showSpawners);
      this.addSetting(this.showLabels);
      this.addSetting(this.keepChunks);
      this.addSetting(this.maxRetained);
      this.addSetting(this.loadedOnly);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   public void onEnable() {
      this.scanCooldown = 0;
      this.entries.clear();
      this.retainedChunks.clear();
   }

   @Override
   public void onDisable() {
      this.entries.clear();
      this.retainedChunks.clear();
      this.currentDimension = "";
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         class_310 mc = class_310.method_1551();
         if (mc.field_1724 != null && mc.field_1687 != null) {
            String dimNow;
            try {
               dimNow = mc.field_1687.method_27983().method_29177().toString();
            } catch (Exception e) {
               dimNow = "unknown";
            }

            if (!dimNow.equals(this.currentDimension)) {
               onWorldChanged(dimNow);
            }

            this.scanCooldown++;
            if (this.scanCooldown >= 40) {
               this.scanCooldown = 0;
               this.scanDeepBlockEntities(mc.field_1687, mc.field_1724);
            }
         }
      }
   }

   private void scanDeepBlockEntities(class_638 world, class_1657 player) {
      this.entries.clear();
      int playerChunkX = class_3532.method_15357(player.method_23317()) >> 4;
      int playerChunkZ = class_3532.method_15357(player.method_23321()) >> 4;
      int r = (int)this.range.getValue();
      int minY = (int)this.minDepth.getValue();
      int maxY = (int)this.maxDepth.getValue();
      boolean storage = this.storageOnly.isChecked();
      boolean spawners = this.showSpawners.isChecked();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            int cx = playerChunkX + dx;
            int cz = playerChunkZ + dz;
            if (world.method_8402(cx, cz, class_2806.field_12803, false) instanceof class_2818) {
               class_2818 chunk = (class_2818)world.method_8402(cx, cz, class_2806.field_12803, false);
               if (chunk != null) {
                  for (Entry<class_2338, class_2586> entry : chunk.method_12214().entrySet()) {
                     class_2338 pos = entry.getKey();
                     if (pos.method_10264() >= minY && pos.method_10264() <= maxY) {
                        class_2586 be = entry.getValue();
                        class_2248 block = be.method_11010().method_26204();
                        boolean isStorage = this.isStorageBlock(block);
                        boolean isSpawner = block == class_2246.field_10260;
                        if ((!storage || isStorage) && (storage || isStorage || isSpawner || this.isInterestingBlock(block)) && (spawners || !isSpawner)) {
                           String label = this.getBlockName(block);
                           int color = this.getColor(block);
                           this.entries
                              .add(new Bypass.BypassEntry(pos.method_10263(), pos.method_10264(), pos.method_10260(), label, color, isStorage, isSpawner));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled()) {
         for (Bypass.BypassEntry entry : this.entries) {
            class_2338 pos = new class_2338(entry.x, entry.y, entry.z);
            RenderUtils.drawFilledAndOutlinedBox(event.matrices, null, pos, entry.color);
            if (this.showLabels.isChecked()) {
               String text = entry.label;
               if (entry.y < 0) {
                  text = text + " [Y:" + entry.y + "]";
               }

               RenderUtils.drawWorldCard(event.matrices, entry.x + 0.5, entry.y + 1.5, entry.z + 0.5, text, null, entry.color, -4871534);
            }
         }

         RenderUtils.flushWorldText();
      }
   }

   public int getRetainedCount() {
      return this.retainedChunks.size();
   }

   private boolean isStorageBlock(class_2248 block) {
      return block == class_2246.field_10034
         || block == class_2246.field_10380
         || block == class_2246.field_16328
         || block == class_2246.field_10443
         || block == class_2246.field_10312
         || block == class_2246.field_10200
         || block == class_2246.field_10228
         || block.toString().contains("shulker");
   }

   private boolean isInterestingBlock(class_2248 block) {
      return block == class_2246.field_10181
         || block == class_2246.field_16333
         || block == class_2246.field_16334
         || block == class_2246.field_10333
         || block == class_2246.field_10485
         || block == class_2246.field_10535
         || block.toString().contains("crafting_table")
         || block.toString().contains("bed")
         || block.toString().contains("sign")
         || block == class_2246.field_10375
         || block.toString().contains("bell")
         || block == class_2246.field_10223;
   }

   private String getBlockName(class_2248 block) {
      if (block == class_2246.field_10034) {
         return "Chest";
      } else if (block == class_2246.field_10380) {
         return "Trapped Chest";
      } else if (block == class_2246.field_16328) {
         return "Barrel";
      } else if (block == class_2246.field_10443) {
         return "Ender Chest";
      } else if (block == class_2246.field_10312) {
         return "Hopper";
      } else if (block == class_2246.field_10260) {
         return "Spawner";
      } else {
         return block == class_2246.field_10181 ? "Furnace" : block.method_9518().getString();
      }
   }

   private int getColor(class_2248 block) {
      if (block == class_2246.field_10443 || block.toString().contains("shulker")) {
         return -1529803;
      } else if (block == class_2246.field_10260) {
         return -1096636;
      } else {
         return this.isStorageBlock(block) ? -14494738 : -5723984;
      }
   }

   private static final class BypassEntry {
      final int x;
      final int y;
      final int z;
      final String label;
      final int color;
      final boolean isStorage;
      final boolean isSpawner;

      BypassEntry(int x, int y, int z, String label, int color, boolean isStorage, boolean isSpawner) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.label = label;
         this.color = color;
         this.isStorage = isStorage;
         this.isSpawner = isSpawner;
      }
   }
}
