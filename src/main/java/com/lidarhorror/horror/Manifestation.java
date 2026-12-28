/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.ManifestationForm;

public record Manifestation(int id, ManifestationForm form, double x, double y, double z, float yaw, float height, int durationTicks, long seed, float density) {
    public static final float FULL_HEIGHT = 4.65f;
    public static final float MIN_EXPOSURE = 1.9f;

    public Manifestation {
        if (id < 1 || id > 1000000 || form == null || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7 || Math.abs(y) > 4096.0 || !Float.isFinite(yaw) || !Float.isFinite(height) || height < 0.35f || height > 5.0f || durationTicks < 1 || durationTicks > 2400 || !Float.isFinite(density) || density < 0.0f || density > 1.0f) {
            throw new IllegalArgumentException("Invalid manifestation");
        }
        if (form.fullBody() && height < 1.9f) {
            throw new IllegalArgumentException("Creature needs two-block clearance");
        }
    }

    public float meshHeight() {
        return this.form.fullBody() ? 4.65f : this.height;
    }

    public double modelOffsetY() {
        return this.form.fullBody() && this.form != ManifestationForm.CEILING ? (double)(this.height - 4.65f) : 0.0;
    }

    public double clipBottom() {
        return this.form.fullBody() && this.form != ManifestationForm.FACE ? this.y : -4096.0;
    }

    public double clipTop() {
        return this.form.fullBody() ? this.y + (double)this.height : 4096.0;
    }
}

