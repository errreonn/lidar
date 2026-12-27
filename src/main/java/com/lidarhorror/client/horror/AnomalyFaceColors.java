package com.lidarhorror.client.horror;

import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public class AnomalyFaceColors {
   public static final ResourceLocation REFERENCE = new ResourceLocation("lidar", "textures/entity/entity_face.png");
   private static NativeImage pixels;
   private static boolean attempted;

   public static boolean available() {
      if (!attempted) {
         attempted = true;

         try (InputStream stream = Minecraft.getInstance().getResourceManager().getResourceOrThrow(REFERENCE).open()) {
            pixels = NativeImage.read(stream);
         } catch (Exception var5) {
            LogUtils.getLogger().warn("Entity face texture failed to load", var5);
         }
      }

      return pixels != null;
   }

   public static void reload() {
      if (pixels != null) {
         pixels.close();
      }

      pixels = null;
      attempted = false;
   }

   public static int sample(AnomalyGeometry.FaceFrame face, AnomalyGeometry.Point point, int fallback) {
      if (face != null && available()) {
         AnomalyGeometry.Point p = face.normalized(point);
         if (!(p.z() < 0.16) && !(Math.abs(p.x()) > 1.25) && !(p.y() > 1.2) && !(p.y() < -0.98)) {
            double referenceX = 106.5 + p.x() * 38.0;
            double referenceY = 94.5 - p.y() * 45.0;
            double mouthX = referenceX - 108.0;
            double mouthWidth = mouthX / 25.0;
            double mouthCenter = 126.5 - 0.032 * mouthX * mouthX;
            double mouthHalfHeight = 1.0 + 9.0 * Math.sqrt(Math.max(0.0, 1.0 - mouthWidth * mouthWidth));
            boolean features = ellipse(referenceX, referenceY, 94.0, 85.0, 7.0, 6.0)
               || ellipse(referenceX, referenceY, 118.0, 83.0, 7.0, 7.0)
               || Math.abs(mouthWidth) < 1.0 && Math.abs(referenceY - mouthCenter) < mouthHalfHeight;
            if (!features) {
               return fallback;
            } else {
               double x = referenceX * pixels.getWidth() / 228.0;
               double y = referenceY * pixels.getHeight() / 265.0;
               int x0 = Math.max(0, Math.min(pixels.getWidth() - 1, (int)Math.floor(x)));
               int y0 = Math.max(0, Math.min(pixels.getHeight() - 1, (int)Math.floor(y)));
               int x1 = Math.min(pixels.getWidth() - 1, x0 + 1);
               int y1 = Math.min(pixels.getHeight() - 1, y0 + 1);
               double u = x - Math.floor(x);
               double v = y - Math.floor(y);
               int a = pixels.getPixelRGBA(x0, y0);
               int b = pixels.getPixelRGBA(x1, y0);
               int c = pixels.getPixelRGBA(x0, y1);
               int d = pixels.getPixelRGBA(x1, y1);
               int color = 255;

               for (int channel = 0; channel < 3; channel++) {
                  int shift = channel * 8;
                  double value = ((a >>> shift & 0xFF) * (1.0 - u) + (b >>> shift & 0xFF) * u) * (1.0 - v)
                     + ((c >>> shift & 0xFF) * (1.0 - u) + (d >>> shift & 0xFF) * u) * v;
                  int exposed = (int)Math.round(Math.max(0.0, Math.min(224.0, (value - 12.0) * 6.0)));
                  color |= exposed << 24 - channel * 8;
               }

               int intensity = Math.max(color >>> 24, Math.max(color >>> 16 & 0xFF, color >>> 8 & 0xFF));
               return intensity << 24 | 0xFF;
            }
         } else {
            return fallback;
         }
      } else {
         return fallback;
      }
   }

   private static boolean ellipse(double x, double y, double cx, double cy, double rx, double ry) {
      double dx = (x - cx) / rx;
      double dy = (y - cy) / ry;
      return dx * dx + dy * dy < 1.0;
   }

   public record Projection(double x, double y, double z, double cos, double sin, AnomalyGeometry.FaceFrame frame) {
      public static AnomalyFaceColors.Projection of(Manifestation form, AnomalyGeometry.FaceFrame frame) {
         double yaw = Math.toRadians(form.yaw());
         return new AnomalyFaceColors.Projection(form.x(), form.y() + form.modelOffsetY(), form.z(), Math.cos(yaw), Math.sin(yaw), frame);
      }

      public int color(double worldX, double worldY, double worldZ, int fallback) {
         double dx = worldX - this.x;
         double dz = worldZ - this.z;
         return AnomalyFaceColors.sample(
            this.frame, new AnomalyGeometry.Point(dx * this.cos + dz * this.sin, worldY - this.y, -dx * this.sin + dz * this.cos), fallback
         );
      }
   }
}
