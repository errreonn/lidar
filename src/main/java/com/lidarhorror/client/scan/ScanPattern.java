/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.scan;

import java.nio.FloatBuffer;

public class ScanPattern {
    private double credit;
    private double sweepProgress;
    private int sequence;
    private int sweepCursor;
    private int sweepTotal;

    public int write(FloatBuffer output, double seconds, double rate, int limit, boolean sweep, double sweepSeconds, double coneDegrees, float projectionX, float projectionY, int width, int height) {
        return this.write(output, seconds, rate, limit, sweep, sweepSeconds, coneDegrees, projectionX, projectionY, width, height, 0);
    }

    public int write(FloatBuffer output, double seconds, double rate, int limit, boolean sweep, double sweepSeconds, double coneDegrees, float projectionX, float projectionY, int width, int height, int sizeTier) {
        output.clear();
        seconds = Math.max(0.0, Math.min(0.25, seconds));
        this.credit += seconds * rate;
        int scheduled = (int)Math.floor(this.credit + 1.0E-9);
        int samples = Math.min(limit, scheduled);
        this.credit = Math.max(0.0, this.credit - (double)scheduled);
        if (sweep) {
            if (this.sweepTotal == 0) {
                this.sweepTotal = Math.max(1, (int)Math.round(rate * sweepSeconds));
            }
            scheduled = Math.min(scheduled, this.sweepTotal - this.sweepCursor);
            samples = Math.min(samples, scheduled);
        }
        double radius = Math.tan(Math.toRadians(coneDegrees / 2.0));
        for (int i = 0; i < samples; ++i) {
            double v;
            double u;
            double a = ScanPattern.unitHash(this.sequence++);
            double b = ScanPattern.unitHash(this.sequence++);
            if (sweep) {
                double step = 0.6 * (double)scheduled / (double)this.sweepTotal;
                double heightNow = 0.2 + 0.6 * (double)(this.sweepCursor + scheduled) / (double)this.sweepTotal;
                double bottom = heightNow * 0.985;
                double top = (heightNow + step) * 1.015;
                double textureU = a;
                double textureV = bottom + b * (top - bottom);
                u = 0.5 + (textureU - 0.5) * radius * (double)projectionX;
                v = 0.5 + (0.5 - textureV) * radius * (double)projectionY;
                if (sizeTier > 0) {
                    double widthHalf = Math.min(0.5, 0.5 * radius * (double)projectionX);
                    double heightHalf = Math.min(0.5, 0.3 * radius * (double)projectionY);
                    widthHalf += (0.5 - widthHalf) * (double)sizeTier / 3.0;
                    heightHalf += (0.5 - heightHalf) * (double)sizeTier / 3.0;
                    double row = ((double)this.sweepCursor + ((double)i + b) * (double)scheduled / (double)samples) / (double)this.sweepTotal;
                    u = 0.5 + (a * 2.0 - 1.0) * widthHalf;
                    v = 0.5 + (1.0 - row * 2.0) * heightHalf;
                }
            } else {
                double r = Math.sqrt(a) * radius;
                double angle = b * Math.PI * 2.0;
                u = 0.5 + 0.5 * r * Math.cos(angle) * (double)projectionX;
                v = 0.5 + 0.5 * r * Math.sin(angle) * (double)projectionY;
            }
            output.put((float)Math.floor(u * (double)width)).put((float)Math.floor(v * (double)height)).put(i);
        }
        if (sweep) {
            this.sweepCursor += scheduled;
            this.sweepProgress = (double)this.sweepCursor / (double)this.sweepTotal;
        }
        output.flip();
        return samples;
    }

    static double unitHash(int value) {
        int x = value + -1640531527;
        x = (x ^ x >>> 16) * 569420461;
        x = (x ^ x >>> 15) * 1935289751;
        return (double)((long)(x ^ x >>> 15) & 0xFFFFFFFFL) / 4.294967296E9;
    }

    public double progress() {
        return this.sweepProgress;
    }

    public boolean sweepComplete() {
        return this.sweepTotal > 0 && this.sweepCursor == this.sweepTotal;
    }

    public void reset() {
        this.sweepProgress = 0.0;
        this.credit = 0.0;
        this.sweepTotal = 0;
        this.sweepCursor = 0;
    }
}

