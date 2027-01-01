package com.bagel.client.world.evidence;

import com.bagel.client.BagelClient;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_2806;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_638;

public final class EvidenceEngine {
   private static EvidenceEngine instance;
   private final Map<String, ChunkEvidenceResult> cache = new LinkedHashMap<>(64, 0.75F, true);
   private final ArrayDeque<long[]> scanQueue = new ArrayDeque<>();
   private final Set<Long> queuedKeys = new HashSet<>();
   private List<CandidateZone> candidates = new ArrayList<>();
   private final Set<Long> dirtyChunks = new HashSet<>();
   private class_638 currentWorld;
   private String currentDimension = "";
   private int scanBudget = 4;
   private int scanRange = 8;
   private int mergeDistance = 64;
   private int minCandidateScore = 15;
   private int maxRetained = 256;
   private int maxCandidates = 50;
   private boolean enabled = false;
   private long lastFullScanMs = 0L;
   private static final long RESCAN_INTERVAL_MS = 5000L;
   private static final long CANDIDATE_REBUILD_INTERVAL_MS = 1000L;
   private long lastCandidateRebuildMs = 0L;

   private EvidenceEngine() {
   }

   public static EvidenceEngine getInstance() {
      if (instance == null) {
         instance = new EvidenceEngine();
      }

      return instance;
   }

   public void enable() {
      this.enabled = true;
   }

   public void disable() {
      this.enabled = false;
      this.scanQueue.clear();
      this.queuedKeys.clear();
      this.dirtyChunks.clear();
   }

   public boolean isActive() {
      return this.enabled;
   }

   public void markDirty(int cx, int cz) {
      this.dirtyChunks.add((long)cx << 32 | cz & 4294967295L);
   }

   public void markDirty(long chunkKey) {
      this.dirtyChunks.add(chunkKey);
   }

   public void tick(class_638 world) {
      if (this.enabled && world != null) {
         if (world != this.currentWorld) {
            this.currentWorld = world;
            this.currentDimension = this.getDimensionKey(world);
            this.cache.clear();
            this.candidates = new ArrayList<>();
            this.scanQueue.clear();
            this.queuedKeys.clear();
            this.dirtyChunks.clear();
         }

         this.processQueue(world);
         long now = System.currentTimeMillis();
         if (now - this.lastFullScanMs > 5000L) {
            this.lastFullScanMs = now;
            this.enqueueNearbyChunks(world);
         }

         if (!this.dirtyChunks.isEmpty()) {
            for (long key : this.dirtyChunks) {
               int cx = (int)(key >> 32);
               int cz = (int)(key & 4294967295L);
               String cacheKey = ChunkEvidenceResult.cacheKey(this.currentDimension, cx, cz);
               ChunkEvidenceResult cached = this.cache.get(cacheKey);
               if (cached != null) {
                  cached.invalidate();
               }

               if (this.queuedKeys.add(key)) {
                  this.scanQueue.add(new long[]{cx, cz});
               }
            }

            this.dirtyChunks.clear();
         }

         if (now - this.lastCandidateRebuildMs > 1000L) {
            this.lastCandidateRebuildMs = now;
            this.rebuildCandidates();
         }

         this.enforceMaxRetained();
      }
   }

   private void enqueueNearbyChunks(class_638 world) {
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 != null) {
         int pcx = class_3532.method_15357(mc.field_1724.method_23317()) >> 4;
         int pcz = class_3532.method_15357(mc.field_1724.method_23321()) >> 4;

         for (int r = 0; r <= this.scanRange; r++) {
            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                     int cx = pcx + dx;
                     int cz = pcz + dz;
                     long key = (long)cx << 32 | cz & 4294967295L;
                     if (!this.queuedKeys.contains(key)) {
                        String cacheKey = ChunkEvidenceResult.cacheKey(this.currentDimension, cx, cz);
                        ChunkEvidenceResult cached = this.cache.get(cacheKey);
                        if ((cached == null || !cached.valid || cached.getAgeMs() >= 5000L)
                           && world.method_8402(cx, cz, class_2806.field_12803, false) instanceof class_2818) {
                           this.scanQueue.add(new long[]{cx, cz});
                           this.queuedKeys.add(key);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void processQueue(class_638 world) {
      int processed = 0;

      while (!this.scanQueue.isEmpty() && processed < this.scanBudget) {
         long[] entry = this.scanQueue.poll();
         int cx = (int)entry[0];
         int cz = (int)entry[1];
         this.queuedKeys.remove((long)cx << 32 | cz & 4294967295L);
         if (world.method_8402(cx, cz, class_2806.field_12803, false) instanceof class_2818) {
            class_2818 chunk = (class_2818)world.method_8402(cx, cz, class_2806.field_12803, false);
            ChunkEvidenceResult result = this.analyzeChunk(chunk, cx, cz, this.currentDimension);
            this.cache.put(result.cacheKey(), result);
            processed++;
         }
      }
   }

   private ChunkEvidenceResult analyzeChunk(class_2818 chunk, int cx, int cz, String dimension) {
      ChunkEvidenceResult result = new ChunkEvidenceResult(dimension, cx, cz);
      int baseX = cx << 4;
      int baseZ = cz << 4;

      for (Entry<class_2338, class_2586> entry : chunk.method_12214().entrySet()) {
         class_2338 pos = entry.getKey();
         class_2586 be = entry.getValue();

         class_2248 block;
         try {
            block = be.method_11010().method_26204();
         } catch (Exception e) {
            continue;
         }

         Evidence ev = this.classifyBlockEntity(block, pos, cx, cz, dimension);
         if (ev != null) {
            result.addEvidence(ev);
         }
      }

      int bottomY = this.worldBottomY();
      int topY = bottomY + this.worldHeight();

      for (int x = 0; x < 16; x += 2) {
         for (int z = 0; z < 16; z += 2) {
            for (int y = bottomY; y < topY; y += 2) {
               class_2338 pos = new class_2338(baseX + x, y, baseZ + z);

               class_2248 block;
               int luminance;
               try {
                  class_2680 state = chunk.method_8320(pos);
                  block = state.method_26204();
                  luminance = state.method_26213();
               } catch (Exception e) {
                  continue;
               }

               if (isSuspiciousBlock(block)) {
                  result.addEvidence(
                     new Evidence(
                        EvidenceType.SUSPICIOUS_BLOCK,
                        pos.method_10263(),
                        pos.method_10264(),
                        pos.method_10260(),
                        cx,
                        cz,
                        dimension,
                        1,
                        block.method_9518().getString()
                     )
                  );
               }

               if (luminance >= 7 && !isNaturalLight(block)) {
                  result.addEvidence(
                     new Evidence(
                        EvidenceType.ARTIFICIAL_LIGHT,
                        pos.method_10263(),
                        pos.method_10264(),
                        pos.method_10260(),
                        cx,
                        cz,
                        dimension,
                        2,
                        "Light " + luminance + " (" + block.method_9518().getString() + ")"
                     )
                  );
               }
            }
         }
      }

      int beCount = chunk.method_12214().size();
      if (beCount >= 3) {
         result.addEvidence(new Evidence(EvidenceType.DENSITY, baseX + 8, 64, baseZ + 8, cx, cz, dimension, Math.min(beCount, 20), beCount + " block entities"));
      }

      int undergroundStorage = 0;
      int undergroundLights = 0;
      int undergroundWork = 0;

      for (Evidence ev : result.evidence) {
         if (ev.isUnderground()) {
            switch (ev.type) {
               case STORAGE:
                  undergroundStorage++;
                  break;
               case ARTIFICIAL_LIGHT:
                  undergroundLights++;
                  break;
               case WORKSTATION:
                  undergroundWork++;
            }
         }
      }

      if (undergroundStorage + undergroundLights + undergroundWork >= 2) {
         int weight = undergroundStorage * 3 + undergroundLights * 2 + undergroundWork * 2;
         result.addEvidence(
            new Evidence(
               EvidenceType.UNDERGROUND,
               baseX + 8,
               -32,
               baseZ + 8,
               cx,
               cz,
               dimension,
               Math.min(weight, 25),
               "UG: " + undergroundStorage + "S/" + undergroundLights + "L/" + undergroundWork + "W"
            )
         );
      }

      return result;
   }

   private void rebuildCandidates() {
      List<ChunkEvidenceResult> validResults = new ArrayList<>();

      for (ChunkEvidenceResult r : this.cache.values()) {
         if (r.valid && r.score >= this.minCandidateScore) {
            validResults.add(r);
         }
      }

      if (validResults.isEmpty()) {
         if (!this.candidates.isEmpty()) {
            this.candidates = new ArrayList<>();
         }
      } else {
         int n = validResults.size();
         int[] parent = new int[n];
         int i = 0;

         while (i < n) {
            parent[i] = i++;
         }

         Map<Long, Integer> chunkIndex = new HashMap<>();

         for (int ix = 0; ix < n; ix++) {
            ChunkEvidenceResult r = validResults.get(ix);
            chunkIndex.put((long)r.chunkX << 32 | r.chunkZ & 4294967295L, ix);
         }

         for (int ix = 0; ix < n; ix++) {
            ChunkEvidenceResult r = validResults.get(ix);

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  if (dx != 0 || dz != 0) {
                     long key = (long)(r.chunkX + dx) << 32 | r.chunkZ + dz & 4294967295L;
                     Integer j = chunkIndex.get(key);
                     if (j != null) {
                        ChunkEvidenceResult other = validResults.get(j);
                        double bcx = (r.chunkX << 4) + 8;
                        double bcz = (r.chunkZ << 4) + 8;
                        double ocx = (other.chunkX << 4) + 8;
                        double ocz = (other.chunkZ << 4) + 8;
                        double ddx = bcx - ocx;
                        double ddz = bcz - ocz;
                        if (ddx * ddx + ddz * ddz <= (double)this.mergeDistance * this.mergeDistance) {
                           union(parent, ix, j);
                        }
                     }
                  }
               }
            }
         }

         Map<Integer, List<ChunkEvidenceResult>> clusters = new HashMap<>();

         for (int ix = 0; ix < n; ix++) {
            clusters.computeIfAbsent(find(parent, ix), k -> new ArrayList<>()).add(validResults.get(ix));
         }

         List<CandidateZone> fresh = new ArrayList<>(clusters.size());

         for (List<ChunkEvidenceResult> cluster : clusters.values()) {
            CandidateZone zone = CandidateZone.fromCluster(this.currentDimension, cluster);
            if (zone.score >= this.minCandidateScore) {
               fresh.add(zone);
            }
         }

         fresh.sort((a, b) -> Integer.compare(b.score, a.score));
         if (fresh.size() > this.maxCandidates) {
            fresh = fresh.subList(0, this.maxCandidates);
         }

         this.candidates = new ArrayList<>(fresh);
      }
   }

   private static int find(int[] parent, int x) {
      while (parent[x] != x) {
         parent[x] = parent[parent[x]];
         x = parent[x];
      }

      return x;
   }

   private static void union(int[] parent, int a, int b) {
      int ra = find(parent, a);
      int rb = find(parent, b);
      if (ra != rb) {
         parent[ra] = rb;
      }
   }

   private void enforceMaxRetained() {
      if (this.cache.size() > this.maxRetained) {
         Iterator<Entry<String, ChunkEvidenceResult>> it = this.cache.entrySet().iterator();

         for (int toRemove = this.cache.size() - this.maxRetained; it.hasNext() && toRemove > 0; toRemove--) {
            it.next();
            it.remove();
         }
      }
   }

   public ChunkEvidenceResult getResult(int cx, int cz) {
      return this.cache.get(ChunkEvidenceResult.cacheKey(this.currentDimension, cx, cz));
   }

   public List<Evidence> getStorageEvidence() {
      List<Evidence> out = new ArrayList<>();

      for (ChunkEvidenceResult r : this.cache.values()) {
         if (r.valid) {
            for (Evidence ev : r.evidence) {
               if (ev.type == EvidenceType.STORAGE) {
                  out.add(ev);
               }
            }
         }
      }

      return out;
   }

   public List<Evidence> getLightEvidence() {
      List<Evidence> out = new ArrayList<>();

      for (ChunkEvidenceResult r : this.cache.values()) {
         if (r.valid) {
            for (Evidence ev : r.evidence) {
               if (ev.type == EvidenceType.ARTIFICIAL_LIGHT) {
                  out.add(ev);
               }
            }
         }
      }

      return out;
   }

   public List<CandidateZone> getCandidates() {
      List<CandidateZone> result = new ArrayList<>();

      for (CandidateZone c : this.candidates) {
         if (c.dimension.equals(this.currentDimension)) {
            result.add(c);
         }
      }

      return result;
   }

   public int getCacheSize() {
      return this.cache.size();
   }

   public int getQueueSize() {
      return this.scanQueue.size();
   }

   public int getCandidateCount() {
      return this.candidates.size();
   }

   public int getDirtyCount() {
      return this.dirtyChunks.size();
   }

   public String getCurrentDimension() {
      return this.currentDimension;
   }

   public void setScanRange(int r) {
      this.scanRange = r;
   }

   public void setMergeDistance(int d) {
      this.mergeDistance = d;
   }

   public void setMinCandidateScore(int s) {
      this.minCandidateScore = s;
   }

   public void setMaxRetained(int m) {
      this.maxRetained = Math.max(16, m);
   }

   public static boolean isStorageBlock(class_2248 block) {
      return block == class_2246.field_10034
         || block == class_2246.field_10380
         || block == class_2246.field_16328
         || block == class_2246.field_10443
         || block == class_2246.field_10312
         || block == class_2246.field_10200
         || block == class_2246.field_10228
         || block.toString().contains("shulker");
   }

   public static boolean isWorkstation(class_2248 block) {
      return block == class_2246.field_9980
         || block == class_2246.field_10181
         || block == class_2246.field_16333
         || block == class_2246.field_16334
         || block == class_2246.field_10333
         || block == class_2246.field_10485
         || block == class_2246.field_10535
         || block == class_2246.field_10105
         || block == class_2246.field_10414
         || block == class_2246.field_16329
         || block == class_2246.field_16330
         || block == class_2246.field_16331
         || block == class_2246.field_16336
         || block == class_2246.field_10083
         || block == class_2246.field_16335
         || block == class_2246.field_16337;
   }

   public static boolean isSuspiciousBlock(class_2248 block) {
      if (isStorageBlock(block)) {
         return false;
      } else if (isWorkstation(block)) {
         return false;
      } else if (block.toString().contains("bed")) {
         return false;
      } else {
         return block == class_2246.field_10260
            ? false
            : block == class_2246.field_10375
               || block == class_2246.field_16332
               || block == class_2246.field_10223
               || block == class_2246.field_10179
               || block == class_2246.field_10593
               || block == class_2246.field_23261
               || block == class_2246.field_23152
               || block == class_2246.field_10398
               || block == class_2246.field_10525
               || block == class_2246.field_10465
               || block == class_2246.field_10008
               || block == class_2246.field_10560
               || block == class_2246.field_10615
               || block == class_2246.field_10282
               || block == class_2246.field_10081;
      }
   }

   public static boolean isNaturalLight(class_2248 block) {
      return block == class_2246.field_10164
         || block == class_2246.field_28411
         || block == class_2246.field_22122
         || block == class_2246.field_10174
         || block == class_2246.field_10092
         || block == class_2246.field_10036
         || block == class_2246.field_22089
         || block == class_2246.field_10027
         || block == class_2246.field_10613
         || block == class_2246.field_10455
         || block == class_2246.field_10251
         || block == class_2246.field_10559
         || block == class_2246.field_10171
         || block == class_2246.field_22423;
   }

   public static int getBlockWeight(class_2248 block) {
      if (block == class_2246.field_10443) {
         return 5;
      } else if (block.toString().contains("shulker")) {
         return 5;
      } else if (block == class_2246.field_10034 || block == class_2246.field_10380) {
         return 4;
      } else if (block == class_2246.field_16328) {
         return 3;
      } else if (block == class_2246.field_10333 || block == class_2246.field_10485) {
         return 3;
      } else if (block == class_2246.field_10181 || block == class_2246.field_16333 || block == class_2246.field_16334) {
         return 2;
      } else if (block == class_2246.field_9980 || block == class_2246.field_16329) {
         return 2;
      } else if (block == class_2246.field_10535 || block == class_2246.field_10105 || block == class_2246.field_10414) {
         return 2;
      } else if (block == class_2246.field_10312 || block == class_2246.field_10200 || block == class_2246.field_10228) {
         return 2;
      } else if (block == class_2246.field_10260) {
         return 8;
      } else if (block.toString().contains("bed")) {
         return 3;
      } else if (block == class_2246.field_16330) {
         return 1;
      } else if (block == class_2246.field_16332) {
         return 1;
      } else if (block == class_2246.field_10223) {
         return 1;
      } else if (block == class_2246.field_10179) {
         return 1;
      } else if (block == class_2246.field_10593) {
         return 1;
      } else if (block == class_2246.field_10375) {
         return 2;
      } else if (block == class_2246.field_23261) {
         return 2;
      } else {
         return block == class_2246.field_10398 ? 3 : 0;
      }
   }

   public static String getBlockName(class_2248 block) {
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
      } else if (block == class_2246.field_10181) {
         return "Furnace";
      } else if (block == class_2246.field_16333) {
         return "Blast Furnace";
      } else if (block == class_2246.field_16334) {
         return "Smoker";
      } else if (block == class_2246.field_10333) {
         return "Brewing Stand";
      } else if (block == class_2246.field_10485) {
         return "Enchanting Table";
      } else if (block == class_2246.field_10535) {
         return "Anvil";
      } else {
         return block == class_2246.field_9980 ? "Crafting Table" : block.method_9518().getString();
      }
   }

   private Evidence classifyBlockEntity(class_2248 block, class_2338 pos, int cx, int cz, String dim) {
      int weight = getBlockWeight(block);
      if (weight == 0) {
         return null;
      }

      EvidenceType type;
      String desc;
      if (block == class_2246.field_10260) {
         type = EvidenceType.UTILITY;
         desc = "Spawner";
         weight = 8;
      } else if (isStorageBlock(block)) {
         type = EvidenceType.STORAGE;
         desc = getBlockName(block);
      } else if (isWorkstation(block)) {
         type = EvidenceType.WORKSTATION;
         desc = getBlockName(block);
      } else if (block.toString().contains("bed")) {
         type = EvidenceType.BED;
         desc = "Bed";
         weight = 3;
      } else {
         if (!isSuspiciousBlock(block)) {
            return null;
         }

         type = EvidenceType.SUSPICIOUS_BLOCK;
         desc = getBlockName(block);
      }

      return new Evidence(type, pos.method_10263(), pos.method_10264(), pos.method_10260(), cx, cz, dim, weight, desc);
   }

   private int worldBottomY() {
      try {
         return BagelClient.MC.field_1687.method_31607();
      } catch (Exception e) {
         return -64;
      }
   }

   private int worldHeight() {
      try {
         return BagelClient.MC.field_1687.method_31605();
      } catch (Exception e) {
         return 384;
      }
   }

   private String getDimensionKey(class_638 world) {
      try {
         return world.method_27983().method_29177().toString();
      } catch (Exception e) {
         return "unknown";
      }
   }
}
