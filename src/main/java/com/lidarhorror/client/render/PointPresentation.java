/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.render;

public class PointPresentation {
    public static final float REFERENCE_HEIGHT = 800.0f;

    public static float viewportScale(int framebufferHeight) {
        return (float)Math.max(1, framebufferHeight) / 800.0f;
    }
}

