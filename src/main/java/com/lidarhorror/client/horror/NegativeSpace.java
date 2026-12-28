/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
 *  net.minecraft.client.Minecraft
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.memory.MemoryLoss;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.memory.SurfaceCells;
import com.lidarhorror.client.memory.SurfaceEraser;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class NegativeSpace {
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 512;
    private static final Map<Integer, VoidScan> ACTIVE = new LinkedHashMap<Integer, VoidScan>();

    public static void begin(int source, double x, double y, double z, float height) {
        NegativeSpace.remove(source, false);
        ACTIVE.put(source, new VoidScan(LidarClient.INSTANCE.memory(), new AABB(x - 1.05, y - 0.2, z - 1.05, x + 1.05, y + (double)height + 0.2, z + 1.05)));
    }

    public static void scanStarted() {
        for (VoidScan scan : ACTIVE.values()) {
            if (scan.epoch >= 0L || scan.memory != LidarClient.INSTANCE.memory() || scan.generation != scan.memory.generation()) continue;
            scan.start();
        }
    }

    public static void scanEnded() {
        for (Map.Entry<Integer, VoidScan> entry : ACTIVE.entrySet()) {
            VoidScan scan = entry.getValue();
            if (scan.epoch < 0L || scan.consumed) continue;
            scan.consumed = true;
            scan.eraser.finish();
            scan.candidates = null;
            scan.rays.clear();
            MemoryEffects.archiveLoss(scan.memory, entry.getKey(), scan.eraser.liveMask());
        }
    }

    public static boolean prepare() {
        long deadline = System.nanoTime() + 2000000L;
        boolean ready = true;
        for (VoidScan scan : ACTIVE.values()) {
            if (scan.epoch < 0L || scan.consumed) continue;
            scan.prepare(deadline);
            ready &= scan.ready();
        }
        return ready;
    }

    public static boolean capturing(int source) {
        VoidScan scan = ACTIVE.get(source);
        return scan != null && scan.epoch == LidarClient.INSTANCE.epoch() && !scan.consumed && LidarClient.INSTANCE.isScanning() && LidarClient.INSTANCE.displayedMode().isSweep();
    }

    private static int column(double x, double z) {
        return Math.floorMod((int)((Math.atan2(z, x) / (Math.PI * 2) + 0.5) * 1024.0), 1024);
    }

    private static int row(double y, double distance) {
        return Math.max(0, Math.min(511, (int)((y / distance * 0.5 + 0.5) * 512.0)));
    }

    public static void hit(int source, Vec3 ignored, double x, double y, double z) {
        VoidScan scan = ACTIVE.get(source);
        if (!NegativeSpace.capturing(source) || !scan.ready()) {
            return;
        }
        double dx = x - scan.eye.x;
        double dy = y - scan.eye.y;
        double dz = z - scan.eye.z;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 0.04) {
            return;
        }
        int col = NegativeSpace.column(dx, dz);
        int row = NegativeSpace.row(dy, d);
        for (int u = -1; u <= 1; ++u) {
            for (int v = -1; v <= 1; ++v) {
                int key;
                int r = row + v;
                if (r < 0 || r >= 512 || scan.acquired.get(key = Math.floorMod(col + u, 1024) + r * 1024)) continue;
                scan.acquired.set(key);
                ArrayList cells = (ArrayList)scan.rays.get(key);
                if (cells == null) continue;
                for (SurfaceCells.Cell cell : cells) {
                    double c;
                    double b;
                    double a = cell.centerX() - scan.eye.x;
                    if (!(a * a + (b = cell.centerY() - scan.eye.y) * b + (c = cell.centerZ() - scan.eye.z) * c > (d + 0.02) * (d + 0.02))) continue;
                    scan.eraser.contact(cell);
                }
            }
        }
    }

    public static void apply() {
        long deadline = System.nanoTime() + 2000000L;
        for (VoidScan scan : ACTIVE.values()) {
            if (scan.eraser == null) continue;
            scan.eraser.step(200000, deadline);
            scan.loss.step(deadline);
        }
    }

    public static void refreshed(PointMemory bank, double x, double y, double z) {
        for (VoidScan scan : ACTIVE.values()) {
            if (scan.memory != bank || scan.loss == null) continue;
            scan.loss.refill(x, y, z);
        }
    }

    public static PointMemory.Mask mask(int source) {
        VoidScan scan = ACTIVE.get(source);
        return scan == null || scan.eraser == null ? null : scan.eraser.liveMask();
    }

    public static Set<Integer> sources() {
        return Set.copyOf(ACTIVE.keySet());
    }

    public static void remove(int source, boolean restore) {
        VoidScan scan = ACTIVE.remove(source);
        if (scan == null || scan.eraser == null) {
            return;
        }
        scan.eraser.cancel();
        if (restore) {
            scan.memory.restore(scan.eraser.liveMask());
        }
    }

    public static void clear() {
        for (int source : new ArrayList<Integer>(ACTIVE.keySet())) {
            NegativeSpace.remove(source, false);
        }
    }

    private static boolean rayBox(Vec3 eye, double x, double y, double z, AABB box) {
        return box.clip(eye, new Vec3(x, y, z)).isPresent() || box.getZsize(eye);
    }

    private static final class VoidScan {
        final PointMemory memory;
        final long generation;
        final AABB box;
        final Int2ObjectOpenHashMap<ArrayList<SurfaceCells.Cell>> rays = new Int2ObjectOpenHashMap();
        final BitSet acquired = new BitSet(524288);
        SurfaceCells.Cell[] candidates;
        SurfaceEraser eraser;
        MemoryLoss loss;
        Vec3 eye;
        long epoch = -1L;
        int cursor;
        boolean consumed;

        VoidScan(PointMemory memory, AABB box) {
            this.memory = memory;
            this.box = box;
            this.generation = memory.generation();
        }

        void start() {
            this.eye = Minecraft.getInstance().player.getEyePosition();
            this.epoch = LidarClient.INSTANCE.epoch();
            this.candidates = (SurfaceCells.Cell[])this.memory.surfaces().current().toArray(SurfaceCells.Cell[]::new);
            this.eraser = new SurfaceEraser(this.memory, this.eye.x, this.eye.y, this.eye.z, LidarClient.INSTANCE.range());
            this.loss = new MemoryLoss(this.memory, this.eraser.liveMask());
            this.eraser.onErased(this.loss::add);
        }

        boolean ready() {
            return this.candidates == null;
        }

        void prepare(long deadline) {
            if (this.candidates == null) {
                return;
            }
            int count = 0;
            while (this.cursor < this.candidates.length) {
                double z;
                double y;
                if ((count++ & 0x1F) == 0 && System.nanoTime() >= deadline) {
                    return;
                }
                SurfaceCells.Cell cell = this.candidates[this.cursor];
                double x = cell.centerX();
                if (NegativeSpace.rayBox(this.eye, x, y = cell.centerY(), z = cell.centerZ(), this.box.inflate(0.16))) {
                    int center = NegativeSpace.column(x - this.eye.x, z - this.eye.z);
                    int minCol = 1024;
                    int maxCol = -1024;
                    int minRow = 512;
                    int maxRow = 0;
                    for (int a : new int[]{-1, 1}) {
                        for (int b : new int[]{-1, 1}) {
                            int[] nArray = new int[]{-1, 1};
                            int n = nArray.length;
                            for (int i = 0; i < n; ++i) {
                                double dx = x + (double)a * 0.08 - this.eye.x;
                                double dy = y + (double)b * 0.08 - this.eye.y;
                                int c = nArray[i];
                                double dz = z + (double)c * 0.08 - this.eye.z;
                                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                                if (d < 0.1) continue;
                                int col = NegativeSpace.column(dx, dz);
                                while (col - center > 512) {
                                    col -= 1024;
                                }
                                while (col - center < -512) {
                                    col += 1024;
                                }
                                minCol = Math.min(minCol, col);
                                maxCol = Math.max(maxCol, col);
                                int row = NegativeSpace.row(dy, d);
                                minRow = Math.min(minRow, row);
                                maxRow = Math.max(maxRow, row);
                            }
                        }
                    }
                    for (int row = minRow; row <= maxRow; ++row) {
                        for (int col = minCol; col <= maxCol; ++col) {
                            ((ArrayList)this.rays.computeIfAbsent(Math.floorMod(col, 1024) + row * 1024, k -> new ArrayList())).add(cell);
                        }
                    }
                }
                ++this.cursor;
            }
            this.candidates = null;
        }
    }
}

