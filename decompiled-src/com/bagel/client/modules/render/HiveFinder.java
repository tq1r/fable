package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.toast.Toast;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public final class HiveFinder extends Module {
   private final SliderSetting mergeRadius = new SliderSetting(
      "Merge Radius", "Merge detections within this many blocks into one beacon.", 4.0, 1.0, 8.0, 1.0, " blocks"
   );
   private final CheckboxSetting beacons = new CheckboxSetting("Beacons", "Render a gold beam at detected hives.", true);
   private final CheckboxSetting alerts = new CheckboxSetting("Alerts", "Show a toast when a max-honey hive is detected.", true);
   private final Deque<Long> scanQueue = new ArrayDeque<>();
   private final Set<Long> queuedKeys = new HashSet<>();
   private final Set<Long> scannedChunks = new HashSet<>();
   private final List<HiveFinder.DetectedHive> detected = new ArrayList<>();
   private static final int CHUNKS_PER_TICK = 8;
   private static final int SCAN_RADIUS_CHUNKS = 8;
   private static final int GOLD_BEACON_COLOR = -15360;

   public HiveFinder() {
      super("Honey Finder", "Scans for max-honey beehives and bee nests and marks them with a gold beacon.", Category.WORLD);
      this.addSetting(this.mergeRadius);
      this.addSetting(this.beacons);
      this.addSetting(this.alerts);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   protected void onEnable() {
      this.reset();
   }

   @Override
   protected void onDisable() {
      this.reset();
   }

   private void reset() {
      this.scanQueue.clear();
      this.queuedKeys.clear();
      this.scannedChunks.clear();
      this.detected.clear();
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         int playerChunkX = MathHelper.method_15357(BagelClient.MC.field_1724.method_23317()) >> 4;
         int playerChunkZ = MathHelper.method_15357(BagelClient.MC.field_1724.method_23321()) >> 4;
         if (this.scanQueue.isEmpty()) {
            this.scannedChunks.clear();

            for (int r = 0; r <= 8; r++) {
               for (int dx = -r; dx <= r; dx++) {
                  for (int dz = -r; dz <= r; dz++) {
                     if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        long key = ChunkPos.method_8331(playerChunkX + dx, playerChunkZ + dz);
                        if (!this.queuedKeys.contains(key)) {
                           this.scanQueue.add(key);
                           this.queuedKeys.add(key);
                        }
                     }
                  }
               }
            }
         }

         int budget = 8;

         while (budget-- > 0 && !this.scanQueue.isEmpty()) {
            long key = this.scanQueue.poll();
            this.queuedKeys.remove(key);
            int cx = (int)(key >> 32);
            int cz = (int)(key & 4294967295L);
            this.scannedChunks.add(key);
            if (BagelClient.MC.field_1687.method_8402(cx, cz, ChunkStatus.field_12803, false) instanceof WorldChunk chunk) {
               this.scanChunk(chunk, cx, cz);
            }
         }
      }
   }

   private void scanChunk(WorldChunk chunk, int cx, int cz) {
      for (BlockEntity be : chunk.method_12214().values()) {
         BlockPos pos = be.method_11016();

         BlockState state;
         Block block;
         try {
            state = BagelClient.MC.field_1687.method_8320(pos);
            block = state.method_26204();
         } catch (Exception ex) {
            continue;
         }

         if ((block == Blocks.field_20422 || block == Blocks.field_20421)
            && state.method_28498(BeehiveBlock.field_20420)
            && (Integer)state.method_11654(BeehiveBlock.field_20420) >= 5) {
            this.addDetection(pos.method_10263() + 0.5, pos.method_10264(), pos.method_10260() + 0.5);
         }
      }
   }

   private void addDetection(double x, double y, double z) {
      int merge = this.mergeRadius.getValueInt();

      for (HiveFinder.DetectedHive h : this.detected) {
         double dx = h.x - x;
         double dy = h.y - y;
         double dz = h.z - z;
         if (!(dx * dx + dy * dy + dz * dz > merge * merge)) {
            return;
         }
      }

      HiveFinder.DetectedHive h = new HiveFinder.DetectedHive(x, y, z);
      this.detected.add(h);
      if (this.alerts.isChecked() && BagelClient.TOASTS != null) {
         int rx = (int)Math.floor(x);
         int ry = (int)Math.floor(y);
         int rz = (int)Math.floor(z);
         BagelClient.TOASTS.add(Toast.found("Honey found", "Max-honey hive at " + rx + ", " + ry + ", " + rz));
      }

      BagelClient.LOGGER.info("[ChunkFinder] max-honey hive at {}, {}, {}", new Object[]{(int)x, (int)y, (int)z});
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && this.beacons.isChecked()) {
         long now = System.currentTimeMillis();
         Iterator<HiveFinder.DetectedHive> it = this.detected.iterator();

         while (it.hasNext()) {
            HiveFinder.DetectedHive h = it.next();
            if (now - h.timestamp > 600000L) {
               it.remove();
            } else {
               double pulse = 0.7 + 0.3 * Math.sin(now % 1500L / 1500.0 * Math.PI * 2.0);
               int alpha = (int)(200.0 * pulse);
               int color = alpha << 24 | 16761856;
               RenderUtils.drawWorldCard(event.matrices, h.x, h.y + 2.0, h.z, "Honey", null, -15360, -15360);
            }
         }

         RenderUtils.flushWorldText();
      }
   }

   private static final class DetectedHive {
      final double x;
      final double y;
      final double z;
      final long timestamp = System.currentTimeMillis();

      DetectedHive(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }
}
