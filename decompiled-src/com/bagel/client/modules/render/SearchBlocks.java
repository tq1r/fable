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
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2791;
import net.minecraft.class_2806;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_3532;

public final class SearchBlocks extends Module {
   private final CycleSetting target = new CycleSetting(
      "Target",
      "What block to search for.",
      new String[]{"Obsidian", "Chests", "Bedrock", "Spawners", "Diamond Ore", "Ancient Debris", "Netherrack (unnatural)"},
      0
   );
   private final SliderSetting range = new SliderSetting("Range", "Block radius to scan.", 64.0, 16.0, 128.0, 8.0, " blocks");
   private final SliderSetting maxResults = new SliderSetting("Max Results", "How many blocks to highlight at once.", 50.0, 10.0, 200.0, 10.0, "");
   private class_2338 playerPos;
   private final List<class_2338> cachedResults = new ArrayList<>();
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
         class_310 mc = BagelClient.MC;
         if (mc.field_1724 != null && mc.field_1687 != null) {
            this.scanCooldown++;
            if (this.scanCooldown >= 40) {
               this.scanCooldown = 0;
               this.cachedResults.clear();
               this.scannedLoadedChunks = 0;
               this.skippedUnloadedChunks = 0;
               int px = class_3532.method_15357(mc.field_1724.method_23317());
               int py = class_3532.method_15357(mc.field_1724.method_23318());
               int pz = class_3532.method_15357(mc.field_1724.method_23321());
               int r = (int)this.range.getValue();
               int max = (int)this.maxResults.getValue();
               int stride = 2;
               int chunkRadius = r + 15 >> 4;
               int playerChunkX = px >> 4;
               int playerChunkZ = pz >> 4;

               for (int ccx = playerChunkX - chunkRadius; ccx <= playerChunkX + chunkRadius; ccx++) {
                  for (int ccz = playerChunkZ - chunkRadius; ccz <= playerChunkZ + chunkRadius; ccz++) {
                     class_2791 chunkObj = mc.field_1687.method_8402(ccx, ccz, class_2806.field_12803, false);
                     if (!(chunkObj instanceof class_2818)) {
                        this.skippedUnloadedChunks++;
                     } else {
                        this.scannedLoadedChunks++;
                        class_2818 chunk = (class_2818)chunkObj;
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
                                          class_2338 pos = new class_2338(wx, wy, wz);
                                          class_2248 block = chunk.method_8320(pos).method_26204();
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
         class_2338 playerPos = BagelClient.MC.field_1724.method_24515();
         int count = 0;

         for (class_2338 cached : this.cachedResults) {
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

   private boolean matches(class_2248 block, String target) {
      switch (target) {
         case "Obsidian":
            return block == class_2246.field_10540;
         case "Chests":
            return block == class_2246.field_10034
               || block == class_2246.field_10380
               || block == class_2246.field_16328
               || block == class_2246.field_10443
               || block.toString().contains("shulker");
         case "Bedrock":
            return block == class_2246.field_9987;
         case "Spawners":
            return block == class_2246.field_10260;
         case "Diamond Ore":
            return block == class_2246.field_10442;
         case "Ancient Debris":
            return block == class_2246.field_22109;
         case "Netherrack (unnatural)":
            String dim = BagelClient.MC.field_1687.method_27983().method_29177().toString();
            return block == class_2246.field_10515 && !"minecraft:the_nether".equals(dim);
         default:
            return false;
      }
   }
}
