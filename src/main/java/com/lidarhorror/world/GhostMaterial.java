/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.world;

public enum GhostMaterial {
    ISLAND(1, "island", 2030240767),
    PLATFORM(2, "platform", -2130373121),
    PEDESTAL(3, "pedestal", 1699104767),
    EYE(4, "eye", -858466305),
    CORE(5, "core", 1448300287),
    BRITTLE(6, "brittle", -1610411265),
    SOLID(7, "solid", 942945279),
    GLASS(8, "core", -1398431489),
    RED(9, "platform", -16776961),
    EXIT(10, "core", -488909825);

    public final int code;
    public final int palette;
    public final String texture;

    private GhostMaterial(int code, String texture, int palette) {
        this.code = code;
        this.texture = texture;
        this.palette = palette;
    }

    public static GhostMaterial fromCode(int code) {
        int base = code % 64;
        for (GhostMaterial m : GhostMaterial.values()) {
            if (m.code != base) continue;
            return m;
        }
        return SOLID;
    }
}

