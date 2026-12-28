/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HitGeometry {
    public static AnomalyGeometry.Mesh interior(long seed) {
        int i;
        ArrayList<Float> vertices = new ArrayList<Float>();
        Random random = new Random(seed);
        for (int row = 0; row < 8; ++row) {
            for (int col = 0; col < 32; ++col) {
                double a = (double)col * Math.PI / 16.0;
                double b = (double)(col + 1) * Math.PI / 16.0;
                double lo = -0.72 + (double)row * 0.18;
                double hi = lo + 0.18;
                double r = 0.68 + 0.11 * Math.sin((double)row * 2.3 + (double)col * 0.55);
                double[] p = HitGeometry.point(a, lo, r);
                double[] q = HitGeometry.point(b, lo, r);
                double[] s = HitGeometry.point(a, hi, r + 0.045);
                double[] t = HitGeometry.point(b, hi, r + 0.045);
                HitGeometry.tri(vertices, p, q, t);
                HitGeometry.tri(vertices, p, t, s);
            }
        }
        for (i = 0; i < 22; ++i) {
            double a = (double)i * Math.PI / 11.0;
            double[] base = HitGeometry.point(a, i % 2 == 0 ? 0.38 : -0.38, 0.63);
            double[] tip = HitGeometry.point(a, i % 2 == 0 ? 0.08 : -0.08, 0.43);
            double dx = Math.cos(a) * 0.06;
            double dz = Math.sin(a) * 0.06;
            double[] p = new double[]{base[0] + dx, base[1], base[2] + dz};
            double[] q = new double[]{base[0] - dz, base[1], base[2] + dx};
            double[] r = new double[]{base[0] - dx, base[1], base[2] - dz};
            double[] s = new double[]{base[0] + dz, base[1], base[2] - dx};
            HitGeometry.tri(vertices, p, q, tip);
            HitGeometry.tri(vertices, q, r, tip);
            HitGeometry.tri(vertices, r, s, tip);
            HitGeometry.tri(vertices, s, p, tip);
        }
        for (i = 0; i < 32; ++i) {
            for (int sign : new int[]{-1, 1}) {
                HitGeometry.tri(vertices, HitGeometry.point((double)i * Math.PI / 16.0, (double)sign * 0.72, 0.7), HitGeometry.point((double)(i + 1) * Math.PI / 16.0, (double)sign * 0.72, 0.7), new double[]{0.0, (double)sign * 0.8, 0.0});
            }
        }
        for (int finger = 0; finger < 5; ++finger) {
            for (int part = 0; part < 5; ++part) {
                double x = -0.36 + (double)finger * 0.16;
                double y = -0.38 + (double)part * 0.13;
                double z = 0.32 + Math.sin((double)part * 0.4 + (double)finger) * 0.08;
                double w = 0.025 + random.nextDouble() * 0.012;
                HitGeometry.tri(vertices, new double[]{x - w, y, z}, new double[]{x + w, y, z}, new double[]{x + w, y + 0.14, z + 0.025});
                HitGeometry.tri(vertices, new double[]{x - w, y, z}, new double[]{x + w, y + 0.14, z + 0.025}, new double[]{x - w, y + 0.14, z + 0.025});
            }
        }
        float[] data = new float[vertices.size()];
        for (int i2 = 0; i2 < data.length; ++i2) {
            data[i2] = ((Float)vertices.get(i2)).floatValue();
        }
        double[] cumulative = new double[data.length / 9];
        double area = 0.0;
        for (int i3 = 0; i3 < data.length; i3 += 9) {
            double ax = data[i3 + 3] - data[i3];
            double ay = data[i3 + 4] - data[i3 + 1];
            double az = data[i3 + 5] - data[i3 + 2];
            double bx = data[i3 + 6] - data[i3];
            double by = data[i3 + 7] - data[i3 + 1];
            double bz = data[i3 + 8] - data[i3 + 2];
            double nx = ay * bz - az * by;
            double ny = az * bx - ax * bz;
            double nz = ax * by - ay * bx;
            cumulative[i3 / 9] = area += Math.sqrt(nx * nx + ny * ny + nz * nz) * 0.5;
        }
        return new AnomalyGeometry.Mesh(data, 1.6, 1.6, 1.6, area, cumulative, new AnomalyGeometry.Point(0.0, 0.0, 0.0), null);
    }

    private static double[] point(double angle, double y, double radius) {
        return new double[]{Math.cos(angle) * radius, y, Math.sin(angle) * radius};
    }

    private static void tri(List<Float> out, double[] a, double[] b, double[] c) {
        double[][] dArrayArray = new double[][]{a, b, c};
        int n = dArrayArray.length;
        for (int i = 0; i < n; ++i) {
            double[] p;
            for (double value : p = dArrayArray[i]) {
                out.add(Float.valueOf((float)value));
            }
        }
    }
}

