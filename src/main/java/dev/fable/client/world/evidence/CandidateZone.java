package dev.fable.client.world.evidence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public final class CandidateZone {
   public String dimension;
   public double centerX;
   public double centerY;
   public double centerZ;
   public int score;
   public double confidence;
   public final List<Evidence> evidence;
   public final Set<Long> chunks;
   public long firstSeen;
   public long lastUpdated;
   private static final int TYPE_SCORE_CAP = 25;
   private static final double DIMINISHING_EXP = 0.6;

   private CandidateZone(String dimension) {
      this.dimension = dimension;
      this.evidence = new ArrayList<>();
      this.chunks = new HashSet<>();
      this.firstSeen = System.currentTimeMillis();
      this.lastUpdated = this.firstSeen;
   }

   public static CandidateZone fromCluster(String dimension, List<ChunkEvidenceResult> cluster) {
      CandidateZone zone = new CandidateZone(dimension);

      for (ChunkEvidenceResult r : cluster) {
         zone.chunks.add(chunkKey(r.chunkX, r.chunkZ));

         for (Evidence ev : r.evidence) {
            zone.evidence.add(ev);
         }
      }

      zone.recalculate();
      return zone;
   }

   public boolean isNear(double x, double y, double z, double mergeDistance) {
      double dx = this.centerX - x;
      double dy = this.centerY - y;
      double dz = this.centerZ - z;
      return dx * dx + dy * dy + dz * dz <= mergeDistance * mergeDistance;
   }

   public boolean containsChunk(int cx, int cz) {
      return this.chunks.contains(chunkKey(cx, cz));
   }

   public void recalculate() {
      if (this.evidence.isEmpty()) {
         this.score = 0;
         this.confidence = 0.0;
      } else {
         Map<EvidenceType, Integer> typeCounts = new HashMap<>();
         Map<EvidenceType, Integer> typeWeights = new HashMap<>();
         double sumX = 0.0;
         double sumY = 0.0;
         double sumZ = 0.0;
         int totalWeight = 0;

         for (Evidence ev : this.evidence) {
            int w = ev.weight;
            if (ev.isUnderground()) {
               w = (int)(w * 1.4);
            }

            typeCounts.merge(ev.type, 1, Integer::sum);
            typeWeights.merge(ev.type, w, Integer::sum);
            sumX += ev.x * w;
            sumY += ev.y * w;
            sumZ += ev.z * w;
            totalWeight += w;
         }

         if (totalWeight > 0) {
            this.centerX = sumX / totalWeight;
            this.centerY = sumY / totalWeight;
            this.centerZ = sumZ / totalWeight;
         }

         int rawScore = 0;

         for (Entry<EvidenceType, Integer> e : typeCounts.entrySet()) {
            int count = e.getValue();
            int baseWeight = typeWeights.get(e.getKey()) / Math.max(1, count);
            double diminished = Math.pow(count, 0.6) * baseWeight;
            int typeScore = (int)Math.min(25.0, diminished);
            rawScore += typeScore;
         }

         int typeCount = typeCounts.size();
         int chunkCount = this.chunks.size();
         int diversityBonus = (typeCount - 1) * 4;
         int spanBonus = Math.min(15, (chunkCount - 1) * 3);
         this.score = rawScore + diversityBonus + spanBonus;
         double diversityConf = Math.min(0.5, typeCount * 0.12);
         double countConf = Math.min(0.3, this.evidence.size() * 0.04);
         double spanConf = Math.min(0.2, chunkCount * 0.04);
         this.confidence = Math.min(1.0, diversityConf + countConf + spanConf);
         this.lastUpdated = System.currentTimeMillis();
      }
   }

   public Map<EvidenceType, Integer> getScoreBreakdown() {
      Map<EvidenceType, Integer> breakdown = new HashMap<>();
      Map<EvidenceType, Integer> counts = new HashMap<>();
      Map<EvidenceType, Integer> weights = new HashMap<>();

      for (Evidence ev : this.evidence) {
         int w = ev.isUnderground() ? (int)(ev.weight * 1.4) : ev.weight;
         counts.merge(ev.type, 1, Integer::sum);
         weights.merge(ev.type, w, Integer::sum);
      }

      for (Entry<EvidenceType, Integer> e : counts.entrySet()) {
         int count = e.getValue();
         int baseWeight = weights.get(e.getKey()) / Math.max(1, count);
         double diminished = Math.pow(count, 0.6) * baseWeight;
         breakdown.put(e.getKey(), (int)Math.min(25.0, diminished));
      }

      return breakdown;
   }

   public Map<EvidenceType, Integer> getTypeCounts() {
      Map<EvidenceType, Integer> counts = new HashMap<>();

      for (Evidence ev : this.evidence) {
         counts.merge(ev.type, 1, Integer::sum);
      }

      return counts;
   }

   public EvidenceType getStrongestEvidenceType() {
      Map<EvidenceType, Integer> breakdown = this.getScoreBreakdown();
      EvidenceType strongest = null;
      int max = 0;

      for (Entry<EvidenceType, Integer> e : breakdown.entrySet()) {
         if (e.getValue() > max) {
            max = e.getValue();
            strongest = e.getKey();
         }
      }

      return strongest;
   }

   public String getLabel() {
      if (this.score >= 60 && this.confidence >= 0.6) {
         return "Major Base";
      } else if (this.score >= 40 && this.confidence >= 0.45) {
         return "Large Base";
      } else if (this.score >= 25 && this.confidence >= 0.3) {
         return "Likely Base";
      } else {
         return this.score >= 15 ? "Possible Base" : "Suspicious Activity";
      }
   }

   public int getColor() {
      if (this.score >= 40 && this.confidence >= 0.45) {
         return -1096636;
      } else if (this.score >= 25 && this.confidence >= 0.3) {
         return -278748;
      } else {
         return this.score >= 15 ? -5721441 : -5723984;
      }
   }

   public String getExplanation() {
      Map<EvidenceType, Integer> counts = this.getTypeCounts();
      StringBuilder sb = new StringBuilder();
      sb.append(this.evidence.size()).append(" evidence in ").append(this.chunks.size()).append(" chunks: ");
      boolean first = true;

      for (Entry<EvidenceType, Integer> e : counts.entrySet().stream().sorted((a, b) -> Integer.compare(b.getValue(), a.getValue())).toList()) {
         if (!first) {
            sb.append(", ");
         }

         first = false;
         sb.append(e.getValue()).append(" ").append(e.getKey().getDisplayName());
      }

      return sb.toString();
   }

   private static long chunkKey(int x, int z) {
      return (long)x << 32 | z & 4294967295L;
   }
}
