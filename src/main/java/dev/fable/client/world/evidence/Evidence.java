package dev.fable.client.world.evidence;

public final class Evidence {
   public final EvidenceType type;
   public final int x;
   public final int y;
   public final int z;
   public final int chunkX;
   public final int chunkZ;
   public final String dimension;
   public final int weight;
   public final String description;
   public final long timestamp;

   public Evidence(EvidenceType type, int x, int y, int z, int chunkX, int chunkZ, String dimension, int weight, String description) {
      this.type = type;
      this.x = x;
      this.y = y;
      this.z = z;
      this.chunkX = chunkX;
      this.chunkZ = chunkZ;
      this.dimension = dimension;
      this.weight = weight;
      this.description = description;
      this.timestamp = System.currentTimeMillis();
   }

   public boolean isUnderground() {
      return this.y < 0;
   }

   @Override
   public String toString() {
      return this.type.getDisplayName() + " at " + this.x + "," + this.y + "," + this.z + " (" + this.description + ", w=" + this.weight + ")";
   }
}
