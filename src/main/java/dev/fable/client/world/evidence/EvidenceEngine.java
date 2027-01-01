package dev.fable.client.world.evidence;

import dev.fable.client.FableClient;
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
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.world.ClientWorld;

public final class EvidenceEngine {
   private static EvidenceEngine instance;
   private final Map<String, ChunkEvidenceResult> cache = new LinkedHashMap<>(64, 0.75F, true);
   private final ArrayDeque<long[]> scanQueue = new ArrayDeque<>();
   private final Set<Long> queuedKeys = new HashSet<>();
   private List<CandidateZone> candidates = new ArrayList<>();
   private final Set<Long> dirtyChunks = new HashSet<>();
   private ClientWorld currentWorld;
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

   public void tick(ClientWorld world) {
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

   private void enqueueNearbyChunks(ClientWorld world) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null) {
         int pcx = MathHelper.floor(mc.player.getX()) >> 4;
         int pcz = MathHelper.floor(mc.player.getZ()) >> 4;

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
                           && world.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof WorldChunk) {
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

   private void processQueue(ClientWorld world) {
      int processed = 0;

      while (!this.scanQueue.isEmpty() && processed < this.scanBudget) {
         long[] entry = this.scanQueue.poll();
         int cx = (int)entry[0];
         int cz = (int)entry[1];
         this.queuedKeys.remove((long)cx << 32 | cz & 4294967295L);
         if (world.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof WorldChunk) {
            WorldChunk chunk = (WorldChunk)world.getChunk(cx, cz, ChunkStatus.FULL, false);
            ChunkEvidenceResult result = this.analyzeChunk(chunk, cx, cz, this.currentDimension);
            this.cache.put(result.cacheKey(), result);
            processed++;
         }
      }
   }

   private ChunkEvidenceResult analyzeChunk(WorldChunk chunk, int cx, int cz, String dimension) {
      ChunkEvidenceResult result = new ChunkEvidenceResult(dimension, cx, cz);
      int baseX = cx << 4;
      int baseZ = cz << 4;

      for (Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
         BlockPos pos = entry.getKey();
         BlockEntity be = entry.getValue();

         Block block;
         try {
            block = be.getCachedState().getBlock();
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
               BlockPos pos = new BlockPos(baseX + x, y, baseZ + z);

               Block block;
               int luminance;
               try {
                  BlockState state = chunk.getBlockState(pos);
                  block = state.getBlock();
                  luminance = state.getLuminance();
               } catch (Exception e) {
                  continue;
               }

               if (isSuspiciousBlock(block)) {
                  result.addEvidence(
                     new Evidence(
                        EvidenceType.SUSPICIOUS_BLOCK,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        cx,
                        cz,
                        dimension,
                        1,
                        block.getName().getString()
                     )
                  );
               }

               if (luminance >= 7 && !isNaturalLight(block)) {
                  result.addEvidence(
                     new Evidence(
                        EvidenceType.ARTIFICIAL_LIGHT,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        cx,
                        cz,
                        dimension,
                        2,
                        "Light " + luminance + " (" + block.getName().getString() + ")"
                     )
                  );
               }
            }
         }
      }

      int beCount = chunk.getBlockEntities().size();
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

   public static boolean isStorageBlock(Block block) {
      return block == Blocks.CHEST
         || block == Blocks.TRAPPED_CHEST
         || block == Blocks.BARREL
         || block == Blocks.ENDER_CHEST
         || block == Blocks.HOPPER
         || block == Blocks.DISPENSER
         || block == Blocks.DROPPER
         || block.toString().contains("shulker");
   }

   public static boolean isWorkstation(Block block) {
      return block == Blocks.CRAFTING_TABLE
         || block == Blocks.FURNACE
         || block == Blocks.BLAST_FURNACE
         || block == Blocks.SMOKER
         || block == Blocks.BREWING_STAND
         || block == Blocks.ENCHANTING_TABLE
         || block == Blocks.ANVIL
         || block == Blocks.CHIPPED_ANVIL
         || block == Blocks.DAMAGED_ANVIL
         || block == Blocks.SMITHING_TABLE
         || block == Blocks.LECTERN
         || block == Blocks.FLETCHING_TABLE
         || block == Blocks.CARTOGRAPHY_TABLE
         || block == Blocks.LOOM
         || block == Blocks.STONECUTTER
         || block == Blocks.GRINDSTONE;
   }

   public static boolean isSuspiciousBlock(Block block) {
      if (isStorageBlock(block)) {
         return false;
      } else if (isWorkstation(block)) {
         return false;
      } else if (block.toString().contains("bed")) {
         return false;
      } else {
         return block == Blocks.SPAWNER
            ? false
            : block == Blocks.TNT
               || block == Blocks.BELL
               || block == Blocks.JUKEBOX
               || block == Blocks.NOTE_BLOCK
               || block == Blocks.CAULDRON
               || block == Blocks.LODESTONE
               || block == Blocks.RESPAWN_ANCHOR
               || block == Blocks.END_PORTAL_FRAME
               || block == Blocks.COMMAND_BLOCK
               || block == Blocks.STRUCTURE_BLOCK
               || block == Blocks.MOVING_PISTON
               || block == Blocks.PISTON
               || block == Blocks.STICKY_PISTON
               || block == Blocks.OBSERVER
               || block == Blocks.DRAGON_EGG;
      }
   }

   public static boolean isNaturalLight(Block block) {
      return block == Blocks.LAVA
         || block == Blocks.GLOW_LICHEN
         || block == Blocks.SHROOMLIGHT
         || block == Blocks.SEA_LANTERN
         || block == Blocks.MAGMA_BLOCK
         || block == Blocks.FIRE
         || block == Blocks.SOUL_FIRE
         || block == Blocks.END_PORTAL
         || block == Blocks.END_GATEWAY
         || block == Blocks.END_ROD
         || block == Blocks.BROWN_MUSHROOM
         || block == Blocks.RED_MUSHROOM
         || block == Blocks.GLOWSTONE
         || block == Blocks.CRYING_OBSIDIAN;
   }

   public static int getBlockWeight(Block block) {
      if (block == Blocks.ENDER_CHEST) {
         return 5;
      } else if (block.toString().contains("shulker")) {
         return 5;
      } else if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) {
         return 4;
      } else if (block == Blocks.BARREL) {
         return 3;
      } else if (block == Blocks.BREWING_STAND || block == Blocks.ENCHANTING_TABLE) {
         return 3;
      } else if (block == Blocks.FURNACE || block == Blocks.BLAST_FURNACE || block == Blocks.SMOKER) {
         return 2;
      } else if (block == Blocks.CRAFTING_TABLE || block == Blocks.SMITHING_TABLE) {
         return 2;
      } else if (block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL) {
         return 2;
      } else if (block == Blocks.HOPPER || block == Blocks.DISPENSER || block == Blocks.DROPPER) {
         return 2;
      } else if (block == Blocks.SPAWNER) {
         return 8;
      } else if (block.toString().contains("bed")) {
         return 3;
      } else if (block == Blocks.LECTERN) {
         return 1;
      } else if (block == Blocks.BELL) {
         return 1;
      } else if (block == Blocks.JUKEBOX) {
         return 1;
      } else if (block == Blocks.NOTE_BLOCK) {
         return 1;
      } else if (block == Blocks.CAULDRON) {
         return 1;
      } else if (block == Blocks.TNT) {
         return 2;
      } else if (block == Blocks.LODESTONE) {
         return 2;
      } else {
         return block == Blocks.END_PORTAL_FRAME ? 3 : 0;
      }
   }

   public static String getBlockName(Block block) {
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
      } else if (block == Blocks.FURNACE) {
         return "Furnace";
      } else if (block == Blocks.BLAST_FURNACE) {
         return "Blast Furnace";
      } else if (block == Blocks.SMOKER) {
         return "Smoker";
      } else if (block == Blocks.BREWING_STAND) {
         return "Brewing Stand";
      } else if (block == Blocks.ENCHANTING_TABLE) {
         return "Enchanting Table";
      } else if (block == Blocks.ANVIL) {
         return "Anvil";
      } else {
         return block == Blocks.CRAFTING_TABLE ? "Crafting Table" : block.getName().getString();
      }
   }

   private Evidence classifyBlockEntity(Block block, BlockPos pos, int cx, int cz, String dim) {
      int weight = getBlockWeight(block);
      if (weight == 0) {
         return null;
      }

      EvidenceType type;
      String desc;
      if (block == Blocks.SPAWNER) {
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

      return new Evidence(type, pos.getX(), pos.getY(), pos.getZ(), cx, cz, dim, weight, desc);
   }

   private int worldBottomY() {
      try {
         return FableClient.MC.world.getBottomY();
      } catch (Exception e) {
         return -64;
      }
   }

   private int worldHeight() {
      try {
         return FableClient.MC.world.getHeight();
      } catch (Exception e) {
         return 384;
      }
   }

   private String getDimensionKey(ClientWorld world) {
      try {
         return world.getRegistryKey().getValue().toString();
      } catch (Exception e) {
         return "unknown";
      }
   }
}
