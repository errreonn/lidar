package com.lidarhorror.client.debug;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

public class DebugView {
   public final Vec3 eye;
   public final double range;
   private final Matrix4f matrix;
   private final FrustumIntersection frustum;

   public DebugView(Vec3 eye, Matrix4f view, Matrix4f projection, double range) {
      this.eye = eye;
      this.range = range;
      this.matrix = new Matrix4f(projection).mul(view);
      this.frustum = new FrustumIntersection(this.matrix);
   }

   public boolean contains(double x, double y, double z) {
      double dx = x - this.eye.x;
      double dy = y - this.eye.y;
      double dz = z - this.eye.z;
      if (dx * dx + dy * dy + dz * dz > this.range * this.range) {
         return false;
      } else {
         double w = this.matrix.m03() * dx + this.matrix.m13() * dy + this.matrix.m23() * dz + this.matrix.m33();
         if (w <= 0.0) {
            return false;
         } else {
            double cx = this.matrix.m00() * dx + this.matrix.m10() * dy + this.matrix.m20() * dz + this.matrix.m30();
            double cy = this.matrix.m01() * dx + this.matrix.m11() * dy + this.matrix.m21() * dz + this.matrix.m31();
            double cz = this.matrix.m02() * dx + this.matrix.m12() * dy + this.matrix.m22() * dz + this.matrix.m32();
            return Math.abs(cx) <= w && Math.abs(cy) <= w && Math.abs(cz) <= w;
         }
      }
   }

   public boolean intersects(AABB box) {
      double dx = Math.max(0.0, Math.max(box.minX - this.eye.x, this.eye.x - box.maxX));
      double dy = Math.max(0.0, Math.max(box.minY - this.eye.y, this.eye.y - box.maxY));
      double dz = Math.max(0.0, Math.max(box.minZ - this.eye.z, this.eye.z - box.maxZ));
      return dx * dx + dy * dy + dz * dz <= this.range * this.range
         && this.frustum
            .testAab(
               (float)(box.minX - this.eye.x),
               (float)(box.minY - this.eye.y),
               (float)(box.minZ - this.eye.z),
               (float)(box.maxX - this.eye.x),
               (float)(box.maxY - this.eye.y),
               (float)(box.maxZ - this.eye.z)
            );
   }
}
