/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
 */
package com.lidarhorror.client.memory;

import com.lidarhorror.client.memory.PointMemory;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.BitSet;
import java.util.Collection;
import java.util.IdentityHashMap;

public class SurfaceCells {
    public static final double SIZE = 0.16;
    private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap();

    private static long mix(long n) {
        n = (n ^ n >>> 30) * -4658895280553007687L;
        n = (n ^ n >>> 27) * -7723592293110705685L;
        return n ^ n >>> 31;
    }

    public Cell cell(double x, double y, double z, boolean create) {
        return this.cell((long)Math.floor(x / 0.16), (long)Math.floor(y / 0.16), (long)Math.floor(z / 0.16), create);
    }

    public Cell cell(long x, long y, long z, boolean create) {
        long key = SurfaceCells.mix(x) ^ Long.rotateLeft(SurfaceCells.mix(y), 21) ^ Long.rotateLeft(SurfaceCells.mix(z), 42);
        while (true) {
            Cell cell;
            if ((cell = (Cell)this.cells.get(key)) == null) {
                if (!create) {
                    return null;
                }
                cell = new Cell(x, y, z, key);
                this.cells.put(key, (Object)cell);
                return cell;
            }
            if (cell.x == x && cell.y == y && cell.z == z) {
                return cell;
            }
            key = SurfaceCells.mix(key + -7046029254386353131L);
        }
    }

    public Collection<Cell> current() {
        return this.cells.values();
    }

    public void attach(Cell cell, int page) {
        cell.pages.set(page);
    }

    public void detach(Cell cell, int page) {
        cell.pages.clear(page);
        if (cell.pages.isEmpty()) {
            this.cells.remove(cell.key, (Object)cell);
        }
    }

    public void hide(PointMemory memory, Cell cell, Object owner, long cutoff) {
        if (cell.hides == null) {
            cell.hides = new IdentityHashMap();
        }
        cell.hides.put(owner, cutoff);
        cell.hiddenThrough = Math.max(cell.hiddenThrough, cutoff);
        SurfaceCells.dirty(memory, cell);
    }

    public void release(PointMemory memory, Cell cell, Object owner) {
        if (cell.hides == null || cell.hides.remove(owner) == null) {
            return;
        }
        cell.hiddenThrough = 0L;
        for (long cutoff : cell.hides.values()) {
            cell.hiddenThrough = Math.max(cell.hiddenThrough, cutoff);
        }
        if (cell.hides.isEmpty()) {
            cell.hides = null;
        }
        SurfaceCells.dirty(memory, cell);
    }

    private static void dirty(PointMemory memory, Cell cell) {
        int page = cell.pages.nextSetBit(0);
        while (page >= 0) {
            memory.markDirty(page);
            page = cell.pages.nextSetBit(page + 1);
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
            return ((double)this.x + 0.5) * 0.16;
        }

        public double centerY() {
            return ((double)this.y + 0.5) * 0.16;
        }

        public double centerZ() {
            return ((double)this.z + 0.5) * 0.16;
        }

        public boolean hidden(long serial) {
            return serial <= this.hiddenThrough;
        }
    }
}

