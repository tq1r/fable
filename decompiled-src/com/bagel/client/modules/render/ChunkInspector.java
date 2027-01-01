package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChunkInspector extends Module implements UpdateListener {
   private static final Logger LOGGER = LoggerFactory.getLogger("bagel-inspector");
   private final CheckboxSetting logBlocks = new CheckboxSetting("Log Blocks", "Log actual block states", true);
   private final CheckboxSetting logBlockEntities = new CheckboxSetting("Log Block Entities", "Log block entities", true);
   private final CheckboxSetting logSummary = new CheckboxSetting("Log Summary", "One-line summary per chunk", true);
   private final SliderSetting logInterval = new SliderSetting("Log Interval", "Seconds between logs", 5.0, 1.0, 30.0, 1.0, " s");
   private final CheckboxSetting onlyAnomalies = new CheckboxSetting("Only Anomalies", "Only log anomalous chunks", false);
   private long lastLogMs = 0L;
   private int chunkCount = 0;

   public ChunkInspector() {
      super("Chunk Inspector", "Logs exactly what the server sends for each chunk", Category.WORLD);
      this.addSetting(this.logBlocks);
      this.addSetting(this.logBlockEntities);
      this.addSetting(this.logSummary);
      this.addSetting(this.logInterval);
      this.addSetting(this.onlyAnomalies);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   @Override
   protected void onEnable() {
      this.lastLogMs = 0L;
      this.chunkCount = 0;
      LOGGER.info("=== CHUNK INSPECTOR STARTING ===");
   }

   @Override
   protected void onDisable() {
      LOGGER.info("=== CHUNK INSPECTOR STOPPING (logged {} chunks) ===", this.chunkCount);
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1724 != null && mc.field_1687 != null) {
            long now = System.currentTimeMillis();
            if (now - this.lastLogMs >= (int)this.logInterval.getValue() * 1000L) {
               this.lastLogMs = now;
               int pcx = (int)mc.field_1724.method_23317() >> 4;
               int pcz = (int)mc.field_1724.method_23321() >> 4;
               String dim = mc.field_1687.method_27983().method_29177().toString();
               int py = (int)mc.field_1724.method_23318();
               LOGGER.info("--- Scan {} [{},{}] dim={} Y={} ---", new Object[]{this.chunkCount, pcx, pcz, dim, py});

               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     this.inspectChunk(mc.field_1687, pcx + dx, pcz + dz, dim);
                  }
               }

               this.chunkCount++;
            }
         }
      }
   }

   private void inspectChunk(ClientWorld world, int cx, int cz, String dim) {
      if (!(world.method_8402(cx, cz, ChunkStatus.field_12803, false) instanceof WorldChunk chunk)) {
         if (this.logSummary.isChecked()) {
            LOGGER.info("  Chunk [{},{}] = NOT LOADED", cx, cz);
         }
      } else {
         int var23 = 0;
         int deepslateCount = 0;
         int unnaturalBlocks = 0;
         int beCount = chunk.method_12214().size();
         int undergroundBE = 0;
         int baseX = cx << 4;
         int baseZ = cz << 4;
         int minY = world.method_31607();
         int maxY = minY + world.method_31605();
         if (this.logBlocks.isChecked()) {
            Mutable mpos = new Mutable();

            for (int x = 0; x < 16; x += 2) {
               for (int z = 0; z < 16; z += 2) {
                  for (int y = minY; y < maxY; y += 2) {
                     mpos.method_10103(baseX + x, y, baseZ + z);

                     BlockState state;
                     try {
                        state = chunk.method_8320(mpos);
                     } catch (Exception e) {
                        continue;
                     }

                     Block block = state.method_26204();
                     if (block == Blocks.field_10124) {
                        var23++;
                     } else if (block == Blocks.field_28888) {
                        deepslateCount++;
                     } else if (y < 0) {
                        if (++unnaturalBlocks <= 3) {
                           LOGGER.info(
                              "    UNNATURAL [{},{},{}]: {}",
                              new Object[]{mpos.method_10263(), mpos.method_10264(), mpos.method_10260(), block.method_9518().getString()}
                           );
                        }
                     }
                  }
               }
            }
         }

         if (this.logBlockEntities.isChecked()) {
            for (Entry<BlockPos, BlockEntity> entry : chunk.method_12214().entrySet()) {
               BlockPos pos = entry.getKey();
               BlockEntity be = entry.getValue();

               Block block;
               try {
                  block = be.method_11010().method_26204();
               } catch (Exception e) {
                  continue;
               }

               boolean ug = pos.method_10264() < 0;
               if (ug) {
                  undergroundBE++;
               }

               LOGGER.info(
                  "    BE [{},{},{}]: {} (underground={})",
                  new Object[]{pos.method_10263(), pos.method_10264(), pos.method_10260(), block.method_9518().getString(), ug}
               );
            }
         }

         boolean hasAnomaly = unnaturalBlocks > 0;
         if (!this.onlyAnomalies.isChecked() || hasAnomaly) {
            if (this.logSummary.isChecked()) {
               LOGGER.info(
                  "  Chunk [{},{}] = air:{} deepslate:{} unnatural:{} BE:{} (ug BE:{}){}",
                  new Object[]{cx, cz, var23, deepslateCount, unnaturalBlocks, beCount, undergroundBE, hasAnomaly ? " *** ANOMALY ***" : ""}
               );
            }
         }
      }
   }
}
