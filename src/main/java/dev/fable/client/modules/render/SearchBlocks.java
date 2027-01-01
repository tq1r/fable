package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

public final class SearchBlocks extends Module {
   private final CycleSetting target = new CycleSetting(
      "Target",
      "What block to search for.",
      new String[]{"Obsidian", "Chests", "Bedrock", "Spawners", "Diamond Ore", "Ancient Debris", "Netherrack (unnatural)"},
      0
   );
   private final SliderSetting range = new SliderSetting("Range", "Block radius to scan.", 64.0, 16.0, 128.0, 8.0, " blocks");
   private final SliderSetting maxResults = new SliderSetting("Max Results", "How many blocks to highlight at once.", 50.0, 10.0, 200.0, 10.0, "");
   private BlockPos playerPos;
   private final List<BlockPos> cachedResults = new ArrayList<>();
   private int scannedLoadedChunks = 0;
   private int skippedUnloadedChunks = 0;
   private int scanCooldown = 0;
   private static final int SCAN_INTERVAL = 40;

   public SearchBlocks() {
      super("Search Blocks", "Search for specific block types within range.", Category.WORLD);
      this.addSetting(this.target);
      this.addSetting(this.range);
      this.addSetting(this.maxResults);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = FableClient.MC;
         if (mc.player != null && mc.world != null) {
            this.scanCooldown++;
            if (this.scanCooldown >= 40) {
               this.scanCooldown = 0;
               this.cachedResults.clear();
               this.scannedLoadedChunks = 0;
               this.skippedUnloadedChunks = 0;
               int px = MathHelper.floor(mc.player.getX());
               int py = MathHelper.floor(mc.player.getY());
               int pz = MathHelper.floor(mc.player.getZ());
               int r = (int)this.range.getValue();
               int max = (int)this.maxResults.getValue();
               int stride = 2;
               int chunkRadius = r + 15 >> 4;
               int playerChunkX = px >> 4;
               int playerChunkZ = pz >> 4;

               for (int ccx = playerChunkX - chunkRadius; ccx <= playerChunkX + chunkRadius; ccx++) {
                  for (int ccz = playerChunkZ - chunkRadius; ccz <= playerChunkZ + chunkRadius; ccz++) {
                     Chunk chunkObj = mc.world.getChunk(ccx, ccz, ChunkStatus.FULL, false);
                     if (!(chunkObj instanceof WorldChunk)) {
                        this.skippedUnloadedChunks++;
                     } else {
                        this.scannedLoadedChunks++;
                        WorldChunk chunk = (WorldChunk)chunkObj;
                        int chunkBaseX = ccx << 4;
                        int chunkBaseZ = ccz << 4;

                        for (int lx = 0; lx < 16; lx += stride) {
                           int wx = chunkBaseX + lx;
                           if (Math.abs(wx - px) <= r) {
                              for (int lz = 0; lz < 16; lz += stride) {
                                 int wz = chunkBaseZ + lz;
                                 if (Math.abs(wz - pz) <= r) {
                                    for (int y = -r; y <= r && this.cachedResults.size() < max; y += stride) {
                                       int wy = py + y;
                                       if (wy >= mc.world.getBottomY() && wy < mc.world.getBottomY() + mc.world.getHeight()) {
                                          BlockPos pos = new BlockPos(wx, wy, wz);
                                          Block block = chunk.getBlockState(pos).getBlock();
                                          if (this.matches(block, this.target.getSelected())) {
                                             this.cachedResults.add(pos);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         String target = this.target.getSelected();
         int r = (int)this.range.getValue();
         int max = (int)this.maxResults.getValue();
         int color = ColorUtil.withAlpha(-16711766, 0.4);
         BlockPos playerPos = FableClient.MC.player.getBlockPos();
         int count = 0;

         for (BlockPos cached : this.cachedResults) {
            if (count >= max) {
               break;
            }

            RenderUtils.renderHoleBox(event.matrices, FableClient.MC.gameRenderer.getCamera(), cached, color);
            count++;
         }
      }
   }

   public String getStatusLine() {
      return this.cachedResults.size() + " hits | scanned " + this.scannedLoadedChunks + " / skipped " + this.skippedUnloadedChunks + " chunks";
   }

   private boolean matches(Block block, String target) {
      switch (target) {
         case "Obsidian":
            return block == Blocks.OBSIDIAN;
         case "Chests":
            return block == Blocks.CHEST
               || block == Blocks.TRAPPED_CHEST
               || block == Blocks.BARREL
               || block == Blocks.ENDER_CHEST
               || block.toString().contains("shulker");
         case "Bedrock":
            return block == Blocks.BEDROCK;
         case "Spawners":
            return block == Blocks.SPAWNER;
         case "Diamond Ore":
            return block == Blocks.DIAMOND_ORE;
         case "Ancient Debris":
            return block == Blocks.ANCIENT_DEBRIS;
         case "Netherrack (unnatural)":
            String dim = FableClient.MC.world.getRegistryKey().getValue().toString();
            return block == Blocks.NETHERRACK && !"minecraft:the_nether".equals(dim);
         default:
            return false;
      }
   }
}
