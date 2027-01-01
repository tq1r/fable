package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.world.ClientWorld;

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
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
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
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            String dimNow;
            try {
               dimNow = mc.world.getRegistryKey().getValue().toString();
            } catch (Exception e) {
               dimNow = "unknown";
            }

            if (!dimNow.equals(this.currentDimension)) {
               onWorldChanged(dimNow);
            }

            this.scanCooldown++;
            if (this.scanCooldown >= 40) {
               this.scanCooldown = 0;
               this.scanDeepBlockEntities(mc.world, mc.player);
            }
         }
      }
   }

   private void scanDeepBlockEntities(ClientWorld world, PlayerEntity player) {
      this.entries.clear();
      int playerChunkX = MathHelper.floor(player.getX()) >> 4;
      int playerChunkZ = MathHelper.floor(player.getZ()) >> 4;
      int r = (int)this.range.getValue();
      int minY = (int)this.minDepth.getValue();
      int maxY = (int)this.maxDepth.getValue();
      boolean storage = this.storageOnly.isChecked();
      boolean spawners = this.showSpawners.isChecked();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            int cx = playerChunkX + dx;
            int cz = playerChunkZ + dz;
            if (world.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof WorldChunk) {
               WorldChunk chunk = (WorldChunk)world.getChunk(cx, cz, ChunkStatus.FULL, false);
               if (chunk != null) {
                  for (Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                     BlockPos pos = entry.getKey();
                     if (pos.getY() >= minY && pos.getY() <= maxY) {
                        BlockEntity be = entry.getValue();
                        Block block = be.getCachedState().getBlock();
                        boolean isStorage = this.isStorageBlock(block);
                        boolean isSpawner = block == Blocks.SPAWNER;
                        if ((!storage || isStorage) && (storage || isStorage || isSpawner || this.isInterestingBlock(block)) && (spawners || !isSpawner)) {
                           String label = this.getBlockName(block);
                           int color = this.getColor(block);
                           this.entries
                              .add(new Bypass.BypassEntry(pos.getX(), pos.getY(), pos.getZ(), label, color, isStorage, isSpawner));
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
            BlockPos pos = new BlockPos(entry.x, entry.y, entry.z);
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

   private boolean isStorageBlock(Block block) {
      return block == Blocks.CHEST
         || block == Blocks.TRAPPED_CHEST
         || block == Blocks.BARREL
         || block == Blocks.ENDER_CHEST
         || block == Blocks.HOPPER
         || block == Blocks.DISPENSER
         || block == Blocks.DROPPER
         || block.toString().contains("shulker");
   }

   private boolean isInterestingBlock(Block block) {
      return block == Blocks.FURNACE
         || block == Blocks.BLAST_FURNACE
         || block == Blocks.SMOKER
         || block == Blocks.BREWING_STAND
         || block == Blocks.ENCHANTING_TABLE
         || block == Blocks.ANVIL
         || block.toString().contains("crafting_table")
         || block.toString().contains("bed")
         || block.toString().contains("sign")
         || block == Blocks.TNT
         || block.toString().contains("bell")
         || block == Blocks.JUKEBOX;
   }

   private String getBlockName(Block block) {
      if (block == Blocks.CHEST) {
         return "Chest";
      } else if (block == Blocks.TRAPPED_CHEST) {
         return "Trapped Chest";
      } else if (block == Blocks.BARREL) {
         return "Barrel";
      } else if (block == Blocks.ENDER_CHEST) {
         return "Ender Chest";
      } else if (block == Blocks.HOPPER) {
         return "Hopper";
      } else if (block == Blocks.SPAWNER) {
         return "Spawner";
      } else {
         return block == Blocks.FURNACE ? "Furnace" : block.getName().getString();
      }
   }

   private int getColor(Block block) {
      if (block == Blocks.ENDER_CHEST || block.toString().contains("shulker")) {
         return -1529803;
      } else if (block == Blocks.SPAWNER) {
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
