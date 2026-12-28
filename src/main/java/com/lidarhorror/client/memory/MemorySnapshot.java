/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap
 */
package com.lidarhorror.client.memory;

import com.lidarhorror.client.memory.PointMemory;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import java.util.BitSet;
import java.util.Collections;

public class MemorySnapshot {
    public final PointMemory memory;
    public final long generation;
    private final int[] starts;
    private final int[] ends;
    private final Int2LongOpenHashMap serials = new Int2LongOpenHashMap();
    private int page;
    private int slot;

    public MemorySnapshot(PointMemory memory) {
        this.memory = memory;
        this.generation = memory.generation();
        int n = memory.pageCount();
        this.starts = new int[n];
        this.ends = new int[n];
        this.serials.defaultReturnValue(-1L);
        for (int i = 0; i < n; ++i) {
            this.starts[i] = memory.pageStart(i);
            this.ends[i] = this.starts[i] + memory.pageLength(i);
            if (this.ends[i] <= this.starts[i]) continue;
            this.serials.put(i, memory.pageSerial(this.starts[i]));
        }
        this.slot = n == 0 ? 0 : this.starts[0];
    }

    public boolean current() {
        return this.memory.generation() == this.generation;
    }

    public boolean valid(int s) {
        return this.current() && this.memory.isStoredSlot(s) && this.serials.get(s / 8192) == this.memory.pageSerial(s);
    }

    public int next() {
        if (!this.current()) {
            return -1;
        }
        while (this.page < this.ends.length) {
            if (this.slot < this.ends[this.page]) {
                return this.slot++;
            }
            if (++this.page >= this.ends.length) continue;
            this.slot = this.starts[this.page];
        }
        return -1;
    }

    public void rewind() {
        this.page = 0;
        this.slot = this.starts.length == 0 ? 0 : this.starts[0];
    }

    public boolean done() {
        return !this.current() || this.page >= this.ends.length;
    }

    public PointMemory.Mask mask() {
        return new PointMemory.Mask(this.generation, Collections.unmodifiableMap(this.serials), new BitSet());
    }
}

