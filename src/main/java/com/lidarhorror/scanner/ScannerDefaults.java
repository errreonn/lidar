/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.scanner;

public class ScannerDefaults {
    public static final double LIFETIME_SECONDS = 30.0;
    public static final int DISPLAY_BYTES = 16384;
    public static final int LOCAL_RATE = 1250;
    public static final int FULL_RATE = 37500;
    public static final double SPRITE_CENTIMETERS = 2.0;
    public static final double VIEW_DISTANCE = 25.0;

    public static int displayedBytes(double shutterSeconds) {
        return (int)(16384.0 * Math.max(0.0, Math.min(1.0, shutterSeconds / 30.0)));
    }
}

