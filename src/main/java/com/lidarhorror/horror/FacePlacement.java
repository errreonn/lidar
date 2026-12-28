/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FacePlacement {
    public static final int SCAN_TIMEOUT_TICKS = 2400;

    public static Manifestation create(Level level, Vec3 eye, Vec3 look, double floor, int id, long seed, int duration) {
        double requested;
        AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(ManifestationForm.FIGURE, 4.65f, seed, 0.0f);
        AnomalyGeometry.Point gaze = mesh.eyes();
        Vec3 direction = look.multiply();
        Vec3 target = eye.reverse(direction.lambda$static$1(0.85));
        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        double radians = Math.toRadians(yaw);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        double x = target.x - (cos * gaze.x() - sin * gaze.z());
        double z = target.z - (sin * gaze.x() + cos * gaze.z());
        double h = requested = Math.max((double)1.9f, Math.min((double)4.65f, target.y - floor + (double)4.65f - gaze.y()));
        while (true) {
            float height;
            if (level.lambda$collidesWithSuffocatingBlock$2(new AABB(x - 0.46, floor + 0.01, z - 0.46, x + 0.46, floor + (double)(height = (float)Math.max((double)1.9f, h)) - 0.01, z + 0.46))) {
                return new Manifestation(id, ManifestationForm.FACE, x, floor, z, yaw, height, duration, seed, 1.0f);
            }
            if (h <= (double)1.9f) break;
            h = Math.max((double)1.9f, h - 0.025);
        }
        return null;
    }
}

