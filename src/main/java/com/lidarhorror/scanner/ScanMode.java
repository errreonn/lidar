package com.lidarhorror.scanner;

import com.lidarhorror.config.LidarConfig;

public enum ScanMode {
   PRECISION("precision"),
   SPREAD("spread"),
   SWEEP("sweep"),
   SPHERE("sphere");

   public static final double SPHERE_SECONDS = 1.5;
   public static final double SPHERE_DENSITY = 2.5;
   private final String id;

   public boolean isSweep() {
      return this == SWEEP || this == SPHERE;
   }

   public int reportId() {
      return this.isSweep() ? 3 : this.ordinal() + 1;
   }

   private ScanMode(String id) {
      this.id = id;
   }

   public String translationKey() {
      return "mode.lidar." + this.id;
   }

   public ScanMode next() {
      return switch (this) {
         case PRECISION -> SPREAD;
         case SPREAD -> SWEEP;
         case SWEEP, SPHERE -> PRECISION;
      };
   }

   public ScanProfile profile() {
      LidarConfig.ModeValues values = switch (this) {
         case PRECISION -> LidarConfig.PRECISION;
         case SPREAD -> LidarConfig.SPREAD;
         case SWEEP, SPHERE -> LidarConfig.SWEEP;
      };
      return this == SPHERE
         ? new ScanProfile(
            (Double)values.range.get(),
            ((Integer)values.samplesPerSecond.get()).intValue() * (Double)values.sweepSeconds.get() * 2.5 / 1.5,
            (Double)values.coneDegrees.get(),
            1.5
         )
         : new ScanProfile(
            (Double)values.range.get(),
            ((Integer)values.samplesPerSecond.get()).intValue(),
            (Double)values.coneDegrees.get(),
            (Double)values.sweepSeconds.get()
         );
   }
}
