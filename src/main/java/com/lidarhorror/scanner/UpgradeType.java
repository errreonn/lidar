/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.scanner;

public enum UpgradeType {
    MEMORY("memory", -10889550),
    PERCEPTION("perception", -4879632),
    SPEED("speed", -932773),
    SIZE("size", -10110478);

    public final String id;
    public final int color;

    private UpgradeType(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String translationKey() {
        return "upgrade.lidar." + this.id;
    }
}

