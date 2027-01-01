package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public final class GeodeChecker extends Module implements UpdateListener, WorldRenderListener {
   private final SliderSetting scanRadius = new SliderSetting("Scan Radius", "Chunk scan radius", 6.0, 2.0, 12.0, 1.0, " chunks");
   private final SliderSetting scanSpeed = new SliderSetting("Scan Speed", "Chunks per tick", 8.0, 1.0, 32.0, 1.0, "");
   private final SliderSetting fillOpacity = new SliderSetting("Fill Opacity", "Fill transparency", 120.0, 0.0, 255.0, 1.0, "");
   private final SliderSetting outlineOpacity = new SliderSetting("Outline Opacity", "Outline transparency", 255.0, 0.0, 255.0, 1.0, "");
   private final CheckboxSetting showBlocks = new CheckboxSetting("Block Highlights", "Highlight individual amethyst blocks (causes lag)", false);
   private final CheckboxSetting showAnomalies = new CheckboxSetting("Light Anomalies", "Highlight chunks with hidden underground light", true);
   private static final Set<Block> AMETHYST_BLOCKS = Set.of(
      Blocks.field_27160, Blocks.field_27161, Blocks.field_27162, Blocks.field_27163, Blocks.field_27164, Blocks.field_27159
   );
   private final Map<Long, List<GeodeChecker.BlockEntry>> chunkAmethyst = new ConcurrentHashMap<>();
   private final List<GeodeChecker.GeodeCandidate> candidates = new ArrayList<>();
   private final ArrayDeque<long[]> scanQueue = new ArrayDeque<>();
   private final Set<Long> queuedKeys = new HashSet<>();
   private long lastFullScanMs = 0L;
   private final Set<Long> lightAnomalyChunks = ConcurrentHashMap.newKeySet();
   private final Map<Long, Integer> lightAnomalyScores = new ConcurrentHashMap<>();
   private static final int PURPLE = -5745161;
   private static final int BRIGHT = -1541639;
   private static final int BUDDING = -4160260;
   private static final int CRYSTAL = -2575106;
   private static GeodeChecker instance;

   public static GeodeChecker get() {
      if (instance == null) {
         instance = (GeodeChecker)BagelClient.MODULES.getByName("Geode Checker");
      }

      return instance;
   }

   public GeodeChecker() {
      super("Geode Checker", "Detects amethyst geodes + underground light anomalies", Category.WORLD);
      this.addSetting(this.scanRadius);
      this.addSetting(this.scanSpeed);
      this.addSetting(this.fillOpacity);
      this.addSetting(this.outlineOpacity);
      this.addSetting(this.showBlocks);
      this.addSetting(this.showAnomalies);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   protected void onEnable() {
      this.clearAll();
   }

   @Override
   protected void onDisable() {
      this.clearAll();
   }

   private void clearAll() {
      this.chunkAmethyst.clear();
      this.candidates.clear();
      this.scanQueue.clear();
      this.queuedKeys.clear();
      this.lastFullScanMs = 0L;
      this.lightAnomalyChunks.clear();
      this.lightAnomalyScores.clear();
   }

   public void onLightDataReceived(int cx, int cz, BitSet ib, BitSet ub, List<byte[]> blockNibbles, BitSet is, BitSet us, List<byte[]> skyNibbles) {
      if (this.isEnabled()) {
         long key = chunkKey(cx, cz);
         int score = 0;
         if (blockNibbles != null) {
            for (int s = 0; s < blockNibbles.size(); s++) {
               byte[] nibbles = blockNibbles.get(s);
               if (nibbles != null && nibbles.length >= 2048) {
                  int sectionY = -4 + s;
                  if (sectionY < 0) {
                     int nonZero = 0;
                     boolean allMax = true;

                     for (byte b : nibbles) {
                        int low = b & 15;
                        int high = b >> 4 & 15;
                        if (low != 0) {
                           nonZero++;
                        }

                        if (high != 0) {
                           nonZero++;
                        }

                        if (low != 15 || high != 15) {
                           allMax = false;
                        }
                     }

                     if (allMax) {
                        score += 5;
                     } else if (nonZero >= 30) {
                        score += Math.min(nonZero / 5, 10);
                     }
                  }
               }
            }
         }

         if (score >= 2) {
            this.lightAnomalyChunks.add(key);
            this.lightAnomalyScores.put(key, score);
         } else {
            this.lightAnomalyChunks.remove(key);
            this.lightAnomalyScores.remove(key);
         }
      }
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1724 != null && mc.field_1687 != null) {
            if (this.showBlocks.isChecked() && (this.scanQueue.isEmpty() || System.currentTimeMillis() - this.lastFullScanMs > 5000L)) {
               this.rebuildScanQueue(mc);
            }

            int budget = this.showBlocks.isChecked() ? (int)this.scanSpeed.getValue() : 0;

            for (int i = 0; i < budget && !this.scanQueue.isEmpty(); i++) {
               long[] e = this.scanQueue.poll();
               this.queuedKeys.remove(chunkKey((int)e[0], (int)e[1]));
               this.scanChunk(mc, (int)e[0], (int)e[1]);
            }

            this.rebuildCandidates();
         }
      }
   }

   private void rebuildScanQueue(MinecraftClient mc) {
      this.scanQueue.clear();
      this.queuedKeys.clear();
      int r = (int)this.scanRadius.getValue();
      int pcx = MathHelper.method_15357(mc.field_1724.method_23317()) >> 4;
      int pcz = MathHelper.method_15357(mc.field_1724.method_23321()) >> 4;

      for (int r2 = 0; r2 <= r; r2++) {
         for (int dx = -r2; dx <= r2; dx++) {
            for (int dz = -r2; dz <= r2; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == r2) {
                  long key = chunkKey(pcx + dx, pcz + dz);
                  if (this.queuedKeys.add(key)) {
                     this.scanQueue.add(new long[]{pcx + dx, pcz + dz});
                  }
               }
            }
         }
      }

      this.lastFullScanMs = System.currentTimeMillis();
   }

   private void scanChunk(MinecraftClient mc, int cx, int cz) {
      if (mc.field_1687.method_8402(cx, cz, ChunkStatus.field_12803, false) instanceof WorldChunk chunk) {
         ArrayList var17 = new ArrayList();
         int baseX = cx << 4;
         int baseZ = cz << 4;
         int minY = mc.field_1687.method_31607();
         int maxY = minY + mc.field_1687.method_31605();
         Mutable mpos = new Mutable();

         for (byte key = 0; key < 16; key += 2) {
            for (int z = 0; z < 16; z += 2) {
               for (int y = minY; y < maxY; y += 2) {
                  mpos.method_10103(baseX + key, y, baseZ + z);

                  BlockState state;
                  try {
                     state = chunk.method_8320(mpos);
                  } catch (Exception e) {
                     continue;
                  }

                  Block block = state.method_26204();
                  if (AMETHYST_BLOCKS.contains(block)) {
                     var17.add(new GeodeChecker.BlockEntry(mpos.method_10263(), mpos.method_10264(), mpos.method_10260(), block));
                  }
               }
            }
         }

         long key = chunkKey(cx, cz);
         if (var17.isEmpty()) {
            this.chunkAmethyst.remove(key);
         } else {
            this.chunkAmethyst.put(key, var17);
         }
      }
   }

   private void rebuildCandidates() {
      List<GeodeChecker.BlockEntry> all = new ArrayList<>();

      for (List<GeodeChecker.BlockEntry> list : this.chunkAmethyst.values()) {
         all.addAll(list);
      }

      if (all.isEmpty()) {
         this.candidates.clear();
      } else {
         List<GeodeChecker.GeodeCandidate> fresh = new ArrayList<>();
         Set<Integer> visited = new HashSet<>();

         for (int i = 0; i < all.size(); i++) {
            if (!visited.contains(i)) {
               List<GeodeChecker.BlockEntry> cluster = new ArrayList<>();
               ArrayDeque<Integer> q = new ArrayDeque<>();
               q.add(i);
               visited.add(i);

               while (!q.isEmpty()) {
                  int idx = q.poll();
                  GeodeChecker.BlockEntry be = all.get(idx);
                  cluster.add(be);

                  for (int j = 0; j < all.size(); j++) {
                     if (!visited.contains(j)) {
                        GeodeChecker.BlockEntry o = all.get(j);
                        double dx = be.x - o.x;
                        double dy = be.y - o.y;
                        double dz = be.z - o.z;
                        if (dx * dx + dy * dy + dz * dz <= 64.0) {
                           visited.add(j);
                           q.add(j);
                        }
                     }
                  }
               }

               fresh.add(new GeodeChecker.GeodeCandidate(cluster));
            }
         }

         this.candidates.clear();
         this.candidates.addAll(fresh);
      }
   }

   @Override
   public void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1724 != null) {
            int fillA = (int)this.fillOpacity.getValue();
            int outlineA = (int)this.outlineOpacity.getValue();
            if (this.showBlocks.isChecked()) {
               for (GeodeChecker.GeodeCandidate g : this.candidates) {
                  for (GeodeChecker.BlockEntry be : g.blocks) {
                     BlockPos pos = new BlockPos(be.x, be.y, be.z);
                     int c = be.isBudding() ? -4160260 : (be.isCluster() ? -2575106 : -5745161);
                     int fA = Math.min(fillA, be.isBudding() ? 150 : 100);
                     int oA = Math.min(outlineA, 255);
                     RenderUtils.drawFilledAndOutlinedBox(event.matrices, null, pos, ColorUtil.withAlpha(c, fA));
                  }
               }
            }

            if (this.showAnomalies.isChecked()) {
               int pcx = (int)mc.field_1724.method_23317() >> 4;
               int pcz = (int)mc.field_1724.method_23321() >> 4;
               int r = (int)this.scanRadius.getValue();
               int y = (int)mc.field_1724.method_23318();

               for (int dx = -r; dx <= r; dx++) {
                  for (int dz = -r; dz <= r; dz++) {
                     int cx = pcx + dx;
                     int cz = pcz + dz;
                     long key = chunkKey(cx, cz);
                     if (this.lightAnomalyChunks.contains(key)) {
                        int score = this.lightAnomalyScores.getOrDefault(key, 0);
                        int baseX = cx << 4;
                        int baseZ = cz << 4;
                        int c = score >= 10 ? -1541639 : -5745161;
                        int fA = Math.min(fillA, 60 + score * 10);
                        int oA = Math.min(outlineA, 150 + score * 20);
                        RenderUtils.fillChunkQuad(event.matrices, baseX, y, baseZ, ColorUtil.withAlpha(c, fA));
                        RenderUtils.drawChunkBoundary(event.matrices, baseX, y, baseZ, ColorUtil.withAlpha(c, oA));
                     }
                  }
               }
            }

            RenderUtils.flushWorldText();
         }
      }
   }

   private static long chunkKey(int cx, int cz) {
      return (long)cx << 32 | cz & 4294967295L;
   }

   private static final class BlockEntry {
      final int x;
      final int y;
      final int z;
      final Block block;

      BlockEntry(int x, int y, int z, Block block) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.block = block;
      }

      boolean isBudding() {
         return this.block == Blocks.field_27160;
      }

      boolean isCluster() {
         return this.block == Blocks.field_27161;
      }
   }

   public static final class GeodeCandidate {
      final List<GeodeChecker.BlockEntry> blocks;
      final int blockCount;
      final int buddingCount;
      final int clusterCount;
      final int minX;
      final int minY;
      final int minZ;
      final int maxX;
      final int maxY;
      final int maxZ;
      final double centerX;
      final double centerY;
      final double centerZ;

      GeodeCandidate(List<GeodeChecker.BlockEntry> blocks) {
         this.blocks = blocks;
         this.blockCount = blocks.size();
         int b = 0;
         int c = 0;
         int mnX = Integer.MAX_VALUE;
         int mnY = Integer.MAX_VALUE;
         int mnZ = Integer.MAX_VALUE;
         int mxX = Integer.MIN_VALUE;
         int mxY = Integer.MIN_VALUE;
         int mxZ = Integer.MIN_VALUE;
         long sx = 0L;
         long sy = 0L;
         long sz = 0L;

         for (GeodeChecker.BlockEntry be : blocks) {
            if (be.isBudding()) {
               b++;
            }

            if (be.isCluster()) {
               c++;
            }

            mnX = Math.min(mnX, be.x);
            mnY = Math.min(mnY, be.y);
            mnZ = Math.min(mnZ, be.z);
            mxX = Math.max(mxX, be.x);
            mxY = Math.max(mxY, be.y);
            mxZ = Math.max(mxZ, be.z);
            sx += be.x;
            sy += be.y;
            sz += be.z;
         }

         this.buddingCount = b;
         this.clusterCount = c;
         this.minX = mnX;
         this.minY = mnY;
         this.minZ = mnZ;
         this.maxX = mxX;
         this.maxY = mxY;
         this.maxZ = mxZ;
         this.centerX = (double)sx / this.blockCount;
         this.centerY = (double)sy / this.blockCount;
         this.centerZ = (double)sz / this.blockCount;
      }
   }
}
