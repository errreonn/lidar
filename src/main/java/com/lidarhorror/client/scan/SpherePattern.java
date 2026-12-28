/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.client.scan.ScanPattern;
import com.lidarhorror.client.scan.SurfaceDistribution;
import java.nio.FloatBuffer;

public class SpherePattern {
    private double credit;
    private int cursor;
    private int total;
    private int sequence;
    private int faceMask;
    private double stripeY = -1.0;
    private SurfaceDistribution surfaces;

    public void surfaces(SurfaceDistribution surfaces) {
        this.surfaces = surfaces.empty() ? null : surfaces;
    }

    public int write(FloatBuffer output, double seconds, double rate, double duration, int limit, int faceSize) {
        output.clear();
        if (this.total == 0) {
            this.total = Math.max(1, (int)Math.round(rate * duration));
        }
        this.credit += Math.max(0.0, Math.min(0.25, seconds)) * rate;
        int due = (int)Math.floor(this.credit + 1.0E-9);
        this.credit = Math.max(0.0, this.credit - (double)due);
        due = Math.min(due, this.total - this.cursor);
        int count = Math.min(due, limit);
        this.faceMask = 0;
        double stripeWidth = this.surfaces == null ? 0.006 + 0.65 * (double)due / (double)this.total : 0.004;
        double center = ((double)this.cursor + (double)due * 0.5) / (double)this.total;
        this.stripeY = this.surfaces == null ? 2.0 * center - 1.0 : this.surfaces.elevation(center);
        for (int i = 0; i < count; ++i) {
            double row = ((double)this.cursor + ((double)i + 0.5) * (double)due / (double)count) / (double)this.total;
            int n = this.sequence++;
            if ((row += (ScanPattern.unitHash(n) * 2.0 - 1.0) * stripeWidth) < 0.0) {
                row = -row;
            }
            if (row > 1.0) {
                row = 2.0 - row;
            }
            if (this.surfaces != null) {
                this.surfaces.sample(output, row, ScanPattern.unitHash(this.sequence++), i);
                this.faceMask = 63;
                continue;
            }
            double y = row * 2.0 - 1.0;
            double angle = ScanPattern.unitHash(this.sequence++) * Math.PI * 2.0;
            double radius = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            this.put(output, radius * Math.cos(angle), y, radius * Math.sin(angle), faceSize, i);
        }
        this.cursor += due;
        output.flip();
        return count;
    }

    private void put(FloatBuffer out, double x, double y, double z, int size, int index) {
        double v;
        double u;
        int face;
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        if (ax >= ay && ax >= az) {
            face = x > 0.0 ? 0 : 1;
            u = x > 0.0 ? z / ax : -z / ax;
            v = y / ax;
        } else if (ay >= az) {
            face = y > 0.0 ? 2 : 3;
            u = -x / ay;
            v = y > 0.0 ? -z / ay : z / ay;
        } else {
            face = z > 0.0 ? 4 : 5;
            u = z > 0.0 ? -x / az : x / az;
            v = y / az;
        }
        int px = Math.min(size - 1, Math.max(0, (int)((u + 1.0) * 0.5 * (double)size)));
        int py = Math.min(size - 1, Math.max(0, (int)((v + 1.0) * 0.5 * (double)size)));
        out.put(face % 3 * size + px).put(face / 3 * size + py).put(index);
        this.faceMask |= 1 << face;
    }

    public int faceMask() {
        return this.faceMask;
    }

    public double stripeY() {
        return this.stripeY;
    }

    public double progress() {
        return this.total == 0 ? 0.0 : (double)this.cursor / (double)this.total;
    }

    public boolean complete() {
        return this.total > 0 && this.cursor == this.total;
    }

    public void reset() {
        this.credit = 0.0;
        this.faceMask = 0;
        this.total = 0;
        this.cursor = 0;
        this.stripeY = -1.0;
        this.surfaces = null;
    }
}

