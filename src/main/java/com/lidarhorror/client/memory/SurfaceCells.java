package com.lidarhorror.client.memory;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.BitSet;
import java.util.Collection;
import java.util.IdentityHashMap;

public class SurfaceCells {
   public static final double SIZE = 0.16;
   private final Long2ObjectOpenHashMap<SurfaceCells.Cell> cells = new Long2ObjectOpenHashMap();

   private static long mix(long n) {
      n = (n ^ n >>> 30) * -4658895280553007687L;
      n = (n ^ n >>> 27) * -7723592293110705685L;
      return n ^ n >>> 31;
   }

   public SurfaceCells.Cell cell(double x, double y, double z, boolean create) {
      return this.cell((long)Math.floor(x / 0.16), (long)Math.floor(y / 0.16), (long)Math.floor(z / 0.16), create);
   }

   public SurfaceCells.Cell cell(long x, long y, long z, boolean create) {
      long key = mix(x) ^ Long.rotateLeft(mix(y), 21) ^ Long.rotateLeft(mix(z), 42);

      while (true) {
         SurfaceCells.Cell cell = (SurfaceCells.Cell)this.cells.get(key);
         if (cell == null) {
            if (!create) {
               return null;
            }

            cell = new SurfaceCells.Cell(x, y, z, key);
            this.cells.put(key, cell);
            return cell;
         }

         if (cell.x == x && cell.y == y && cell.z == z) {
            return cell;
         }

         key = mix(key + -7046029254386353131L);
      }
   }

   public Collection<SurfaceCells.Cell> current() {
      return this.cells.values();
   }

   public void attach(SurfaceCells.Cell cell, int page) {
      cell.pages.set(page);
   }

   public void detach(SurfaceCells.Cell cell, int page) {
      cell.pages.clear(page);
      if (cell.pages.isEmpty()) {
         this.cells.remove(cell.key, cell);
      }
   }

   public void hide(PointMemory memory, SurfaceCells.Cell cell, Object owner, long cutoff) {
      if (cell.hides == null) {
         cell.hides = new IdentityHashMap<>();
      }

      cell.hides.put(owner, cutoff);
      cell.hiddenThrough = Math.max(cell.hiddenThrough, cutoff);
      dirty(memory, cell);
   }

   public void release(PointMemory memory, SurfaceCells.Cell cell, Object owner) {
      if (cell.hides != null && cell.hides.remove(owner) != null) {
         cell.hiddenThrough = 0L;

         for (long cutoff : cell.hides.values()) {
            cell.hiddenThrough = Math.max(cell.hiddenThrough, cutoff);
         }

         if (cell.hides.isEmpty()) {
            cell.hides = null;
         }

         dirty(memory, cell);
      }
   }

   private static void dirty(PointMemory memory, SurfaceCells.Cell cell) {
      for (int page = cell.pages.nextSetBit(0); page >= 0; page = cell.pages.nextSetBit(page + 1)) {
         memory.markDirty(page);
      }
   }

   public void clear() {
      this.cells.clear();
   }

   public static final class Cell {
      public final long x;
      public final long y;
      public final long z;
      public final long key;
      final BitSet pages = new BitSet();
      private IdentityHashMap<Object, Long> hides;
      long hiddenThrough;

      Cell(long x, long y, long z, long key) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.key = key;
      }

      public double centerX() {
         return (this.x + 0.5) * 0.16;
      }

      public double centerY() {
         return (this.y + 0.5) * 0.16;
      }

      public double centerZ() {
         return (this.z + 0.5) * 0.16;
      }

      public boolean hidden(long serial) {
         return serial <= this.hiddenThrough;
      }
   }
}
