package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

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
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = BagelClient.MC;
         if (mc.field_1724 != null && mc.field_1687 != null) {
            this.scanCooldown++;
            if (this.scanCooldown >= 40) {
               this.scanCooldown = 0;
               this.cachedResults.clear();
               this.scannedLoadedChunks = 0;
               this.skippedUnloadedChunks = 0;
               int px = MathHelper.method_15357(mc.field_1724.method_23317());
               int py = MathHelper.method_15357(mc.field_1724.method_23318());
               int pz = MathHelper.method_15357(mc.field_1724.method_23321());
               int r = (int)this.range.getValue();
               int max = (int)this.maxResults.getValue();
               int stride = 2;
               int chunkRadius = r + 15 >> 4;
               int playerChunkX = px >> 4;
               int playerChunkZ = pz >> 4;

               for (int ccx = playerChunkX - chunkRadius; ccx <= playerChunkX + chunkRadius; ccx++) {
                  for (int ccz = playerChunkZ - chunkRadius; ccz <= playerChunkZ + chunkRadius; ccz++) {
                     Chunk chunkObj = mc.field_1687.method_8402(ccx, ccz, ChunkStatus.field_12803, false);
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
                                       if (wy >= mc.field_1687.method_31607() && wy < mc.field_1687.method_31607() + mc.field_1687.method_31605()) {
                                          BlockPos pos = new BlockPos(wx, wy, wz);
                                          Block block = chunk.method_8320(pos).method_26204();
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
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         String target = this.target.getSelected();
         int r = (int)this.range.getValue();
         int max = (int)this.maxResults.getValue();
         int color = ColorUtil.withAlpha(-16711766, 0.4);
         BlockPos playerPos = BagelClient.MC.field_1724.method_24515();
         int count = 0;

         for (BlockPos cached : this.cachedResults) {
            if (count >= max) {
               break;
            }

            RenderUtils.renderHoleBox(event.matrices, BagelClient.MC.field_1773.method_19418(), cached, color);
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
            return block == Blocks.field_10540;
         case "Chests":
            return block == Blocks.field_10034
               || block == Blocks.field_10380
               || block == Blocks.field_16328
               || block == Blocks.field_10443
               || block.toString().contains("shulker");
         case "Bedrock":
            return block == Blocks.field_9987;
         case "Spawners":
            return block == Blocks.field_10260;
         case "Diamond Ore":
            return block == Blocks.field_10442;
         case "Ancient Debris":
            return block == Blocks.field_22109;
         case "Netherrack (unnatural)":
            String dim = BagelClient.MC.field_1687.method_27983().method_29177().toString();
            return block == Blocks.field_10515 && !"minecraft:the_nether".equals(dim);
         default:
            return false;
      }
   }
}
