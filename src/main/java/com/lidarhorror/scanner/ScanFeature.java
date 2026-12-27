package com.lidarhorror.scanner;

public enum ScanFeature {
   FULL("full_scan", 1, -8860238),
   SPHERE("sphere_scan", 3, -881819);

   public final String id;
   public final int componentTier;
   public final int color;

   private ScanFeature(String id, int componentTier, int color) {
      this.id = id;
      this.componentTier = componentTier;
      this.color = color;
   }

   public int slot() {
      return this == FULL ? 12 : 14;
   }

   public String translationKey() {
      return "scan_feature.lidar." + this.id;
   }
}
