package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
import java.util.Map.Entry;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos.Mutable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChunkInspector extends Module implements UpdateListener {
   private static final Logger LOGGER = LoggerFactory.getLogger("fable-inspector");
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
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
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
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            long now = System.currentTimeMillis();
            if (now - this.lastLogMs >= (int)this.logInterval.getValue() * 1000L) {
               this.lastLogMs = now;
               int pcx = (int)mc.player.getX() >> 4;
               int pcz = (int)mc.player.getZ() >> 4;
               String dim = mc.world.getRegistryKey().getValue().toString();
               int py = (int)mc.player.getY();
               LOGGER.info("--- Scan {} [{},{}] dim={} Y={} ---", new Object[]{this.chunkCount, pcx, pcz, dim, py});

               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     this.inspectChunk(mc.world, pcx + dx, pcz + dz, dim);
                  }
               }

               this.chunkCount++;
            }
         }
      }
   }

   private void inspectChunk(ClientWorld world, int cx, int cz, String dim) {
      if (!(world.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof WorldChunk chunk)) {
         if (this.logSummary.isChecked()) {
            LOGGER.info("  Chunk [{},{}] = NOT LOADED", cx, cz);
         }
      } else {
         int var23 = 0;
         int deepslateCount = 0;
         int unnaturalBlocks = 0;
         int beCount = chunk.getBlockEntities().size();
         int undergroundBE = 0;
         int baseX = cx << 4;
         int baseZ = cz << 4;
         int minY = world.getBottomY();
         int maxY = minY + world.getHeight();
         if (this.logBlocks.isChecked()) {
            Mutable mpos = new Mutable();

            for (int x = 0; x < 16; x += 2) {
               for (int z = 0; z < 16; z += 2) {
                  for (int y = minY; y < maxY; y += 2) {
                     mpos.set(baseX + x, y, baseZ + z);

                     BlockState state;
                     try {
                        state = chunk.getBlockState(mpos);
                     } catch (Exception e) {
                        continue;
                     }

                     Block block = state.getBlock();
                     if (block == Blocks.AIR) {
                        var23++;
                     } else if (block == Blocks.DEEPSLATE) {
                        deepslateCount++;
                     } else if (y < 0) {
                        if (++unnaturalBlocks <= 3) {
                           LOGGER.info(
                              "    UNNATURAL [{},{},{}]: {}",
                              new Object[]{mpos.getX(), mpos.getY(), mpos.getZ(), block.getName().getString()}
                           );
                        }
                     }
                  }
               }
            }
         }

         if (this.logBlockEntities.isChecked()) {
            for (Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
               BlockPos pos = entry.getKey();
               BlockEntity be = entry.getValue();

               Block block;
               try {
                  block = be.getCachedState().getBlock();
               } catch (Exception e) {
                  continue;
               }

               boolean ug = pos.getY() < 0;
               if (ug) {
                  undergroundBE++;
               }

               LOGGER.info(
                  "    BE [{},{},{}]: {} (underground={})",
                  new Object[]{pos.getX(), pos.getY(), pos.getZ(), block.getName().getString(), ug}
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
