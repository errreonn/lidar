package com.lidarhorror.client.scan;

import java.nio.FloatBuffer;

public class ScanPattern {
   private double credit;
   private double sweepProgress;
   private int sequence;
   private int sweepCursor;
   private int sweepTotal;

   public int write(
      FloatBuffer output,
      double seconds,
      double rate,
      int limit,
      boolean sweep,
      double sweepSeconds,
      double coneDegrees,
      float projectionX,
      float projectionY,
      int width,
      int height
   ) {
      return this.write(output, seconds, rate, limit, sweep, sweepSeconds, coneDegrees, projectionX, projectionY, width, height, 0);
   }

   public int write(
      FloatBuffer output,
      double seconds,
      double rate,
      int limit,
      boolean sweep,
      double sweepSeconds,
      double coneDegrees,
      float projectionX,
      float projectionY,
      int width,
      int height,
      int sizeTier
   ) {
      output.clear();
      seconds = Math.max(0.0, Math.min(0.25, seconds));
      this.credit += seconds * rate;
      int scheduled = (int)Math.floor(this.credit + 1.0E-9);
      int samples = Math.min(limit, scheduled);
      this.credit = Math.max(0.0, this.credit - scheduled);
      if (sweep) {
         if (this.sweepTotal == 0) {
            this.sweepTotal = Math.max(1, (int)Math.round(rate * sweepSeconds));
         }

         scheduled = Math.min(scheduled, this.sweepTotal - this.sweepCursor);
         samples = Math.min(samples, scheduled);
      }

      double radius = Math.tan(Math.toRadians(coneDegrees / 2.0));

      for (int i = 0; i < samples; i++) {
         double a = unitHash(this.sequence++);
         double b = unitHash(this.sequence++);
         double u;
         double v;
         if (sweep) {
            double step = 0.6 * scheduled / this.sweepTotal;
            double heightNow = 0.2 + 0.6 * (this.sweepCursor + scheduled) / this.sweepTotal;
            double bottom = heightNow * 0.985;
            double top = (heightNow + step) * 1.015;
            double textureV = bottom + b * (top - bottom);
            u = 0.5 + (a - 0.5) * radius * projectionX;
            v = 0.5 + (0.5 - textureV) * radius * projectionY;
            if (sizeTier > 0) {
               double widthHalf = Math.min(0.5, 0.5 * radius * projectionX);
               double heightHalf = Math.min(0.5, 0.3 * radius * projectionY);
               widthHalf += (0.5 - widthHalf) * sizeTier / 3.0;
               heightHalf += (0.5 - heightHalf) * sizeTier / 3.0;
               double row = (this.sweepCursor + (i + b) * scheduled / samples) / this.sweepTotal;
               u = 0.5 + (a * 2.0 - 1.0) * widthHalf;
               v = 0.5 + (1.0 - row * 2.0) * heightHalf;
            }
         } else {
            double r = Math.sqrt(a) * radius;
            double angle = b * Math.PI * 2.0;
            u = 0.5 + 0.5 * r * Math.cos(angle) * projectionX;
            v = 0.5 + 0.5 * r * Math.sin(angle) * projectionY;
         }

         output.put((float)Math.floor(u * width)).put((float)Math.floor(v * height)).put(i);
      }

      if (sweep) {
         this.sweepCursor += scheduled;
         this.sweepProgress = (double)this.sweepCursor / this.sweepTotal;
      }

      output.flip();
      return samples;
   }

   static double unitHash(int value) {
      int x = value + -1640531527;
      x = (x ^ x >>> 16) * 569420461;
      x = (x ^ x >>> 15) * 1935289751;
      return ((x ^ x >>> 15) & 4294967295L) / 4.2949673E9F;
   }

   public double progress() {
      return this.sweepProgress;
   }

   public boolean sweepComplete() {
      return this.sweepTotal > 0 && this.sweepCursor == this.sweepTotal;
   }

   public void reset() {
      this.credit = this.sweepProgress = 0.0;
      this.sweepCursor = this.sweepTotal = 0;
   }
}
