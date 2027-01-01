package com.bagel.client.world.evidence;

public enum EvidenceType {
   STORAGE("Storage", -14494738),
   BED("Bed", -1096636),
   WORKSTATION("Workstation", -278748),
   UTILITY("Utility", -5723984),
   ARTIFICIAL_LIGHT("Light", -1529803),
   SUSPICIOUS_BLOCK("Suspicious", -3839138),
   DENSITY("Density", -7643914),
   UNDERGROUND("Underground", -12877066),
   PLAYER_ACTIVITY("Activity", -15681151),
   OTHER("Other", -9208960);

   private final String displayName;
   private final int color;

   EvidenceType(String displayName, int color) {
      this.displayName = displayName;
      this.color = color;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getColor() {
      return this.color;
   }
}
