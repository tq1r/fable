package dev.fable.client.world.evidence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class ChunkEvidenceResult {
   public final String dimension;
   public final int chunkX;
   public final int chunkZ;
   public final List<Evidence> evidence;
   public int score;
   public long analyzedAt;
   public boolean valid;

   public ChunkEvidenceResult(String dimension, int chunkX, int chunkZ) {
      this.dimension = dimension;
      this.chunkX = chunkX;
      this.chunkZ = chunkZ;
      this.evidence = new ArrayList<>();
      this.score = 0;
      this.analyzedAt = System.currentTimeMillis();
      this.valid = true;
   }

   public void addEvidence(Evidence ev) {
      this.evidence.add(ev);
      this.score = this.score + ev.weight;
   }

   public int getWeightForType(EvidenceType type) {
      int total = 0;

      for (Evidence ev : this.evidence) {
         if (ev.type == type) {
            total += ev.weight;
         }
      }

      return total;
   }

   public int getCountForType(EvidenceType type) {
      int count = 0;

      for (Evidence ev : this.evidence) {
         if (ev.type == type) {
            count++;
         }
      }

      return count;
   }

   public List<EvidenceType> getPresentTypes() {
      List<EvidenceType> types = new ArrayList<>();

      for (Evidence ev : this.evidence) {
         if (!types.contains(ev.type)) {
            types.add(ev.type);
         }
      }

      return types;
   }

   public EvidenceType getStrongestType() {
      if (this.evidence.isEmpty()) {
         return null;
      }

      Map<EvidenceType, Integer> weights = new HashMap<>();

      for (Evidence ev : this.evidence) {
         weights.merge(ev.type, ev.weight, Integer::sum);
      }

      EvidenceType strongest = null;
      int max = 0;

      for (Entry<EvidenceType, Integer> e : weights.entrySet()) {
         if (e.getValue() > max) {
            max = e.getValue();
            strongest = e.getKey();
         }
      }

      return strongest;
   }

   public void invalidate() {
      this.valid = false;
   }

   public long getAgeMs() {
      return System.currentTimeMillis() - this.analyzedAt;
   }

   public static String cacheKey(String dim, int cx, int cz) {
      return dim + ":" + cx + ":" + cz;
   }

   public String cacheKey() {
      return cacheKey(this.dimension, this.chunkX, this.chunkZ);
   }
}
