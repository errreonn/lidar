/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.horror.shape;

import java.util.Random;

public class FaultVolume {
    public final double x;
    public final double y;
    public final double z;
    public final double width;
    public final double height;
    public final double depth;
    public final int shape;
    private final double[] u;
    private final double[] v;
    private final double[] n;

    public FaultVolume(double x, double y, double z, long seed) {
        this.x = x;
        this.y = y;
        this.z = z;
        Random r = new Random(seed);
        this.shape = r.nextInt(3);
        this.width = 10.0 + r.nextDouble() * 20.0;
        this.height = this.shape == 1 ? this.width : 10.0 + r.nextDouble() * 20.0;
        this.depth = 10.0 + r.nextDouble() * 20.0;
        double a = r.nextDouble() * Math.PI * 2.0;
        double b = Math.acos(r.nextDouble() * 2.0 - 1.0);
        double c = r.nextDouble() * Math.PI * 2.0;
        double[] first = new double[]{Math.cos(a) * Math.cos(b), -Math.sin(b), Math.sin(a) * Math.cos(b)};
        double[] second = new double[]{-Math.sin(a), 0.0, Math.cos(a)};
        this.n = new double[]{Math.cos(a) * Math.sin(b), Math.cos(b), Math.sin(a) * Math.sin(b)};
        this.u = new double[3];
        this.v = new double[3];
        for (int i = 0; i < 3; ++i) {
            this.u[i] = first[i] * Math.cos(c) + second[i] * Math.sin(c);
            this.v[i] = -first[i] * Math.sin(c) + second[i] * Math.cos(c);
        }
    }

    public boolean contains(double px, double py, double pz) {
        double dx = px - this.x;
        double dy = py - this.y;
        double dz = pz - this.z;
        double vertical = FaultVolume.dot(this.v, dx, dy, dz) / this.height;
        double horizontal = FaultVolume.dot(this.u, dx, dy, dz) / this.width;
        if (Math.abs(FaultVolume.dot(this.n, dx, dy, dz)) > this.depth * 0.5 || Math.abs(vertical) > 0.5) {
            return false;
        }
        return Math.abs(horizontal) <= (this.shape == 0 ? 0.25 - 0.5 * vertical : 0.5);
    }

    public double[] world(double horizontal, double vertical, double normal) {
        return new double[]{this.x + this.u[0] * horizontal + this.v[0] * vertical + this.n[0] * normal, this.y + this.u[1] * horizontal + this.v[1] * vertical + this.n[1] * normal, this.z + this.u[2] * horizontal + this.v[2] * vertical + this.n[2] * normal};
    }

    public double travel(double px, double py, double pz) {
        return FaultVolume.dot(this.n, px - this.x, py - this.y, pz - this.z) / this.depth + 0.5;
    }

    private static double dot(double[] a, double x, double y, double z) {
        return a[0] * x + a[1] * y + a[2] * z;
    }
}

