/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.horror.shape;

import com.lidarhorror.horror.ManifestationForm;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class AnomalyGeometry {
    public static final double STANDING_HEIGHT = 4.65;

    public static Mesh build(ManifestationForm form, double requestedHeight, long seed, float phase) {
        return AnomalyGeometry.build(form, requestedHeight, seed, phase, false);
    }

    public static Mesh build(ManifestationForm form, double requestedHeight, long seed, float phase, boolean referenceFace) {
        double height = form.fixedAnatomy() ? 4.65 : (Double.isFinite(requestedHeight) ? Math.max(0.35, Math.min(5.0, requestedHeight)) : 4.65);
        Builder mesh = new Builder();
        Random random = new Random(seed);
        if (form == ManifestationForm.RING) {
            for (int i = 0; i < 80; ++i) {
                double a = (double)i * Math.PI * 2.0 / 80.0;
                double b = (double)(i + 1) * Math.PI * 2.0 / 80.0;
                mesh.limb(new Point(Math.cos(a) * height, 0.02, Math.sin(a) * height), new Point(Math.cos(b) * height, 0.02, Math.sin(b) * height), 0.018, 0.018, 4);
            }
            return mesh.finish(0.05, false, height * 2.0 + 0.1);
        }
        if (form == ManifestationForm.BEACON) {
            for (int i = 0; i < 4; ++i) {
                double x = ((double)(i % 2) - 0.5) * 0.11;
                double z = ((double)(i / 2) - 0.5) * 0.11;
                mesh.limb(new Point(x, 0.0, z), new Point(x, height, z), 0.014, 0.006, 4);
            }
            mesh.ball(new Point(0.0, height * 0.18, 0.0), 0.15, 0.08, 0.15, 10, 6);
            return mesh.finish(height, false);
        }
        if (form == ManifestationForm.BARRIER) {
            mesh.box(-0.44, 0.0, -0.06, 0.44, height, 0.06);
            for (int i = 0; i < 5; ++i) {
                mesh.limb(new Point(-0.4, (double)i * height / 5.0, -0.09), new Point(0.4, ((double)i + 0.5) * height / 5.0, -0.09), 0.018, 0.012, 5);
            }
            return mesh.finish(height, false);
        }
        if (form == ManifestationForm.HAND) {
            AnomalyGeometry.hand(mesh, new Point(0.0, height * 0.62, 0.0), height * 0.8, 1, random);
            return mesh.finish(height, false);
        }
        double unfold = Math.max(0.0, Math.min(1.0, (height - 1.0) / 3.6500000000000004));
        double rx = 0.265 + 0.115 * unfold;
        double ry = 0.25 + 0.2 * unfold;
        double rz = 0.205 + 0.08 * unfold;
        double headY = height - ry - 0.045;
        double headZ = unfold < 0.4 ? -0.13 : 0.0;
        double tilt = 0.14 + 0.2 * Math.sin((double)seed * 0.17) + 0.015 * Math.sin((double)phase * 0.7);
        if (form.headOnly()) {
            rx = height * 0.43;
            ry = height * 0.48;
            rz = height * 0.31;
            headY = height * 0.5;
            headZ = 0.0;
        }
        AnomalyGeometry.head(mesh, headY, headZ, rx, ry, rz, tilt, random, referenceFace);
        if (form.headOnly()) {
            return mesh.finish(height, false, height * 1.1);
        }
        int headEnd = mesh.count;
        ArrayList<int[]> arms = new ArrayList<int[]>();
        double hips = 0.19 + height * 0.285;
        double shoulders = Math.max(hips + 0.09, headY - ry * 0.88);
        double shoulderWidth = 0.22 + 0.16 * unfold;
        Point neck = new Point(-0.015, headY - ry * 0.82, headZ + 0.1);
        Point chest = new Point(0.0, shoulders - 0.1, 0.07);
        Point waist = new Point(0.015, hips, 0.03);
        mesh.limb(neck, chest, 0.1, 0.16, 14);
        mesh.limb(chest, waist, 0.16 + 0.035 * unfold, 0.095, 16);
        Point mantleLeft = new Point(-shoulderWidth * 0.94, shoulders - 0.02, 0.06);
        Point mantleRight = new Point(shoulderWidth * 0.89, shoulders - 0.14, 0.065);
        Point lowerLeft = new Point(-0.15, hips + 0.1, 0.13);
        Point lowerRight = new Point(0.13, hips - 0.035, 0.12);
        mesh.quad(mantleLeft, mantleRight, lowerRight, lowerLeft);
        mesh.quad(mantleLeft.add(new Point(0.0, 0.0, 0.1)), lowerLeft.add(new Point(0.0, 0.0, 0.1)), lowerRight.add(new Point(0.0, 0.0, 0.1)), mantleRight.add(new Point(0.0, 0.0, 0.1)));
        for (int fold = 0; fold < 5; ++fold) {
            double x = (double)(fold - 2) * 0.059;
            mesh.triangle(new Point(x - 0.035, hips + 0.16, 0.12), new Point(x + 0.03, hips + 0.12, 0.13), new Point(x + 0.014, Math.max(0.2, hips - 0.15 - random.nextDouble() * 0.12), 0.08));
        }
        for (int side : new int[]{-1, 1}) {
            int armStart = mesh.count;
            Point shoulder = new Point((double)side * shoulderWidth, shoulders - 0.06 - (double)side * 0.045 * unfold, 0.025);
            Point elbow = new Point((double)side * (0.39 + 0.025 * unfold), Math.max(0.16, hips * 0.9), 0.06 + 0.08 * (1.0 - unfold));
            Point wrist = new Point((double)side * (0.3 + 0.055 * unfold), Math.max(0.11, hips * 0.34), -0.055);
            mesh.limb(chest, shoulder, 0.145, 0.095, 12);
            mesh.limb(shoulder, elbow, 0.088, 0.062, 10);
            mesh.limb(elbow, wrist, 0.065, 0.033, 10);
            AnomalyGeometry.hand(mesh, wrist, 0.3 + 0.22 * unfold, side, random);
            arms.add(new int[]{armStart, mesh.count, side});
            Point hip = new Point((double)side * 0.075, hips, 0.04);
            Point knee = new Point((double)side * (0.18 + 0.1 * (1.0 - unfold)), Math.max(0.12, hips * 0.43), -0.09 - 0.08 * (1.0 - unfold));
            Point ankle = new Point((double)side * (0.15 + 0.04 * (1.0 - unfold)), 0.055, 0.065);
            mesh.limb(waist, hip, 0.095, 0.082, 10);
            mesh.limb(hip, knee, 0.078, 0.052, 10);
            mesh.limb(knee, ankle, 0.052, 0.028, 10);
            mesh.limb(ankle, new Point(ankle.x, 0.022, -0.1), 0.034, 0.023, 8);
        }
        for (int i = 0; i < 7; ++i) {
            double y = hips + (shoulders - hips) * (0.32 + (double)i * 0.08);
            double r = 0.095 + (double)i / 7.0 * 0.065;
            mesh.limb(new Point(-r, y, 0.005), new Point(0.0, y - 0.025, -0.105), 0.014, 0.009, 5);
            mesh.limb(new Point(0.0, y - 0.025, -0.105), new Point(r, y + 0.007, 0.005), 0.009, 0.014, 5);
        }
        return AnomalyGeometry.pose(form, mesh.finish(height, false), headEnd, arms);
    }

    private static Mesh pose(ManifestationForm form, Mesh original, int headEnd, List<int[]> arms) {
        int i;
        double minX;
        if (form != ManifestationForm.CEILING && form.ordinal() <= ManifestationForm.BARRIER.ordinal() || form == ManifestationForm.FLOATING) {
            return original;
        }
        float[] data = (float[])original.vertices.clone();
        Point eyes = original.eyes;
        FaceFrame face = original.face;
        if (form == ManifestationForm.BACK_LOOK) {
            Point c = face.center;
            Transform t = new Transform(new Point(-1.0, 0.0, 0.0), new Point(0.0, 1.0, 0.0), new Point(0.0, 0.0, -1.0), new Point(2.0 * c.x, 0.0, 2.0 * c.z));
            AnomalyGeometry.transform(data, 0, headEnd, t);
            eyes = t.apply(eyes);
            face = t.face(face);
        }
        if (form == ManifestationForm.ARMS_SPREAD || form == ManifestationForm.REACHING || form == ManifestationForm.FLYING || form == ManifestationForm.JOINTS) {
            for (int[] range : arms) {
                double side = range[2];
                double shoulder = 3.68;
                Transform t = form == ManifestationForm.REACHING ? new Transform(new Point(1.0, 0.0, 0.0), new Point(0.0, 0.18, 0.98), new Point(0.0, -0.98, 0.18), new Point(0.0, shoulder * 0.8200000000000001, -shoulder * 0.98)) : new Transform(new Point(0.0, side, 0.0), new Point(-side, 0.0, 0.0), new Point(0.0, 0.0, 1.0), new Point(side * (shoulder + 0.36), shoulder - 0.36, 0.0));
                AnomalyGeometry.transform(data, range[0], range[1], t);
            }
        }
        if (form == ManifestationForm.HEADLESS || form == ManifestationForm.ARMLESS || form == ManifestationForm.JOINTS) {
            float[] filtered = new float[data.length];
            int at = 0;
            for (int i2 = 0; i2 < data.length; i2 += 9) {
                boolean keep;
                boolean arm = false;
                for (int[] range : arms) {
                    if (i2 < range[0] || i2 >= range[1]) continue;
                    arm = true;
                }
                boolean bl = form == ManifestationForm.HEADLESS ? i2 >= headEnd : (form == ManifestationForm.ARMLESS ? !arm : (keep = arm));
                if (!keep) continue;
                System.arraycopy(data, i2, filtered, at, 9);
                at += 9;
            }
            data = Arrays.copyOf(filtered, at);
            if (form != ManifestationForm.ARMLESS) {
                face = null;
            }
        }
        if (form == ManifestationForm.BROKEN || form == ManifestationForm.GLITCHED) {
            for (int i3 = headEnd; i3 < data.length; i3 += 3) {
                double y = data[i3 + 1];
                if (form == ManifestationForm.BROKEN && (double)Math.abs(data[i3]) > 0.2 && y > 1.2 && y < 3.4) {
                    int n = i3;
                    data[n] = data[n] + (float)(0.14 * Math.sin(y * 5.0));
                    int n2 = i3 + 2;
                    data[n2] = data[n2] + (float)(0.25 * Math.sin(y * 3.0));
                }
                if (form != ManifestationForm.GLITCHED || ((int)(y * 7.0) & 3) != 1) continue;
                int n = i3;
                data[n] = data[n] + 0.18f;
                int n3 = i3 + 2;
                data[n3] = data[n3] - 0.13f;
            }
        }
        Transform whole = null;
        if (form == ManifestationForm.LEANING) {
            whole = new Transform(new Point(1.0, 0.0, 0.0), new Point(0.18, 1.0, 0.0), new Point(0.0, 0.0, 1.0), new Point(0.0, 0.0, 0.0));
        }
        if (form == ManifestationForm.LYING) {
            whole = new Transform(new Point(1.0, 0.0, 0.0), new Point(0.0, 0.0, 1.0), new Point(0.0, -1.0, 0.0), new Point(0.0, 0.0, 0.0));
        }
        if (form == ManifestationForm.CEILING) {
            whole = new Transform(new Point(1.0, 0.0, 0.0), new Point(0.0, 0.0, 1.0), new Point(0.0, 1.0, 0.0), new Point(0.0, 0.0, 0.0));
        }
        if (form == ManifestationForm.FLYING) {
            whole = new Transform(new Point(1.0, 0.0, 0.0), new Point(0.0, 0.94, -0.342), new Point(0.0, 0.342, 0.94), new Point(0.0, 0.0, 0.0));
        }
        if (whole != null) {
            AnomalyGeometry.transform(data, 0, data.length, whole);
            eyes = whole.apply(eyes);
            face = whole.face(face);
        }
        double minY = Double.POSITIVE_INFINITY;
        for (int i4 = 1; i4 < data.length; i4 += 3) {
            minY = Math.min(minY, (double)data[i4]);
        }
        if (form == ManifestationForm.LYING || form == ManifestationForm.CEILING || form == ManifestationForm.JOINTS || minY < 0.0) {
            Transform shift = new Transform(new Point(1.0, 0.0, 0.0), new Point(0.0, 1.0, 0.0), new Point(0.0, 0.0, 1.0), new Point(0.0, -minY, 0.0));
            AnomalyGeometry.transform(data, 0, data.length, shift);
            eyes = shift.apply(eyes);
            face = shift.face(face);
        }
        double minZ = minX = Double.POSITIVE_INFINITY;
        double maxX = -minX;
        double maxY = 0.0;
        double maxZ = -minX;
        double total = 0.0;
        double[] areas = new double[data.length / 9];
        for (i = 0; i < data.length; i += 3) {
            minX = Math.min(minX, (double)data[i]);
            maxX = Math.max(maxX, (double)data[i]);
            maxY = Math.max(maxY, (double)data[i + 1]);
            minZ = Math.min(minZ, (double)data[i + 2]);
            maxZ = Math.max(maxZ, (double)data[i + 2]);
        }
        for (i = 0; i < data.length; i += 9) {
            Point a = new Point(data[i], data[i + 1], data[i + 2]);
            Point b = new Point(data[i + 3], data[i + 4], data[i + 5]);
            Point c = new Point(data[i + 6], data[i + 7], data[i + 8]);
            areas[i / 9] = total += b.subtract(a).cross(c.subtract(a)).length() * 0.5;
        }
        return new Mesh(data, maxX - minX, maxY, maxZ - minZ, total, areas, eyes, face);
    }

    private static void transform(float[] data, int start, int end, Transform t) {
        for (int i = start; i < end; i += 3) {
            Point p = t.apply(new Point(data[i], data[i + 1], data[i + 2]));
            data[i] = (float)p.x;
            data[i + 1] = (float)p.y;
            data[i + 2] = (float)p.z;
        }
    }

    private static void head(Builder mesh, double cy, double cz, double rx, double ry, double rz, double tilt, Random random, boolean referenceFace) {
        mesh.eyes = AnomalyGeometry.headTransform(new Point(0.0, ry * 0.23, -rz * 0.99), cy, cz, tilt);
        mesh.faceCenter = AnomalyGeometry.headTransform(new Point(0.0, 0.0, 0.0), cy, cz, tilt);
        mesh.faceRight = AnomalyGeometry.headTransform(new Point(rx, 0.0, 0.0), cy, cz, tilt);
        mesh.faceUp = AnomalyGeometry.headTransform(new Point(0.0, ry, 0.0), cy, cz, tilt);
        mesh.faceFront = AnomalyGeometry.headTransform(new Point(0.0, 0.0, -rz), cy, cz, tilt);
        int slices = 72;
        int rings = 48;
        for (int ring = 0; ring < rings; ++ring) {
            for (int slice = 0; slice < slices; ++slice) {
                double p0 = Math.PI * (double)ring / (double)rings;
                double p1 = Math.PI * (double)(ring + 1) / (double)rings;
                double t0 = Math.PI * 2 * (double)slice / (double)slices;
                double t1 = Math.PI * 2 * (double)(slice + 1) / (double)slices;
                Point a = AnomalyGeometry.skull(p0, t0, rx, ry, rz);
                Point b = AnomalyGeometry.skull(p1, t0, rx, ry, rz);
                Point c = AnomalyGeometry.skull(p1, t1, rx, ry, rz);
                Point d = AnomalyGeometry.skull(p0, t1, rx, ry, rz);
                Point mid = a.add(b).add(c).add(d).scale(0.25);
                if (!referenceFace && AnomalyGeometry.opening(mid.x / rx, mid.y / ry)) continue;
                mesh.quad(AnomalyGeometry.headTransform(a, cy, cz, tilt), AnomalyGeometry.headTransform(b, cy, cz, tilt), AnomalyGeometry.headTransform(c, cy, cz, tilt), AnomalyGeometry.headTransform(d, cy, cz, tilt));
            }
        }
        if (!referenceFace) {
            for (int side : new int[]{-1, 1}) {
                Point pupil = new Point((double)side * rx * 0.42, ry * 0.23, -rz * 0.99);
                mesh.ball(AnomalyGeometry.headTransform(pupil, cy, cz, tilt), rx * 0.038, ry * 0.045, rz * 0.047, 8, 6);
            }
        }
        for (int row : new int[]{-1, 1}) {
            for (int tooth = 0; tooth < 19; ++tooth) {
                double nx = (double)(tooth - 9) / 10.35;
                double x = rx * nx;
                double grin = -0.34 + 0.24 * nx * nx;
                double opening = 0.185 * Math.sqrt(Math.max(0.05, 1.0 - nx * nx));
                double baseY = ry * (grin + (double)row * opening);
                double length = ry * (0.105 + random.nextDouble() * 0.085);
                double width = rx * (0.02 + random.nextDouble() * 0.013);
                double z = -rz * Math.sqrt(Math.max(0.1, 1.0 - nx * nx)) * 0.97;
                Point left = AnomalyGeometry.headTransform(new Point(x - width, baseY, z), cy, cz, tilt);
                Point right = AnomalyGeometry.headTransform(new Point(x + width, baseY, z), cy, cz, tilt);
                Point back = AnomalyGeometry.headTransform(new Point(x, baseY, z + rz * 0.19), cy, cz, tilt);
                Point tip = AnomalyGeometry.headTransform(new Point(x + (random.nextDouble() - 0.5) * width, baseY - (double)row * length, z - rz * 0.035), cy, cz, tilt);
                if (referenceFace) continue;
                mesh.triangle(left, right, tip);
                mesh.triangle(right, back, tip);
                mesh.triangle(back, left, tip);
            }
        }
        Point a = AnomalyGeometry.headTransform(new Point(-rx * 0.96, ry * 0.43, -rz * 0.64), cy, cz, tilt);
        Point b = AnomalyGeometry.headTransform(new Point(rx * 0.87, ry * 0.54, -rz * 0.62), cy, cz, tilt);
        mesh.limb(a, b, ry * 0.1, ry * 0.075, 7);
        Point c0 = AnomalyGeometry.headTransform(new Point(-rx * 1.17, ry * 0.52, -rz * 0.57), cy, cz, tilt);
        Point c1 = AnomalyGeometry.headTransform(new Point(-rx * 0.95, ry * 0.86, -rz * 0.32), cy, cz, tilt);
        Point c2 = AnomalyGeometry.headTransform(new Point(rx * 0.55, ry * 1.035, -rz * 0.27), cy, cz, tilt);
        Point c3 = AnomalyGeometry.headTransform(new Point(rx * 1.035, ry * 0.57, -rz * 0.6), cy, cz, tilt);
        Point back = new Point(0.0, 0.0, rz * 0.86);
        mesh.quad(c0, c1, c2, c3);
        mesh.quad(c3.add(back), c2.add(back), c1.add(back), c0.add(back));
        mesh.quad(c0, c0.add(back), c1.add(back), c1);
        mesh.quad(c1, c1.add(back), c2.add(back), c2);
        mesh.quad(c2, c2.add(back), c3.add(back), c3);
    }

    private static boolean opening(double x, double y) {
        double grin = -0.34 + 0.24 * x * x;
        if (x * x / 0.81 + (y - grin) * (y - grin) / 0.04409999999999999 < 1.0) {
            return true;
        }
        for (int side : new int[]{-1, 1}) {
            if (!(Math.pow((x - (double)side * 0.42) / 0.13, 2.0) + Math.pow((y - 0.23) / 0.085, 2.0) < 1.0)) continue;
            return true;
        }
        return false;
    }

    private static Point skull(double p, double t, double rx, double ry, double rz) {
        double y = Math.cos(p);
        double w = y > 0.35 ? 1.05 : 1.0 - 0.22 * Math.max(0.0, -y);
        return new Point(rx * Math.sin(p) * Math.cos(t) * w, ry * y, rz * Math.sin(p) * Math.sin(t));
    }

    private static Point headTransform(Point p, double cy, double cz, double tilt) {
        return new Point(p.x * Math.cos(tilt) - p.y * Math.sin(tilt), cy + p.x * Math.sin(tilt) + p.y * Math.cos(tilt), cz + p.z);
    }

    private static void hand(Builder mesh, Point wrist, double size, int side, Random random) {
        Point palm = wrist.add(new Point((double)side * size * 0.015, -size * 0.18, 0.0));
        mesh.limb(wrist, palm, size * 0.074, size * 0.09, 8);
        for (int finger = 0; finger < 4; ++finger) {
            double spread = ((double)finger - 1.5) * size * 0.063;
            Point base = palm.add(new Point(spread, -size * 0.08, 0.0));
            Point bend = base.add(new Point(spread * 0.45, -size * (0.22 + random.nextDouble() * 0.06), -size * 0.065));
            Point tip = bend.add(new Point(-spread * 0.25, -size * (0.18 + random.nextDouble() * 0.04), size * 0.025));
            mesh.limb(base, bend, size * 0.021, size * 0.015, 5);
            mesh.limb(bend, tip, size * 0.015, 0.002, 5);
        }
        mesh.limb(palm, palm.add(new Point((double)side * size * 0.19, -size * 0.23, -size * 0.02)), size * 0.034, 0.005, 6);
    }

    public record Mesh(float[] vertices, double width, double height, double depth, double area, double[] cumulativeArea, Point eyes, FaceFrame face) {
        public int triangles() {
            return this.vertices.length / 9;
        }

        public Point sample(Random random) {
            double target = random.nextDouble() * this.area;
            int triangle = Arrays.binarySearch(this.cumulativeArea, target);
            if (triangle < 0) {
                triangle = -triangle - 1;
            }
            triangle = Math.min(triangle, this.triangles() - 1);
            int at = triangle * 9;
            double u = Math.sqrt(random.nextDouble());
            double v = random.nextDouble();
            double a = 1.0 - u;
            double b = u * (1.0 - v);
            double c = u * v;
            return new Point(a * (double)this.vertices[at] + b * (double)this.vertices[at + 3] + c * (double)this.vertices[at + 6], a * (double)this.vertices[at + 1] + b * (double)this.vertices[at + 4] + c * (double)this.vertices[at + 7], a * (double)this.vertices[at + 2] + b * (double)this.vertices[at + 5] + c * (double)this.vertices[at + 8]);
        }
    }

    private static final class Builder {
        private Point eyes = new Point(0.0, 0.0, 0.0);
        private Point faceCenter;
        private Point faceRight;
        private Point faceUp;
        private Point faceFront;
        private float[] vertices = new float[65536];
        private int count;

        private Builder() {
        }

        void triangle(Point a, Point b, Point c) {
            this.vertex(a);
            this.vertex(b);
            this.vertex(c);
        }

        void quad(Point a, Point b, Point c, Point d) {
            this.triangle(a, b, c);
            this.triangle(a, c, d);
        }

        private void vertex(Point p) {
            if (this.count + 3 > this.vertices.length) {
                this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
            }
            this.vertices[this.count++] = (float)p.x;
            this.vertices[this.count++] = (float)p.y;
            this.vertices[this.count++] = (float)p.z;
        }

        void limb(Point a, Point b, double r0, double r1, int sides) {
            Point axis = b.subtract(a).normalized();
            Point reference = Math.abs(axis.y) < 0.9 ? new Point(0.0, 1.0, 0.0) : new Point(1.0, 0.0, 0.0);
            Point u = axis.cross(reference).normalized();
            Point v = axis.cross(u).normalized();
            for (int i = 0; i < sides; ++i) {
                double t0 = (double)i * Math.PI * 2.0 / (double)sides;
                double t1 = (double)(i + 1) * Math.PI * 2.0 / (double)sides;
                Point n0 = u.scale(Math.cos(t0)).add(v.scale(Math.sin(t0)));
                Point n1 = u.scale(Math.cos(t1)).add(v.scale(Math.sin(t1)));
                this.quad(a.add(n0.scale(r0)), b.add(n0.scale(r1)), b.add(n1.scale(r1)), a.add(n1.scale(r0)));
                this.triangle(a, a.add(n1.scale(r0)), a.add(n0.scale(r0)));
                this.triangle(b, b.add(n0.scale(r1)), b.add(n1.scale(r1)));
            }
        }

        void ball(Point center, double rx, double ry, double rz, int sides, int rings) {
            for (int i = 0; i < rings; ++i) {
                for (int j = 0; j < sides; ++j) {
                    this.quad(AnomalyGeometry.skull(Math.PI * (double)i / (double)rings, Math.PI * 2 * (double)j / (double)sides, rx, ry, rz).add(center), AnomalyGeometry.skull(Math.PI * (double)(i + 1) / (double)rings, Math.PI * 2 * (double)j / (double)sides, rx, ry, rz).add(center), AnomalyGeometry.skull(Math.PI * (double)(i + 1) / (double)rings, Math.PI * 2 * (double)(j + 1) / (double)sides, rx, ry, rz).add(center), AnomalyGeometry.skull(Math.PI * (double)i / (double)rings, Math.PI * 2 * (double)(j + 1) / (double)sides, rx, ry, rz).add(center));
                }
            }
        }

        void box(double x0, double y0, double z0, double x1, double y1, double z1) {
            Point a = new Point(x0, y0, z0);
            Point b = new Point(x1, y0, z0);
            Point c = new Point(x1, y1, z0);
            Point d = new Point(x0, y1, z0);
            Point e = new Point(x0, y0, z1);
            Point f = new Point(x1, y0, z1);
            Point g = new Point(x1, y1, z1);
            Point h = new Point(x0, y1, z1);
            this.quad(a, b, c, d);
            this.quad(f, e, h, g);
            this.quad(e, a, d, h);
            this.quad(b, f, g, c);
            this.quad(d, c, g, h);
            this.quad(e, f, b, a);
        }

        Mesh finish(double desiredHeight, boolean upsideDown) {
            return this.finish(desiredHeight, upsideDown, 0.9);
        }

        Mesh finish(double desiredHeight, boolean upsideDown, double maximumWidth) {
            double minX;
            float[] data = Arrays.copyOf(this.vertices, this.count);
            double minY = minX = Double.POSITIVE_INFINITY;
            double minZ = minX;
            double maxX = -minX;
            double maxY = -minX;
            double maxZ = -minX;
            for (int i = 0; i < this.count; i += 3) {
                minX = Math.min(minX, (double)data[i]);
                maxX = Math.max(maxX, (double)data[i]);
                minY = Math.min(minY, (double)data[i + 1]);
                maxY = Math.max(maxY, (double)data[i + 1]);
                minZ = Math.min(minZ, (double)data[i + 2]);
                maxZ = Math.max(maxZ, (double)data[i + 2]);
            }
            double yScale = desiredHeight / Math.max(0.01, maxY - minY);
            double cx = (minX + maxX) * 0.5;
            double cz = (minZ + maxZ) * 0.5;
            double xScale = Math.min(1.0, maximumWidth / (maxX - minX));
            double zScale = 1.0;
            if (maximumWidth == 0.9 && desiredHeight < 2.8) {
                double turnScale = Math.min(1.0, 0.9 / Math.hypot((maxX - minX) * xScale, maxZ - minZ));
                xScale *= turnScale;
                zScale = turnScale;
            }
            for (int i = 0; i < this.count; i += 3) {
                data[i] = (float)(((double)data[i] - cx) * xScale);
                data[i + 1] = (float)(((double)data[i + 1] - minY) * yScale);
                if (upsideDown) {
                    data[i + 1] = (float)desiredHeight - data[i + 1];
                }
                data[i + 2] = (float)(((double)data[i + 2] - cz) * zScale);
            }
            double[] areas = new double[this.count / 9];
            double total = 0.0;
            for (int i = 0; i < this.count; i += 9) {
                Point a = new Point(data[i], data[i + 1], data[i + 2]);
                Point b = new Point(data[i + 3], data[i + 4], data[i + 5]);
                Point c = new Point(data[i + 6], data[i + 7], data[i + 8]);
                areas[i / 9] = total += b.subtract(a).cross(c.subtract(a)).length() * 0.5;
            }
            double eyeY = (this.eyes.y - minY) * yScale;
            Point gaze = new Point((this.eyes.x - cx) * xScale, upsideDown ? desiredHeight - eyeY : eyeY, (this.eyes.z - cz) * zScale);
            FaceFrame face = null;
            if (this.faceCenter != null) {
                Point center = this.finished(this.faceCenter, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown);
                Point right = this.finished(this.faceRight, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown).subtract(center);
                Point up = this.finished(this.faceUp, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown).subtract(center);
                Point front = this.finished(this.faceFront, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown).subtract(center);
                double determinant = right.dot(up.cross(front));
                face = new FaceFrame(center, up.cross(front).scale(1.0 / determinant), front.cross(right).scale(1.0 / determinant), right.cross(up).scale(1.0 / determinant));
            }
            return new Mesh(data, (maxX - minX) * xScale, desiredHeight, (maxZ - minZ) * zScale, total, areas, gaze, face);
        }

        private Point finished(Point p, double cx, double minY, double cz, double sx, double sy, double sz, double height, boolean flipped) {
            return new Point((p.x - cx) * sx, flipped ? height - (p.y - minY) * sy : (p.y - minY) * sy, (p.z - cz) * sz);
        }
    }

    public record Point(double x, double y, double z) {
        Point add(Point b) {
            return new Point(this.x + b.x, this.y + b.y, this.z + b.z);
        }

        Point scale(double s) {
            return new Point(this.x * s, this.y * s, this.z * s);
        }

        Point subtract(Point b) {
            return this.add(b.scale(-1.0));
        }

        Point cross(Point b) {
            return new Point(this.y * b.z - this.z * b.y, this.z * b.x - this.x * b.z, this.x * b.y - this.y * b.x);
        }

        double dot(Point b) {
            return this.x * b.x + this.y * b.y + this.z * b.z;
        }

        double length() {
            return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
        }

        Point normalized() {
            double l = this.length();
            return l < 1.0E-10 ? new Point(0.0, 1.0, 0.0) : this.scale(1.0 / l);
        }
    }

    public record FaceFrame(Point center, Point inverseX, Point inverseY, Point inverseZ) {
        public Point normalized(Point point) {
            Point delta = point.subtract(this.center);
            return new Point(delta.dot(this.inverseX), delta.dot(this.inverseY), delta.dot(this.inverseZ));
        }
    }

    private record Transform(Point x, Point y, Point z, Point shift) {
        Point apply(Point p) {
            return this.shift.add(this.x.scale(p.x)).add(this.y.scale(p.y)).add(this.z.scale(p.z));
        }

        Point normal(Point p) {
            double d = this.x.dot(this.y.cross(this.z));
            return this.y.cross(this.z).scale(p.x / d).add(this.z.cross(this.x).scale(p.y / d)).add(this.x.cross(this.y).scale(p.z / d));
        }

        FaceFrame face(FaceFrame f) {
            return f == null ? null : new FaceFrame(this.apply(f.center), this.normal(f.inverseX), this.normal(f.inverseY), this.normal(f.inverseZ));
        }
    }
}

