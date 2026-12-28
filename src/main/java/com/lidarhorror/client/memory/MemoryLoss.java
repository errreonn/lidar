/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  it.unimi.dsi.fastutil.ints.IntArrayList
 *  it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
 */
package com.lidarhorror.client.memory;

import com.lidarhorror.client.memory.PointMemory;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;

public class MemoryLoss {
    private final WeakReference<PointMemory> bank;
    public final PointMemory.Mask mask;
    private final Long2ObjectOpenHashMap<IntArrayList> cells = new Long2ObjectOpenHashMap();
    private final ArrayDeque<IntArrayList> refilled = new ArrayDeque();

    public MemoryLoss(PointMemory m, PointMemory.Mask mask) {
        this.bank = new WeakReference<PointMemory>(m);
        this.mask = mask;
    }

    private static long mix(long n) {
        n = (n ^ n >>> 30) * -4658895280553007687L;
        n = (n ^ n >>> 27) * -7723592293110705685L;
        return n ^ n >>> 31;
    }

    private static long key(double x, double y, double z) {
        return MemoryLoss.mix((long)Math.floor((x + 0.071) / 0.16)) ^ Long.rotateLeft(MemoryLoss.mix((long)Math.floor((y + 0.071) / 0.16)), 21) ^ Long.rotateLeft(MemoryLoss.mix((long)Math.floor((z + 0.071) / 0.16)), 42);
    }

    public void add(int s) {
        PointMemory m = (PointMemory)this.bank.get();
        if (m != null && m.valid(this.mask, s)) {
            ((IntArrayList)this.cells.computeIfAbsent(MemoryLoss.key(m.x(s), m.y(s), m.z(s)), k -> new IntArrayList())).add(s);
        }
    }

    public void refill(double x, double y, double z) {
        IntArrayList slots = (IntArrayList)this.cells.remove(MemoryLoss.key(x, y, z));
        if (slots != null) {
            this.refilled.add(slots);
        }
    }

    public void step(long deadline) {
        int i = 0;
        while (!this.refilled.isEmpty()) {
            if ((i & 0x7F) == 0 && System.nanoTime() >= deadline) {
                return;
            }
            IntArrayList slots = this.refilled.peek();
            this.mask.slots().clear(slots.removeInt(slots.size() - 1));
            if (slots.isEmpty()) {
                this.refilled.remove();
            }
            ++i;
        }
    }
}

