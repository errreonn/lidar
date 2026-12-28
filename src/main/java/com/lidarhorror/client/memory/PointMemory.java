/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.memory;

import com.lidarhorror.client.memory.SurfaceCells;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class PointMemory {
    public static final int PAGE_SIZE = 8192;
    private final ArrayList<Page> pages = new ArrayList();
    private final ArrayDeque<Integer> free = new ArrayDeque();
    private final Map<Integer, BitSet> sourcePages = new HashMap<Integer, BitSet>();
    private final Map<Integer, Integer> sourceSeverity = new HashMap<Integer, Integer>();
    private int[] order = new int[16];
    private int orderHead;
    private int activePages;
    private int size;
    private long generation;
    private long sequence;
    private final SurfaceCells surfaces = new SurfaceCells();
    private double shutterSeconds;
    private double recordedSeconds;

    public void sourceSeverity(int source, int level) {
        if (source <= 0) {
            return;
        }
        if (level < 3 && this.sourceSeverity(source) >= 3 && this.sourcePages.containsKey(source)) {
            return;
        }
        this.sourceSeverity.put(source, level);
    }

    public int sourceSeverity(int source) {
        return source == 0 ? 0 : this.sourceSeverity.getOrDefault(source, 3);
    }

    public SurfaceCells surfaces() {
        return this.surfaces;
    }

    public long sequence() {
        return this.sequence;
    }

    public long serial(int slot) {
        return this.pages.get((int)(slot / 8192)).data.serial[slot % 8192];
    }

    public SurfaceCells.Cell surface(int slot) {
        return this.pages.get((int)(slot / 8192)).data.cells[slot % 8192];
    }

    public void markDirty(int page) {
        if (page >= 0 && page < this.pages.size()) {
            this.pages.get((int)page).dirty = true;
        }
    }

    public void add(double x, double y, double z, int rgba) {
        this.addCaptured(x, y, z, rgba, this.shutterSeconds);
    }

    public void addCaptured(double x, double y, double z, int rgba, double capturedAt) {
        this.addTagged(x, y, z, rgba, capturedAt, 0);
    }

    public void addTagged(double x, double y, double z, int rgba, double capturedAt, int source) {
        SurfaceCells.Cell cell;
        Page page;
        if (!(Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z))) {
            return;
        }
        if (!Double.isFinite(capturedAt) || capturedAt < 0.0 || capturedAt > this.shutterSeconds) {
            throw new IllegalArgumentException("Invalid capture time");
        }
        Page page2 = page = this.activePages == 0 ? null : this.pages.get(this.order[(this.orderHead + this.activePages - 1) % this.order.length]);
        if (page == null || page.end == 8192) {
            page = this.appendPage();
        }
        int at = page.end++;
        page.data.x[at] = x;
        page.data.y[at] = y;
        page.data.z[at] = z;
        page.data.rgba[at] = rgba;
        page.data.cells[at] = cell = this.surfaces.cell(x, y, z, true);
        page.data.serial[at] = ++this.sequence;
        this.surfaces.attach(cell, page.id);
        page.cells.add(cell);
        page.data.born[at] = capturedAt;
        if (source > 0) {
            if (page.data.sources == null) {
                page.data.sources = new int[8192];
            }
            page.data.sources[at] = source;
            page.sources.add(source);
            this.sourcePages.computeIfAbsent(source, ignored -> new BitSet()).set(page.id);
        } else if (page.data.sources != null) {
            page.data.sources[at] = 0;
        }
        page.dirty = true;
        ++this.size;
    }

    private Page appendPage() {
        Page page;
        int id;
        if (this.activePages == this.order.length) {
            int[] bigger = new int[this.order.length * 2];
            for (int i = 0; i < this.activePages; ++i) {
                bigger[i] = this.order[(this.orderHead + i) % this.order.length];
            }
            this.order = bigger;
            this.orderHead = 0;
        }
        if (this.free.isEmpty()) {
            id = this.pages.size();
            page = new Page();
            page.id = id;
            this.pages.add(page);
        } else {
            id = this.free.removeFirst();
            page = this.pages.get(id);
        }
        if (page.data == null) {
            page.data = new Data();
        }
        for (SurfaceCells.Cell cell : page.cells) {
            this.surfaces.detach(cell, page.id);
        }
        page.cells.clear();
        page.end = 0;
        page.begin = 0;
        ++page.serial;
        this.releaseSources(page);
        page.dirty = true;
        this.order[(this.orderHead + this.activePages++) % this.order.length] = id;
        return page;
    }

    public void advance(double seconds, double lifetimeSeconds) {
        if (!Double.isFinite(seconds) || seconds < 0.0 || !Double.isFinite(lifetimeSeconds) || lifetimeSeconds <= 0.0) {
            throw new IllegalArgumentException("Invalid shutter time");
        }
        this.shutterSeconds += seconds;
        this.recordedSeconds = Math.min(lifetimeSeconds, this.recordedSeconds + seconds);
        double cutoff = this.shutterSeconds - lifetimeSeconds;
        while (this.activePages > 0) {
            int id = this.order[this.orderHead];
            Page page = this.pages.get(id);
            int previous = page.begin;
            while (page.begin < page.end && page.data.born[page.begin] <= cutoff) {
                ++page.begin;
            }
            int expired = page.begin - previous;
            if (expired == 0) break;
            this.size -= expired;
            page.dirty = true;
            if (page.begin < page.end) break;
            for (SurfaceCells.Cell cell : page.cells) {
                this.surfaces.detach(cell, page.id);
            }
            page.cells.clear();
            page.end = 0;
            page.begin = 0;
            this.releaseSources(page);
            this.orderHead = (this.orderHead + 1) % this.order.length;
            --this.activePages;
            if (this.free.size() >= 4) {
                page.data = null;
            }
            this.free.addLast(id);
        }
    }

    public void clear() {
        this.pages.clear();
        this.surfaces.clear();
        this.sequence = 0L;
        this.free.clear();
        this.sourcePages.clear();
        this.sourceSeverity.clear();
        this.order = new int[16];
        this.size = 0;
        this.activePages = 0;
        this.orderHead = 0;
        this.shutterSeconds = 0.0;
        this.recordedSeconds = 0.0;
        ++this.generation;
    }

    public int capacity() {
        return this.pages.size() * 8192;
    }

    public int size() {
        return this.size;
    }

    public int pageCount() {
        return this.pages.size();
    }

    public int pageLength(int page) {
        Page p = this.pages.get(page);
        return p.end - p.begin;
    }

    public int pageStart(int page) {
        return page * 8192 + this.pages.get((int)page).begin;
    }

    public double shutterSeconds() {
        return this.shutterSeconds;
    }

    public double recordedSeconds() {
        return this.recordedSeconds;
    }

    public boolean isStoredSlot(int slot) {
        if (slot < 0 || slot >= this.capacity()) {
            return false;
        }
        Page p = this.pages.get(slot / 8192);
        int local = slot % 8192;
        return local >= p.begin && local < p.end;
    }

    public long generation() {
        return this.generation;
    }

    public boolean isDirty(int page) {
        return this.pages.get((int)page).dirty;
    }

    public void markUploaded(int page) {
        this.pages.get((int)page).dirty = false;
    }

    public void markAllDirty() {
        for (Page page : this.pages) {
            if (page.data == null || page.begin >= page.end) continue;
            page.dirty = true;
        }
    }

    public double x(int slot) {
        return this.pages.get((int)(slot / 8192)).data.x[slot % 8192];
    }

    public double y(int slot) {
        return this.pages.get((int)(slot / 8192)).data.y[slot % 8192];
    }

    public double z(int slot) {
        return this.pages.get((int)(slot / 8192)).data.z[slot % 8192];
    }

    public int rawColor(int slot) {
        return this.pages.get((int)(slot / 8192)).data.rgba[slot % 8192];
    }

    public int color(int slot) {
        Data d = this.pages.get((int)(slot / 8192)).data;
        int at = slot % 8192;
        return d.cells[at].hidden(d.serial[at]) ? d.rgba[at] & 0xFFFFFF00 : d.rgba[at];
    }

    public int source(int slot) {
        Data data = this.pages.get((int)(slot / 8192)).data;
        return data.sources == null ? 0 : data.sources[slot % 8192];
    }

    public double born(int slot) {
        return this.pages.get((int)(slot / 8192)).data.born[slot % 8192];
    }

    public long pageSerial(int slot) {
        return this.pages.get((int)(slot / 8192)).serial;
    }

    public Mask hideWhere(Selection selection) {
        Mask mask = this.selectWhere(selection);
        this.alpha(mask, 0);
        return mask;
    }

    public Mask selectWhere(Selection selection) {
        return this.selectWhere(selection, false);
    }

    public Mask selectWhere(Selection selection, boolean includeHidden) {
        HashMap<Integer, Long> versions = new HashMap<Integer, Long>();
        BitSet selected = new BitSet();
        for (Page page : this.pages) {
            if (page.data == null || page.begin == page.end) continue;
            Data d = page.data;
            for (int at = page.begin; at < page.end; ++at) {
                if (!includeHidden && (this.color(page.id * 8192 + at) & 0xFF) == 0 || !selection.test(d.x[at], d.y[at], d.z[at], d.rgba[at], d.sources == null ? 0 : d.sources[at])) continue;
                selected.set(page.id * 8192 + at);
                versions.put(page.id, page.serial);
            }
        }
        return new Mask(this.generation, Map.copyOf(versions), selected);
    }

    public void restore(Mask mask) {
        this.alpha(mask, 255);
    }

    public void alpha(Mask mask, int value) {
        if (mask == null || mask.generation != this.generation) {
            return;
        }
        int slot = mask.slots.nextSetBit(0);
        while (slot >= 0) {
            if (this.isStoredSlot(slot)) {
                Page p = this.pages.get(slot / 8192);
                if (mask.pages.getOrDefault(p.id, -1L) == p.serial) {
                    this.color(slot, p.data.rgba[slot % 8192] & 0xFFFFFF00 | Math.max(0, Math.min(255, value)));
                }
            }
            slot = mask.slots.nextSetBit(slot + 1);
        }
    }

    public boolean valid(Mask mask, int slot) {
        return mask != null && mask.generation == this.generation && this.isStoredSlot(slot) && mask.pages.getOrDefault(slot / 8192, -1L).longValue() == this.pageSerial(slot);
    }

    public Mask sourceSince(int source, int firstIndex) {
        HashMap<Integer, Long> versions = new HashMap<Integer, Long>();
        BitSet slots = new BitSet();
        for (int i = Math.max(0, firstIndex); i < this.size; ++i) {
            int slot = this.slotFromOldest(i);
            if (this.source(slot) != source) continue;
            slots.set(slot);
            versions.put(slot / 8192, this.pageSerial(slot));
        }
        return new Mask(this.generation, Map.copyOf(versions), slots);
    }

    public void color(int slot, int rgba) {
        if (this.isStoredSlot(slot)) {
            Page p = this.pages.get(slot / 8192);
            p.data.rgba[slot % 8192] = rgba;
            if ((rgba & 0xFF) != 0) {
                p.data.serial[slot % 8192] = ++this.sequence;
            }
            p.dirty = true;
        }
    }

    public void position(int slot, double x, double y, double z) {
        SurfaceCells.Cell cell;
        if (!(this.isStoredSlot(slot) && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z))) {
            return;
        }
        Page p = this.pages.get(slot / 8192);
        int at = slot % 8192;
        p.data.rgba[at] = this.color(slot);
        p.data.x[at] = x;
        p.data.y[at] = y;
        p.data.z[at] = z;
        p.data.cells[at] = cell = this.surfaces.cell(x, y, z, true);
        p.data.serial[at] = ++this.sequence;
        this.surfaces.attach(cell, p.id);
        p.cells.add(cell);
        p.dirty = true;
    }

    public int recolorSource(int source, int rgba) {
        int changed = 0;
        BitSet selected = this.sourcePages.get(source);
        if (selected == null) {
            return 0;
        }
        int id = selected.nextSetBit(0);
        while (id >= 0) {
            Page p = this.pages.get(id);
            if (p.data != null && p.data.sources != null) {
                for (int at = p.begin; at < p.end; ++at) {
                    if (p.data.sources[at] != source || (p.data.rgba[at] & 0xFF) == 0) continue;
                    p.data.rgba[at] = rgba & 0xFFFFFF00 | p.data.rgba[at] & 0xFF;
                    p.dirty = true;
                    ++changed;
                }
            }
            id = selected.nextSetBit(id + 1);
        }
        return changed;
    }

    public int hideSource(int source) {
        BitSet selected = this.sourcePages.get(source);
        if (selected == null) {
            return 0;
        }
        int hidden = 0;
        int id = selected.nextSetBit(0);
        while (id >= 0) {
            Page page = this.pages.get(id);
            if (page.data != null && page.data.sources != null) {
                for (int at = page.begin; at < page.end; ++at) {
                    if (page.data.sources[at] != source || (page.data.rgba[at] & 0xFF) == 0) continue;
                    int n = at;
                    page.data.rgba[n] = page.data.rgba[n] & 0xFFFFFF00;
                    ++hidden;
                    page.dirty = true;
                }
            }
            id = selected.nextSetBit(id + 1);
        }
        return hidden;
    }

    public int sourceCount() {
        return this.sourcePages.size();
    }

    private void releaseSources(Page page) {
        for (int source : page.sources) {
            BitSet selected = this.sourcePages.get(source);
            if (selected == null) continue;
            selected.clear(page.id);
            if (!selected.isEmpty()) continue;
            this.sourcePages.remove(source);
        }
        page.sources.clear();
        if (page.data != null) {
            page.data.sources = null;
        }
    }

    public int slotFromOldest(int index) {
        if (index < 0 || index >= this.size) {
            throw new IndexOutOfBoundsException(index);
        }
        int firstId = this.order[this.orderHead];
        Page first = this.pages.get(firstId);
        int firstLength = first.end - first.begin;
        if (index < firstLength) {
            return firstId * 8192 + first.begin + index;
        }
        int remaining = index - firstLength;
        int id = this.order[(this.orderHead + 1 + remaining / 8192) % this.order.length];
        return id * 8192 + remaining % 8192;
    }

    private static final class Page {
        Data data;
        int begin;
        int end;
        int id;
        long serial;
        final HashSet<Integer> sources = new HashSet();
        final HashSet<SurfaceCells.Cell> cells = new HashSet();
        boolean dirty = true;

        private Page() {
        }
    }

    private static final class Data {
        final double[] x = new double[8192];
        final double[] y = new double[8192];
        final double[] z = new double[8192];
        final double[] born = new double[8192];
        final int[] rgba = new int[8192];
        final SurfaceCells.Cell[] cells = new SurfaceCells.Cell[8192];
        final long[] serial = new long[8192];
        int[] sources;

        private Data() {
        }
    }

    @FunctionalInterface
    public static interface Selection {
        public boolean test(double var1, double var3, double var5, int var7, int var8);
    }

    public record Mask(long generation, Map<Integer, Long> pages, BitSet slots) {
    }
}

