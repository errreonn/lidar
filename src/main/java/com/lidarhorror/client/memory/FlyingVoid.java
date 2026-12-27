package com.lidarhorror.client.memory;

import com.lidarhorror.horror.shape.FaultVolume;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.Arrays;
import java.util.function.IntConsumer;

public class FlyingVoid {
   private final PointMemory memory;
   private final MemorySnapshot snapshot;
   private final PointMemory.Mask mask;
   private final FaultVolume shape;
   private final IntArrayList[] slices = new IntArrayList[120];
   private final IntConsumer erased;
   private final Runnable started;
   private double start = -1.0;
   private int slice;
   private int count;
   private boolean cancelled;

   public FlyingVoid(PointMemory memory, FaultVolume shape, IntConsumer erased, Runnable started) {
      this.memory = memory;
      this.shape = shape;
      this.erased = erased;
      this.started = started;
      this.snapshot = new MemorySnapshot(memory);
      this.mask = this.snapshot.mask();
   }

   public PointMemory.Mask mask() {
      return this.mask;
   }

   public int erased() {
      return this.count;
   }

   public double progress(double seconds) {
      return this.start < 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, (seconds - this.start) / 2.0));
   }

   public boolean complete() {
      return this.cancelled || !this.snapshot.current() || this.slice >= this.slices.length;
   }

   public void cancel() {
      this.cancelled = true;
      Arrays.fill(this.slices, null);
   }

   public void step(double seconds, long deadline) {
      if (!this.complete()) {
         for (int i = 0; i < 200000; i++) {
            if ((i & 127) == 0 && System.nanoTime() >= deadline) {
               return;
            }

            if (!this.snapshot.done()) {
               int s = this.snapshot.next();
               if (s >= 0 && this.snapshot.valid(s) && (this.memory.color(s) & 0xFF) != 0) {
                  double x = this.memory.x(s);
                  double y = this.memory.y(s);
                  double z = this.memory.z(s);
                  if (this.shape.contains(x, y, z)) {
                     int bucket = Math.max(0, Math.min(119, (int)(this.shape.travel(x, y, z) * 119.0)));
                     if (this.slices[bucket] == null) {
                        this.slices[bucket] = new IntArrayList();
                     }

                     this.slices[bucket].add(s);
                  }
               }
            } else {
               if (this.start < 0.0) {
                  this.start = seconds;
                  this.started.run();
               }

               int limit = (int)(this.progress(seconds) * 119.0);
               if (this.slice > limit || this.slice >= 120) {
                  return;
               }

               IntArrayList points = this.slices[this.slice];
               if (points != null && !points.isEmpty()) {
                  int s = points.removeInt(points.size() - 1);
                  if (this.snapshot.valid(s) && (this.memory.color(s) & 0xFF) != 0) {
                     this.mask.slots().set(s);
                     this.memory.color(s, this.memory.color(s) & -256);
                     this.count++;
                     this.erased.accept(s);
                  }
               } else {
                  this.slices[this.slice++] = null;
               }
            }
         }
      }
   }
}
