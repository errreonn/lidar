/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.memory;

import com.lidarhorror.client.memory.MemorySnapshot;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.memory.SurfaceCells;
import java.util.BitSet;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.IntConsumer;

public class SurfaceEraser {
    public static final double CELL = 0.16;
    private final PointMemory memory;
    private final MemorySnapshot snapshot;
    private final PointMemory.Mask mask;
    private final Set<SurfaceCells.Cell> contacts = Collections.newSetFromMap(new IdentityHashMap());
    private final long cutoff;
    private int count;
    private int readbacks;
    private int version;
    private int cycleVersion;
    private boolean finished;
    private boolean cancelled;
    private boolean released;
    private IntConsumer listener = slot -> {};

    public SurfaceEraser(PointMemory memory, double x, double y, double z, double range) {
        this.memory = memory;
        this.snapshot = new MemorySnapshot(memory);
        this.mask = this.snapshot.mask();
        this.cutoff = memory.sequence();
    }

    public boolean current() {
        return !this.cancelled && this.snapshot.current();
    }

    public void retain() {
        ++this.readbacks;
    }

    public void release() {
        this.readbacks = Math.max(0, this.readbacks - 1);
    }

    public boolean complete() {
        return !this.current() || this.finished && this.readbacks == 0 && this.snapshot.done() && this.cycleVersion == this.version;
    }

    public void cancel() {
        this.cancelled = true;
        this.releaseCells();
    }

    private void releaseCells() {
        if (!this.released) {
            this.released = true;
            if (this.snapshot.current()) {
                for (SurfaceCells.Cell cell : this.contacts) {
                    this.memory.surfaces().release(this.memory, cell, this);
                }
            }
            this.contacts.clear();
        }
    }

    public void step(int budget) {
        this.step(budget, Long.MAX_VALUE);
    }

    public void step(int budget, long deadline) {
        if (!this.current()) {
            this.releaseCells();
            return;
        }
        if (this.snapshot.done() && this.cycleVersion != this.version) {
            this.snapshot.rewind();
            this.cycleVersion = this.version;
        }
        for (int i = 0; i < budget; ++i) {
            if ((i & 0x7F) == 0 && System.nanoTime() >= deadline) {
                return;
            }
            int slot = this.snapshot.next();
            if (slot < 0) break;
            if (!this.snapshot.valid(slot) || this.memory.serial(slot) > this.cutoff || (this.memory.rawColor(slot) & 0xFF) == 0 || !this.contacts.contains(this.memory.surface(slot))) continue;
            this.mask.slots().set(slot);
            ++this.count;
            this.memory.color(slot, this.memory.rawColor(slot) & 0xFFFFFF00);
            this.listener.accept(slot);
        }
        if (this.complete()) {
            this.releaseCells();
        }
    }

    public void hit(double x, double y, double z) {
        if (!this.current() || this.released) {
            return;
        }
        long ax = (long)Math.floor((x - 0.008) / 0.16);
        long bx = (long)Math.floor((x + 0.008) / 0.16);
        long ay = (long)Math.floor((y - 0.008) / 0.16);
        long by = (long)Math.floor((y + 0.008) / 0.16);
        long az = (long)Math.floor((z - 0.008) / 0.16);
        long bz = (long)Math.floor((z + 0.008) / 0.16);
        for (long a = ax; a <= bx; ++a) {
            for (long b = ay; b <= by; ++b) {
                for (long c = az; c <= bz; ++c) {
                    this.contact(this.memory.surfaces().cell(a, b, c, false));
                }
            }
        }
    }

    public void contact(SurfaceCells.Cell cell) {
        if (cell != null && this.current() && !this.released && this.contacts.add(cell)) {
            this.memory.surfaces().hide(this.memory, cell, this, this.cutoff);
            ++this.version;
        }
    }

    public void onErased(IntConsumer callback) {
        this.listener = callback;
    }

    public int erased() {
        return this.count;
    }

    public PointMemory.Mask mask() {
        return new PointMemory.Mask(this.mask.generation(), this.mask.pages(), (BitSet)this.mask.slots().clone());
    }

    public PointMemory.Mask liveMask() {
        return this.mask;
    }

    public void finish() {
        this.finished = true;
    }
}

