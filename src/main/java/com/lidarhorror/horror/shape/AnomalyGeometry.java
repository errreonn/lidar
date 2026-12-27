package com.lidarhorror.horror.shape;

import com.lidarhorror.horror.ManifestationForm;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class AnomalyGeometry {
   public static final double STANDING_HEIGHT = 4.65;

   public static AnomalyGeometry.Mesh build(ManifestationForm form, double requestedHeight, long seed, float phase) {
      return build(form, requestedHeight, seed, phase, false);
   }

   public static AnomalyGeometry.Mesh build(ManifestationForm form, double requestedHeight, long seed, float phase, boolean referenceFace) {
      double height = form.fixedAnatomy() ? 4.65 : (Double.isFinite(requestedHeight) ? Math.max(0.35, Math.min(5.0, requestedHeight)) : 4.65);
      AnomalyGeometry.Builder mesh = new AnomalyGeometry.Builder();
      Random random = new Random(seed);
      if (form == ManifestationForm.RING) {
         for (int i = 0; i < 80; i++) {
            double a = i * Math.PI * 2.0 / 80.0;
            double b = (i + 1) * Math.PI * 2.0 / 80.0;
            mesh.limb(
               new AnomalyGeometry.Point(Math.cos(a) * height, 0.02, Math.sin(a) * height),
               new AnomalyGeometry.Point(Math.cos(b) * height, 0.02, Math.sin(b) * height),
               0.018,
               0.018,
               4
            );
         }

         return mesh.finish(0.05, false, height * 2.0 + 0.1);
      } else if (form == ManifestationForm.BEACON) {
         for (int i = 0; i < 4; i++) {
            double x = (i % 2 - 0.5) * 0.11;
            double z = (i / 2 - 0.5) * 0.11;
            mesh.limb(new AnomalyGeometry.Point(x, 0.0, z), new AnomalyGeometry.Point(x, height, z), 0.014, 0.006, 4);
         }

         mesh.ball(new AnomalyGeometry.Point(0.0, height * 0.18, 0.0), 0.15, 0.08, 0.15, 10, 6);
         return mesh.finish(height, false);
      } else if (form == ManifestationForm.BARRIER) {
         mesh.box(-0.44, 0.0, -0.06, 0.44, height, 0.06);

         for (int i = 0; i < 5; i++) {
            mesh.limb(
               new AnomalyGeometry.Point(-0.4, i * height / 5.0, -0.09), new AnomalyGeometry.Point(0.4, (i + 0.5) * height / 5.0, -0.09), 0.018, 0.012, 5
            );
         }

         return mesh.finish(height, false);
      } else if (form == ManifestationForm.HAND) {
         hand(mesh, new AnomalyGeometry.Point(0.0, height * 0.62, 0.0), height * 0.8, 1, random);
         return mesh.finish(height, false);
      } else {
         double unfold = Math.max(0.0, Math.min(1.0, (height - 1.0) / 3.6500000000000004));
         double rx = 0.265 + 0.115 * unfold;
         double ry = 0.25 + 0.2 * unfold;
         double rz = 0.205 + 0.08 * unfold;
         double headY = height - ry - 0.045;
         double headZ = unfold < 0.4 ? -0.13 : 0.0;
         double tilt = 0.14 + 0.2 * Math.sin(seed * 0.17) + 0.015 * Math.sin(phase * 0.7);
         if (form.headOnly()) {
            rx = height * 0.43;
            ry = height * 0.48;
            rz = height * 0.31;
            headY = height * 0.5;
            headZ = 0.0;
         }

         head(mesh, headY, headZ, rx, ry, rz, tilt, random, referenceFace);
         if (form.headOnly()) {
            return mesh.finish(height, false, height * 1.1);
         } else {
            int headEnd = mesh.count;
            ArrayList<int[]> arms = new ArrayList<>();
            double hips = 0.19 + height * 0.285;
            double shoulders = Math.max(hips + 0.09, headY - ry * 0.88);
            double shoulderWidth = 0.22 + 0.16 * unfold;
            AnomalyGeometry.Point neck = new AnomalyGeometry.Point(-0.015, headY - ry * 0.82, headZ + 0.1);
            AnomalyGeometry.Point chest = new AnomalyGeometry.Point(0.0, shoulders - 0.1, 0.07);
            AnomalyGeometry.Point waist = new AnomalyGeometry.Point(0.015, hips, 0.03);
            mesh.limb(neck, chest, 0.1, 0.16, 14);
            mesh.limb(chest, waist, 0.16 + 0.035 * unfold, 0.095, 16);
            AnomalyGeometry.Point mantleLeft = new AnomalyGeometry.Point(-shoulderWidth * 0.94, shoulders - 0.02, 0.06);
            AnomalyGeometry.Point mantleRight = new AnomalyGeometry.Point(shoulderWidth * 0.89, shoulders - 0.14, 0.065);
            AnomalyGeometry.Point lowerLeft = new AnomalyGeometry.Point(-0.15, hips + 0.1, 0.13);
            AnomalyGeometry.Point lowerRight = new AnomalyGeometry.Point(0.13, hips - 0.035, 0.12);
            mesh.quad(mantleLeft, mantleRight, lowerRight, lowerLeft);
            mesh.quad(
               mantleLeft.add(new AnomalyGeometry.Point(0.0, 0.0, 0.1)),
               lowerLeft.add(new AnomalyGeometry.Point(0.0, 0.0, 0.1)),
               lowerRight.add(new AnomalyGeometry.Point(0.0, 0.0, 0.1)),
               mantleRight.add(new AnomalyGeometry.Point(0.0, 0.0, 0.1))
            );

            for (int fold = 0; fold < 5; fold++) {
               double x = (fold - 2) * 0.059;
               mesh.triangle(
                  new AnomalyGeometry.Point(x - 0.035, hips + 0.16, 0.12),
                  new AnomalyGeometry.Point(x + 0.03, hips + 0.12, 0.13),
                  new AnomalyGeometry.Point(x + 0.014, Math.max(0.2, hips - 0.15 - random.nextDouble() * 0.12), 0.08)
               );
            }

            for (int side : new int[]{-1, 1}) {
               int armStart = mesh.count;
               AnomalyGeometry.Point shoulder = new AnomalyGeometry.Point(side * shoulderWidth, shoulders - 0.06 - side * 0.045 * unfold, 0.025);
               AnomalyGeometry.Point elbow = new AnomalyGeometry.Point(side * (0.39 + 0.025 * unfold), Math.max(0.16, hips * 0.9), 0.06 + 0.08 * (1.0 - unfold));
               AnomalyGeometry.Point wrist = new AnomalyGeometry.Point(side * (0.3 + 0.055 * unfold), Math.max(0.11, hips * 0.34), -0.055);
               mesh.limb(chest, shoulder, 0.145, 0.095, 12);
               mesh.limb(shoulder, elbow, 0.088, 0.062, 10);
               mesh.limb(elbow, wrist, 0.065, 0.033, 10);
               hand(mesh, wrist, 0.3 + 0.22 * unfold, side, random);
               arms.add(new int[]{armStart, mesh.count, side});
               AnomalyGeometry.Point hip = new AnomalyGeometry.Point(side * 0.075, hips, 0.04);
               AnomalyGeometry.Point knee = new AnomalyGeometry.Point(
                  side * (0.18 + 0.1 * (1.0 - unfold)), Math.max(0.12, hips * 0.43), -0.09 - 0.08 * (1.0 - unfold)
               );
               AnomalyGeometry.Point ankle = new AnomalyGeometry.Point(side * (0.15 + 0.04 * (1.0 - unfold)), 0.055, 0.065);
               mesh.limb(waist, hip, 0.095, 0.082, 10);
               mesh.limb(hip, knee, 0.078, 0.052, 10);
               mesh.limb(knee, ankle, 0.052, 0.028, 10);
               mesh.limb(ankle, new AnomalyGeometry.Point(ankle.x, 0.022, -0.1), 0.034, 0.023, 8);
            }

            for (int i = 0; i < 7; i++) {
               double y = hips + (shoulders - hips) * (0.32 + i * 0.08);
               double r = 0.095 + i / 7.0 * 0.065;
               mesh.limb(new AnomalyGeometry.Point(-r, y, 0.005), new AnomalyGeometry.Point(0.0, y - 0.025, -0.105), 0.014, 0.009, 5);
               mesh.limb(new AnomalyGeometry.Point(0.0, y - 0.025, -0.105), new AnomalyGeometry.Point(r, y + 0.007, 0.005), 0.009, 0.014, 5);
            }

            return pose(form, mesh.finish(height, false), headEnd, arms);
         }
      }
   }

   private static AnomalyGeometry.Mesh pose(ManifestationForm form, AnomalyGeometry.Mesh original, int headEnd, List<int[]> arms) {
      if ((form == ManifestationForm.CEILING || form.ordinal() > ManifestationForm.BARRIER.ordinal()) && form != ManifestationForm.FLOATING) {
         float[] data = (float[])original.vertices.clone();
         AnomalyGeometry.Point eyes = original.eyes;
         AnomalyGeometry.FaceFrame face = original.face;
         if (form == ManifestationForm.BACK_LOOK) {
            AnomalyGeometry.Point c = face.center;
            AnomalyGeometry.Transform t = new AnomalyGeometry.Transform(
               new AnomalyGeometry.Point(-1.0, 0.0, 0.0),
               new AnomalyGeometry.Point(0.0, 1.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, -1.0),
               new AnomalyGeometry.Point(2.0 * c.x, 0.0, 2.0 * c.z)
            );
            transform(data, 0, headEnd, t);
            eyes = t.apply(eyes);
            face = t.face(face);
         }

         if (form == ManifestationForm.ARMS_SPREAD
            || form == ManifestationForm.REACHING
            || form == ManifestationForm.FLYING
            || form == ManifestationForm.JOINTS) {
            for (int[] range : arms) {
               double side = range[2];
               double shoulder = 3.68;
               AnomalyGeometry.Transform t;
               if (form == ManifestationForm.REACHING) {
                  t = new AnomalyGeometry.Transform(
                     new AnomalyGeometry.Point(1.0, 0.0, 0.0),
                     new AnomalyGeometry.Point(0.0, 0.18, 0.98),
                     new AnomalyGeometry.Point(0.0, -0.98, 0.18),
                     new AnomalyGeometry.Point(0.0, shoulder * 0.8200000000000001, -shoulder * 0.98)
                  );
               } else {
                  t = new AnomalyGeometry.Transform(
                     new AnomalyGeometry.Point(0.0, side, 0.0),
                     new AnomalyGeometry.Point(-side, 0.0, 0.0),
                     new AnomalyGeometry.Point(0.0, 0.0, 1.0),
                     new AnomalyGeometry.Point(side * (shoulder + 0.36), shoulder - 0.36, 0.0)
                  );
               }

               transform(data, range[0], range[1], t);
            }
         }

         if (form == ManifestationForm.HEADLESS || form == ManifestationForm.ARMLESS || form == ManifestationForm.JOINTS) {
            float[] filtered = new float[data.length];
            int at = 0;

            for (int i = 0; i < data.length; i += 9) {
               boolean arm = false;

               for (int[] range : arms) {
                  if (i >= range[0] && i < range[1]) {
                     arm = true;
                  }
               }

               boolean keep = form == ManifestationForm.HEADLESS ? i >= headEnd : (form == ManifestationForm.ARMLESS ? !arm : arm);
               if (keep) {
                  System.arraycopy(data, i, filtered, at, 9);
                  at += 9;
               }
            }

            data = Arrays.copyOf(filtered, at);
            if (form != ManifestationForm.ARMLESS) {
               face = null;
            }
         }

         if (form == ManifestationForm.BROKEN || form == ManifestationForm.GLITCHED) {
            for (int i = headEnd; i < data.length; i += 3) {
               double y = data[i + 1];
               if (form == ManifestationForm.BROKEN && Math.abs(data[i]) > 0.2 && y > 1.2 && y < 3.4) {
                  data[i] += (float)(0.14 * Math.sin(y * 5.0));
                  data[i + 2] = data[i + 2] + (float)(0.25 * Math.sin(y * 3.0));
               }

               if (form == ManifestationForm.GLITCHED && ((int)(y * 7.0) & 3) == 1) {
                  data[i] += 0.18F;
                  data[i + 2] = data[i + 2] - 0.13F;
               }
            }
         }

         AnomalyGeometry.Transform whole = null;
         if (form == ManifestationForm.LEANING) {
            whole = new AnomalyGeometry.Transform(
               new AnomalyGeometry.Point(1.0, 0.0, 0.0),
               new AnomalyGeometry.Point(0.18, 1.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, 1.0),
               new AnomalyGeometry.Point(0.0, 0.0, 0.0)
            );
         }

         if (form == ManifestationForm.LYING) {
            whole = new AnomalyGeometry.Transform(
               new AnomalyGeometry.Point(1.0, 0.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, 1.0),
               new AnomalyGeometry.Point(0.0, -1.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, 0.0)
            );
         }

         if (form == ManifestationForm.CEILING) {
            whole = new AnomalyGeometry.Transform(
               new AnomalyGeometry.Point(1.0, 0.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, 1.0),
               new AnomalyGeometry.Point(0.0, 1.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, 0.0)
            );
         }

         if (form == ManifestationForm.FLYING) {
            whole = new AnomalyGeometry.Transform(
               new AnomalyGeometry.Point(1.0, 0.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.94, -0.342),
               new AnomalyGeometry.Point(0.0, 0.342, 0.94),
               new AnomalyGeometry.Point(0.0, 0.0, 0.0)
            );
         }

         if (whole != null) {
            transform(data, 0, data.length, whole);
            eyes = whole.apply(eyes);
            face = whole.face(face);
         }

         double minY = Double.POSITIVE_INFINITY;

         for (int i = 1; i < data.length; i += 3) {
            minY = Math.min(minY, (double)data[i]);
         }

         if (form == ManifestationForm.LYING || form == ManifestationForm.CEILING || form == ManifestationForm.JOINTS || minY < 0.0) {
            AnomalyGeometry.Transform shift = new AnomalyGeometry.Transform(
               new AnomalyGeometry.Point(1.0, 0.0, 0.0),
               new AnomalyGeometry.Point(0.0, 1.0, 0.0),
               new AnomalyGeometry.Point(0.0, 0.0, 1.0),
               new AnomalyGeometry.Point(0.0, -minY, 0.0)
            );
            transform(data, 0, data.length, shift);
            eyes = shift.apply(eyes);
            face = shift.face(face);
         }

         double minX = Double.POSITIVE_INFINITY;
         double minZ = minX;
         double maxX = -minX;
         double maxY = 0.0;
         double maxZ = -minX;
         double total = 0.0;
         double[] areas = new double[data.length / 9];

         for (int i = 0; i < data.length; i += 3) {
            minX = Math.min(minX, (double)data[i]);
            maxX = Math.max(maxX, (double)data[i]);
            maxY = Math.max(maxY, (double)data[i + 1]);
            minZ = Math.min(minZ, (double)data[i + 2]);
            maxZ = Math.max(maxZ, (double)data[i + 2]);
         }

         for (int i = 0; i < data.length; i += 9) {
            AnomalyGeometry.Point a = new AnomalyGeometry.Point(data[i], data[i + 1], data[i + 2]);
            AnomalyGeometry.Point b = new AnomalyGeometry.Point(data[i + 3], data[i + 4], data[i + 5]);
            AnomalyGeometry.Point c = new AnomalyGeometry.Point(data[i + 6], data[i + 7], data[i + 8]);
            total += b.subtract(a).cross(c.subtract(a)).length() * 0.5;
            areas[i / 9] = total;
         }

         return new AnomalyGeometry.Mesh(data, maxX - minX, maxY, maxZ - minZ, total, areas, eyes, face);
      } else {
         return original;
      }
   }

   private static void transform(float[] data, int start, int end, AnomalyGeometry.Transform t) {
      for (int i = start; i < end; i += 3) {
         AnomalyGeometry.Point p = t.apply(new AnomalyGeometry.Point(data[i], data[i + 1], data[i + 2]));
         data[i] = (float)p.x;
         data[i + 1] = (float)p.y;
         data[i + 2] = (float)p.z;
      }
   }

   private static void head(
      AnomalyGeometry.Builder mesh, double cy, double cz, double rx, double ry, double rz, double tilt, Random random, boolean referenceFace
   ) {
      mesh.eyes = headTransform(new AnomalyGeometry.Point(0.0, ry * 0.23, -rz * 0.99), cy, cz, tilt);
      mesh.faceCenter = headTransform(new AnomalyGeometry.Point(0.0, 0.0, 0.0), cy, cz, tilt);
      mesh.faceRight = headTransform(new AnomalyGeometry.Point(rx, 0.0, 0.0), cy, cz, tilt);
      mesh.faceUp = headTransform(new AnomalyGeometry.Point(0.0, ry, 0.0), cy, cz, tilt);
      mesh.faceFront = headTransform(new AnomalyGeometry.Point(0.0, 0.0, -rz), cy, cz, tilt);
      int slices = 72;
      int rings = 48;

      for (int ring = 0; ring < rings; ring++) {
         for (int slice = 0; slice < slices; slice++) {
            double p0 = Math.PI * ring / rings;
            double p1 = Math.PI * (ring + 1) / rings;
            double t0 = (Math.PI * 2) * slice / slices;
            double t1 = (Math.PI * 2) * (slice + 1) / slices;
            AnomalyGeometry.Point a = skull(p0, t0, rx, ry, rz);
            AnomalyGeometry.Point b = skull(p1, t0, rx, ry, rz);
            AnomalyGeometry.Point c = skull(p1, t1, rx, ry, rz);
            AnomalyGeometry.Point d = skull(p0, t1, rx, ry, rz);
            AnomalyGeometry.Point mid = a.add(b).add(c).add(d).scale(0.25);
            if (referenceFace || !opening(mid.x / rx, mid.y / ry)) {
               mesh.quad(headTransform(a, cy, cz, tilt), headTransform(b, cy, cz, tilt), headTransform(c, cy, cz, tilt), headTransform(d, cy, cz, tilt));
            }
         }
      }

      if (!referenceFace) {
         for (int side : new int[]{-1, 1}) {
            AnomalyGeometry.Point pupil = new AnomalyGeometry.Point(side * rx * 0.42, ry * 0.23, -rz * 0.99);
            mesh.ball(headTransform(pupil, cy, cz, tilt), rx * 0.038, ry * 0.045, rz * 0.047, 8, 6);
         }
      }

      for (int row : new int[]{-1, 1}) {
         for (int tooth = 0; tooth < 19; tooth++) {
            double nx = (tooth - 9) / 10.35;
            double x = rx * nx;
            double grin = -0.34 + 0.24 * nx * nx;
            double opening = 0.185 * Math.sqrt(Math.max(0.05, 1.0 - nx * nx));
            double baseY = ry * (grin + row * opening);
            double length = ry * (0.105 + random.nextDouble() * 0.085);
            double width = rx * (0.02 + random.nextDouble() * 0.013);
            double z = -rz * Math.sqrt(Math.max(0.1, 1.0 - nx * nx)) * 0.97;
            AnomalyGeometry.Point left = headTransform(new AnomalyGeometry.Point(x - width, baseY, z), cy, cz, tilt);
            AnomalyGeometry.Point right = headTransform(new AnomalyGeometry.Point(x + width, baseY, z), cy, cz, tilt);
            AnomalyGeometry.Point back = headTransform(new AnomalyGeometry.Point(x, baseY, z + rz * 0.19), cy, cz, tilt);
            AnomalyGeometry.Point tip = headTransform(
               new AnomalyGeometry.Point(x + (random.nextDouble() - 0.5) * width, baseY - row * length, z - rz * 0.035), cy, cz, tilt
            );
            if (!referenceFace) {
               mesh.triangle(left, right, tip);
               mesh.triangle(right, back, tip);
               mesh.triangle(back, left, tip);
            }
         }
      }

      AnomalyGeometry.Point a = headTransform(new AnomalyGeometry.Point(-rx * 0.96, ry * 0.43, -rz * 0.64), cy, cz, tilt);
      AnomalyGeometry.Point b = headTransform(new AnomalyGeometry.Point(rx * 0.87, ry * 0.54, -rz * 0.62), cy, cz, tilt);
      mesh.limb(a, b, ry * 0.1, ry * 0.075, 7);
      AnomalyGeometry.Point c0 = headTransform(new AnomalyGeometry.Point(-rx * 1.17, ry * 0.52, -rz * 0.57), cy, cz, tilt);
      AnomalyGeometry.Point c1 = headTransform(new AnomalyGeometry.Point(-rx * 0.95, ry * 0.86, -rz * 0.32), cy, cz, tilt);
      AnomalyGeometry.Point c2 = headTransform(new AnomalyGeometry.Point(rx * 0.55, ry * 1.035, -rz * 0.27), cy, cz, tilt);
      AnomalyGeometry.Point c3 = headTransform(new AnomalyGeometry.Point(rx * 1.035, ry * 0.57, -rz * 0.6), cy, cz, tilt);
      AnomalyGeometry.Point back = new AnomalyGeometry.Point(0.0, 0.0, rz * 0.86);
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
      } else {
         for (int side : new int[]{-1, 1}) {
            if (Math.pow((x - side * 0.42) / 0.13, 2.0) + Math.pow((y - 0.23) / 0.085, 2.0) < 1.0) {
               return true;
            }
         }

         return false;
      }
   }

   private static AnomalyGeometry.Point skull(double p, double t, double rx, double ry, double rz) {
      double y = Math.cos(p);
      double w = y > 0.35 ? 1.05 : 1.0 - 0.22 * Math.max(0.0, -y);
      return new AnomalyGeometry.Point(rx * Math.sin(p) * Math.cos(t) * w, ry * y, rz * Math.sin(p) * Math.sin(t));
   }

   private static AnomalyGeometry.Point headTransform(AnomalyGeometry.Point p, double cy, double cz, double tilt) {
      return new AnomalyGeometry.Point(p.x * Math.cos(tilt) - p.y * Math.sin(tilt), cy + p.x * Math.sin(tilt) + p.y * Math.cos(tilt), cz + p.z);
   }

   private static void hand(AnomalyGeometry.Builder mesh, AnomalyGeometry.Point wrist, double size, int side, Random random) {
      AnomalyGeometry.Point palm = wrist.add(new AnomalyGeometry.Point(side * size * 0.015, -size * 0.18, 0.0));
      mesh.limb(wrist, palm, size * 0.074, size * 0.09, 8);

      for (int finger = 0; finger < 4; finger++) {
         double spread = (finger - 1.5) * size * 0.063;
         AnomalyGeometry.Point base = palm.add(new AnomalyGeometry.Point(spread, -size * 0.08, 0.0));
         AnomalyGeometry.Point bend = base.add(new AnomalyGeometry.Point(spread * 0.45, -size * (0.22 + random.nextDouble() * 0.06), -size * 0.065));
         AnomalyGeometry.Point tip = bend.add(new AnomalyGeometry.Point(-spread * 0.25, -size * (0.18 + random.nextDouble() * 0.04), size * 0.025));
         mesh.limb(base, bend, size * 0.021, size * 0.015, 5);
         mesh.limb(bend, tip, size * 0.015, 0.002, 5);
      }

      mesh.limb(palm, palm.add(new AnomalyGeometry.Point(side * size * 0.19, -size * 0.23, -size * 0.02)), size * 0.034, 0.005, 6);
   }

   private static final class Builder {
      private AnomalyGeometry.Point eyes = new AnomalyGeometry.Point(0.0, 0.0, 0.0);
      private AnomalyGeometry.Point faceCenter;
      private AnomalyGeometry.Point faceRight;
      private AnomalyGeometry.Point faceUp;
      private AnomalyGeometry.Point faceFront;
      private float[] vertices = new float[65536];
      private int count;

      void triangle(AnomalyGeometry.Point a, AnomalyGeometry.Point b, AnomalyGeometry.Point c) {
         this.vertex(a);
         this.vertex(b);
         this.vertex(c);
      }

      void quad(AnomalyGeometry.Point a, AnomalyGeometry.Point b, AnomalyGeometry.Point c, AnomalyGeometry.Point d) {
         this.triangle(a, b, c);
         this.triangle(a, c, d);
      }

      private void vertex(AnomalyGeometry.Point p) {
         if (this.count + 3 > this.vertices.length) {
            this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
         }

         this.vertices[this.count++] = (float)p.x;
         this.vertices[this.count++] = (float)p.y;
         this.vertices[this.count++] = (float)p.z;
      }

      void limb(AnomalyGeometry.Point a, AnomalyGeometry.Point b, double r0, double r1, int sides) {
         AnomalyGeometry.Point axis = b.subtract(a).normalized();
         AnomalyGeometry.Point reference = Math.abs(axis.y) < 0.9 ? new AnomalyGeometry.Point(0.0, 1.0, 0.0) : new AnomalyGeometry.Point(1.0, 0.0, 0.0);
         AnomalyGeometry.Point u = axis.cross(reference).normalized();
         AnomalyGeometry.Point v = axis.cross(u).normalized();

         for (int i = 0; i < sides; i++) {
            double t0 = i * Math.PI * 2.0 / sides;
            double t1 = (i + 1) * Math.PI * 2.0 / sides;
            AnomalyGeometry.Point n0 = u.scale(Math.cos(t0)).add(v.scale(Math.sin(t0)));
            AnomalyGeometry.Point n1 = u.scale(Math.cos(t1)).add(v.scale(Math.sin(t1)));
            this.quad(a.add(n0.scale(r0)), b.add(n0.scale(r1)), b.add(n1.scale(r1)), a.add(n1.scale(r0)));
            this.triangle(a, a.add(n1.scale(r0)), a.add(n0.scale(r0)));
            this.triangle(b, b.add(n0.scale(r1)), b.add(n1.scale(r1)));
         }
      }

      void ball(AnomalyGeometry.Point center, double rx, double ry, double rz, int sides, int rings) {
         for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sides; j++) {
               this.quad(
                  AnomalyGeometry.skull(Math.PI * i / rings, (Math.PI * 2) * j / sides, rx, ry, rz).add(center),
                  AnomalyGeometry.skull(Math.PI * (i + 1) / rings, (Math.PI * 2) * j / sides, rx, ry, rz).add(center),
                  AnomalyGeometry.skull(Math.PI * (i + 1) / rings, (Math.PI * 2) * (j + 1) / sides, rx, ry, rz).add(center),
                  AnomalyGeometry.skull(Math.PI * i / rings, (Math.PI * 2) * (j + 1) / sides, rx, ry, rz).add(center)
               );
            }
         }
      }

      void box(double x0, double y0, double z0, double x1, double y1, double z1) {
         AnomalyGeometry.Point a = new AnomalyGeometry.Point(x0, y0, z0);
         AnomalyGeometry.Point b = new AnomalyGeometry.Point(x1, y0, z0);
         AnomalyGeometry.Point c = new AnomalyGeometry.Point(x1, y1, z0);
         AnomalyGeometry.Point d = new AnomalyGeometry.Point(x0, y1, z0);
         AnomalyGeometry.Point e = new AnomalyGeometry.Point(x0, y0, z1);
         AnomalyGeometry.Point f = new AnomalyGeometry.Point(x1, y0, z1);
         AnomalyGeometry.Point g = new AnomalyGeometry.Point(x1, y1, z1);
         AnomalyGeometry.Point h = new AnomalyGeometry.Point(x0, y1, z1);
         this.quad(a, b, c, d);
         this.quad(f, e, h, g);
         this.quad(e, a, d, h);
         this.quad(b, f, g, c);
         this.quad(d, c, g, h);
         this.quad(e, f, b, a);
      }

      AnomalyGeometry.Mesh finish(double desiredHeight, boolean upsideDown) {
         return this.finish(desiredHeight, upsideDown, 0.9);
      }

      AnomalyGeometry.Mesh finish(double desiredHeight, boolean upsideDown, double maximumWidth) {
         float[] data = Arrays.copyOf(this.vertices, this.count);
         double minX = Double.POSITIVE_INFINITY;
         double minY = minX;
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
            data[i] = (float)((data[i] - cx) * xScale);
            data[i + 1] = (float)((data[i + 1] - minY) * yScale);
            if (upsideDown) {
               data[i + 1] = (float)desiredHeight - data[i + 1];
            }

            data[i + 2] = (float)((data[i + 2] - cz) * zScale);
         }

         double[] areas = new double[this.count / 9];
         double total = 0.0;

         for (int i = 0; i < this.count; i += 9) {
            AnomalyGeometry.Point a = new AnomalyGeometry.Point(data[i], data[i + 1], data[i + 2]);
            AnomalyGeometry.Point b = new AnomalyGeometry.Point(data[i + 3], data[i + 4], data[i + 5]);
            AnomalyGeometry.Point c = new AnomalyGeometry.Point(data[i + 6], data[i + 7], data[i + 8]);
            total += b.subtract(a).cross(c.subtract(a)).length() * 0.5;
            areas[i / 9] = total;
         }

         double eyeY = (this.eyes.y - minY) * yScale;
         AnomalyGeometry.Point gaze = new AnomalyGeometry.Point(
            (this.eyes.x - cx) * xScale, upsideDown ? desiredHeight - eyeY : eyeY, (this.eyes.z - cz) * zScale
         );
         AnomalyGeometry.FaceFrame face = null;
         if (this.faceCenter != null) {
            AnomalyGeometry.Point center = this.finished(this.faceCenter, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown);
            AnomalyGeometry.Point right = this.finished(this.faceRight, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown).subtract(center);
            AnomalyGeometry.Point up = this.finished(this.faceUp, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown).subtract(center);
            AnomalyGeometry.Point front = this.finished(this.faceFront, cx, minY, cz, xScale, yScale, zScale, desiredHeight, upsideDown).subtract(center);
            double determinant = right.dot(up.cross(front));
            face = new AnomalyGeometry.FaceFrame(
               center, up.cross(front).scale(1.0 / determinant), front.cross(right).scale(1.0 / determinant), right.cross(up).scale(1.0 / determinant)
            );
         }

         return new AnomalyGeometry.Mesh(data, (maxX - minX) * xScale, desiredHeight, (maxZ - minZ) * zScale, total, areas, gaze, face);
      }

      private AnomalyGeometry.Point finished(
         AnomalyGeometry.Point p, double cx, double minY, double cz, double sx, double sy, double sz, double height, boolean flipped
      ) {
         return new AnomalyGeometry.Point((p.x - cx) * sx, flipped ? height - (p.y - minY) * sy : (p.y - minY) * sy, (p.z - cz) * sz);
      }
   }

   public record FaceFrame(AnomalyGeometry.Point center, AnomalyGeometry.Point inverseX, AnomalyGeometry.Point inverseY, AnomalyGeometry.Point inverseZ) {
      public AnomalyGeometry.Point normalized(AnomalyGeometry.Point point) {
         AnomalyGeometry.Point delta = point.subtract(this.center);
         return new AnomalyGeometry.Point(delta.dot(this.inverseX), delta.dot(this.inverseY), delta.dot(this.inverseZ));
      }
   }

   public record Mesh(
      float[] vertices,
      double width,
      double height,
      double depth,
      double area,
      double[] cumulativeArea,
      AnomalyGeometry.Point eyes,
      AnomalyGeometry.FaceFrame face
   ) {
      public int triangles() {
         return this.vertices.length / 9;
      }

      public AnomalyGeometry.Point sample(Random random) {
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
         return new AnomalyGeometry.Point(
            a * this.vertices[at] + b * this.vertices[at + 3] + c * this.vertices[at + 6],
            a * this.vertices[at + 1] + b * this.vertices[at + 4] + c * this.vertices[at + 7],
            a * this.vertices[at + 2] + b * this.vertices[at + 5] + c * this.vertices[at + 8]
         );
      }
   }

   public record Point(double x, double y, double z) {
      AnomalyGeometry.Point add(AnomalyGeometry.Point b) {
         return new AnomalyGeometry.Point(this.x + b.x, this.y + b.y, this.z + b.z);
      }

      AnomalyGeometry.Point scale(double s) {
         return new AnomalyGeometry.Point(this.x * s, this.y * s, this.z * s);
      }

      AnomalyGeometry.Point subtract(AnomalyGeometry.Point b) {
         return this.add(b.scale(-1.0));
      }

      AnomalyGeometry.Point cross(AnomalyGeometry.Point b) {
         return new AnomalyGeometry.Point(this.y * b.z - this.z * b.y, this.z * b.x - this.x * b.z, this.x * b.y - this.y * b.x);
      }

      double dot(AnomalyGeometry.Point b) {
         return this.x * b.x + this.y * b.y + this.z * b.z;
      }

      double length() {
         return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      }

      AnomalyGeometry.Point normalized() {
         double l = this.length();
         return l < 1.0E-10 ? new AnomalyGeometry.Point(0.0, 1.0, 0.0) : this.scale(1.0 / l);
      }
   }

   private record Transform(AnomalyGeometry.Point x, AnomalyGeometry.Point y, AnomalyGeometry.Point z, AnomalyGeometry.Point shift) {
      AnomalyGeometry.Point apply(AnomalyGeometry.Point p) {
         return this.shift.add(this.x.scale(p.x)).add(this.y.scale(p.y)).add(this.z.scale(p.z));
      }

      AnomalyGeometry.Point normal(AnomalyGeometry.Point p) {
         double d = this.x.dot(this.y.cross(this.z));
         return this.y.cross(this.z).scale(p.x / d).add(this.z.cross(this.x).scale(p.y / d)).add(this.x.cross(this.y).scale(p.z / d));
      }

      AnomalyGeometry.FaceFrame face(AnomalyGeometry.FaceFrame f) {
         return f == null
            ? null
            : new AnomalyGeometry.FaceFrame(this.apply(f.center), this.normal(f.inverseX), this.normal(f.inverseY), this.normal(f.inverseZ));
      }
   }
}
