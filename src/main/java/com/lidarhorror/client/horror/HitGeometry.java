package com.lidarhorror.client.horror;

import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HitGeometry {
   public static AnomalyGeometry.Mesh interior(long seed) {
      ArrayList<Float> vertices = new ArrayList<>();
      Random random = new Random(seed);

      for (int row = 0; row < 8; row++) {
         for (int col = 0; col < 32; col++) {
            double a = col * Math.PI / 16.0;
            double b = (col + 1) * Math.PI / 16.0;
            double lo = -0.72 + row * 0.18;
            double hi = lo + 0.18;
            double r = 0.68 + 0.11 * Math.sin(row * 2.3 + col * 0.55);
            double[] p = point(a, lo, r);
            double[] q = point(b, lo, r);
            double[] s = point(a, hi, r + 0.045);
            double[] t = point(b, hi, r + 0.045);
            tri(vertices, p, q, t);
            tri(vertices, p, t, s);
         }
      }

      for (int i = 0; i < 22; i++) {
         double a = i * Math.PI / 11.0;
         double[] base = point(a, i % 2 == 0 ? 0.38 : -0.38, 0.63);
         double[] tip = point(a, i % 2 == 0 ? 0.08 : -0.08, 0.43);
         double dx = Math.cos(a) * 0.06;
         double dz = Math.sin(a) * 0.06;
         double[] p = new double[]{base[0] + dx, base[1], base[2] + dz};
         double[] q = new double[]{base[0] - dz, base[1], base[2] + dx};
         double[] r = new double[]{base[0] - dx, base[1], base[2] - dz};
         double[] s = new double[]{base[0] + dz, base[1], base[2] - dx};
         tri(vertices, p, q, tip);
         tri(vertices, q, r, tip);
         tri(vertices, r, s, tip);
         tri(vertices, s, p, tip);
      }

      for (int i = 0; i < 32; i++) {
         for (int sign : new int[]{-1, 1}) {
            tri(vertices, point(i * Math.PI / 16.0, sign * 0.72, 0.7), point((i + 1) * Math.PI / 16.0, sign * 0.72, 0.7), new double[]{0.0, sign * 0.8, 0.0});
         }
      }

      for (int finger = 0; finger < 5; finger++) {
         for (int part = 0; part < 5; part++) {
            double x = -0.36 + finger * 0.16;
            double y = -0.38 + part * 0.13;
            double z = 0.32 + Math.sin(part * 0.4 + finger) * 0.08;
            double w = 0.025 + random.nextDouble() * 0.012;
            tri(vertices, new double[]{x - w, y, z}, new double[]{x + w, y, z}, new double[]{x + w, y + 0.14, z + 0.025});
            tri(vertices, new double[]{x - w, y, z}, new double[]{x + w, y + 0.14, z + 0.025}, new double[]{x - w, y + 0.14, z + 0.025});
         }
      }

      float[] data = new float[vertices.size()];

      for (int i = 0; i < data.length; i++) {
         data[i] = vertices.get(i);
      }

      double[] cumulative = new double[data.length / 9];
      double area = 0.0;

      for (int i = 0; i < data.length; i += 9) {
         double ax = data[i + 3] - data[i];
         double ay = data[i + 4] - data[i + 1];
         double az = data[i + 5] - data[i + 2];
         double bx = data[i + 6] - data[i];
         double by = data[i + 7] - data[i + 1];
         double bz = data[i + 8] - data[i + 2];
         double nx = ay * bz - az * by;
         double ny = az * bx - ax * bz;
         double nz = ax * by - ay * bx;
         area += Math.sqrt(nx * nx + ny * ny + nz * nz) * 0.5;
         cumulative[i / 9] = area;
      }

      return new AnomalyGeometry.Mesh(data, 1.6, 1.6, 1.6, area, cumulative, new AnomalyGeometry.Point(0.0, 0.0, 0.0), null);
   }

   private static double[] point(double angle, double y, double radius) {
      return new double[]{Math.cos(angle) * radius, y, Math.sin(angle) * radius};
   }

   private static void tri(List<Float> out, double[] a, double[] b, double[] c) {
      for (double[] p : new double[][]{a, b, c}) {
         for (double value : p) {
            out.add((float)value);
         }
      }
   }
}
