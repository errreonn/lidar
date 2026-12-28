/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  org.joml.FrustumIntersection
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 */
package com.lidarhorror.client.debug;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public class DebugView {
    public final Vec3 eye;
    public final double range;
    private final Matrix4f matrix;
    private final FrustumIntersection frustum;

    public DebugView(Vec3 eye, Matrix4f view, Matrix4f projection, double range) {
        this.eye = eye;
        this.range = range;
        this.matrix = new Matrix4f((Matrix4fc)projection).mul((Matrix4fc)view);
        this.frustum = new FrustumIntersection((Matrix4fc)this.matrix);
    }

    public boolean contains(double x, double y, double z) {
        double dx = x - this.eye.x;
        double dy = y - this.eye.y;
        double dz = z - this.eye.z;
        if (dx * dx + dy * dy + dz * dz > this.range * this.range) {
            return false;
        }
        double w = (double)this.matrix.m03() * dx + (double)this.matrix.m13() * dy + (double)this.matrix.m23() * dz + (double)this.matrix.m33();
        if (w <= 0.0) {
            return false;
        }
        double cx = (double)this.matrix.m00() * dx + (double)this.matrix.m10() * dy + (double)this.matrix.m20() * dz + (double)this.matrix.m30();
        double cy = (double)this.matrix.m01() * dx + (double)this.matrix.m11() * dy + (double)this.matrix.m21() * dz + (double)this.matrix.m31();
        double cz = (double)this.matrix.m02() * dx + (double)this.matrix.m12() * dy + (double)this.matrix.m22() * dz + (double)this.matrix.m32();
        return Math.abs(cx) <= w && Math.abs(cy) <= w && Math.abs(cz) <= w;
    }

    public boolean intersects(AABB box) {
        double dz;
        double dy;
        double dx = Math.max(0.0, Math.max(box.minX - this.eye.x, this.eye.x - box.maxX));
        return dx * dx + (dy = Math.max(0.0, Math.max(box.minY - this.eye.y, this.eye.y - box.maxY))) * dy + (dz = Math.max(0.0, Math.max(box.minZ - this.eye.z, this.eye.z - box.maxZ))) * dz <= this.range * this.range && this.frustum.testAab((float)(box.minX - this.eye.x), (float)(box.minY - this.eye.y), (float)(box.minZ - this.eye.z), (float)(box.maxX - this.eye.x), (float)(box.maxY - this.eye.y), (float)(box.maxZ - this.eye.z));
    }
}

