package com.lidarhorror.scanner;

public record ScanProfile(double range, double samplesPerSecond, double coneDegrees, double sweepSeconds) {
   public ScanProfile(double range, double samplesPerSecond, double coneDegrees, double sweepSeconds) {
      if (Double.isFinite(range)
         && !(range <= 0.0)
         && Double.isFinite(samplesPerSecond)
         && !(samplesPerSecond < 1.0)
         && Double.isFinite(coneDegrees)
         && !(coneDegrees <= 0.0)
         && !(coneDegrees >= 180.0)
         && Double.isFinite(sweepSeconds)
         && !(sweepSeconds <= 0.0)) {
         this.range = range;
         this.samplesPerSecond = samplesPerSecond;
         this.coneDegrees = coneDegrees;
         this.sweepSeconds = sweepSeconds;
      } else {
         throw new IllegalArgumentException("Invalid scan profile");
      }
   }

   public ScanProfile acceleratedSweep(double factor) {
      if (Double.isFinite(factor) && !(factor <= 0.0)) {
         return new ScanProfile(this.range, this.samplesPerSecond * factor, this.coneDegrees, this.sweepSeconds / factor);
      } else {
         throw new IllegalArgumentException("Invalid acceleration");
      }
   }
}
