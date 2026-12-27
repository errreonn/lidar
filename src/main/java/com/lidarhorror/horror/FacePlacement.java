package com.lidarhorror.horror;

import com.lidarhorror.horror.shape.AnomalyGeometry;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FacePlacement {
   public static final int SCAN_TIMEOUT_TICKS = 2400;

   public static Manifestation create(Level level, Vec3 eye, Vec3 look, double floor, int id, long seed, int duration) {
      AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(ManifestationForm.FIGURE, 4.65F, seed, 0.0F);
      AnomalyGeometry.Point gaze = mesh.eyes();
      Vec3 direction = look.m_82541_();
      Vec3 target = eye.m_82549_(direction.m_82490_(0.85));
      float yaw = (float)Math.toDegrees(Math.atan2(-direction.f_82479_, direction.f_82481_));
      double radians = Math.toRadians(yaw);
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      double x = target.f_82479_ - (cos * gaze.x() - sin * gaze.z());
      double z = target.f_82481_ - (sin * gaze.x() + cos * gaze.z());
      double requested = Math.max(1.9F, Math.min(4.65F, target.f_82480_ - floor + 4.65F - gaze.y()));
      double h = requested;

      while (true) {
         float height = (float)Math.max(1.9F, h);
         if (level.m_45772_(new AABB(x - 0.46, floor + 0.01, z - 0.46, x + 0.46, floor + height - 0.01, z + 0.46))) {
            return new Manifestation(id, ManifestationForm.FACE, x, floor, z, yaw, height, duration, seed, 1.0F);
         }

         if (h <= 1.9F) {
            return null;
         }

         h = Math.max(1.9F, h - 0.025);
      }
   }
}
