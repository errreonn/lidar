/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.scan;

import java.nio.FloatBuffer;

public class SurfaceDistribution {
    public static final int WIDTH = 1024;
    public static final int HEIGHT = 512;
    public static final int LOD = 2;
    public static final int COLUMNS = 256;
    public static final int ROWS = 128;
    private final double[] rows = new double[129];
    private final double[][] columns = new double[128][257];

    public SurfaceDistribution(FloatBuffer areas) {
        if (areas.remaining() != 32768) {
            throw new IllegalArgumentException("Wrong area table size");
        }
        for (int y = 0; y < 128; ++y) {
            for (int x = 0; x < 256; ++x) {
                float area = areas.get();
                this.columns[y][x + 1] = this.columns[y][x] + (double)(Float.isFinite(area) && area > 0.0f ? area : 0.0f);
            }
            this.rows[y + 1] = this.rows[y] + this.columns[y][256];
        }
    }

    public boolean empty() {
        return this.rows[128] == 0.0;
    }

    public double totalAreaWeight() {
        return this.rows[128];
    }

    private static int cell(double[] cumulative, double mass) {
        int low = 0;
        int high = cumulative.length - 1;
        while (low + 1 < high) {
            int middle = low + high >>> 1;
            if (cumulative[middle] <= mass) {
                low = middle;
                continue;
            }
            high = middle;
        }
        return low;
    }

    private double mass(double progress) {
        return Math.max(0.0, Math.min(Math.nextDown(this.rows[128]), progress * this.rows[128]));
    }

    public double elevation(double progress) {
        if (this.empty()) {
            return progress * 2.0 - 1.0;
        }
        double mass = this.mass(progress);
        int row = SurfaceDistribution.cell(this.rows, mass);
        double fraction = (mass - this.rows[row]) / (this.rows[row + 1] - this.rows[row]);
        return ((double)row + fraction) / 128.0 * 2.0 - 1.0;
    }

    public void sample(FloatBuffer out, double progress, double random, int index) {
        int row = SurfaceDistribution.cell(this.rows, this.mass(progress));
        double[] cdf = this.columns[row];
        double target = Math.min(Math.nextDown(cdf[256]), random * cdf[256]);
        int column = SurfaceDistribution.cell(cdf, target);
        double residual = (target - cdf[column]) / (cdf[column + 1] - cdf[column]);
        out.put((float)((double)column + Math.min(0.9999, residual))).put(row).put(index);
    }
}

