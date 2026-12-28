/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.horror;

import java.util.Random;

public enum HitAftereffect {
    SIGNAL_CRACK(1, "signal_crack", 100, 12),
    IMPACT_MEMORY(2, "impact_memory", 120, 10),
    BRIEF_FAILURE(3, "brief_failure", 140, 12),
    HAND_PRINT(4, "hand_print", 300, 9),
    FALSE_APPROACH(5, "false_approach", 400, 8),
    INSIDE_ENTITY(6, "inside_entity", 35, 5),
    FACE_IN_BLACK(7, "face_in_black", 16, 1),
    SECOND_BREATH(8, "second_breath", 120, 10),
    LATE_FRAME(9, "late_frame", 10, 8),
    FALSE_END(10, "false_end", 10, 1),
    WRONG_DIRECTION(11, "wrong_direction", 300, 9),
    REVERSE_SCAN(12, "reverse_scan", 200, 8),
    MEMORY_VOID(13, "memory_void", 24, 7);

    public final int code;
    public final int ticks;
    public final int weight;
    public final String id;

    private HitAftereffect(int code, String id, int ticks, int weight) {
        this.code = code;
        this.id = id;
        this.ticks = ticks;
        this.weight = weight;
    }

    public int severity() {
        return this == FALSE_APPROACH || this == INSIDE_ENTITY || this == FACE_IN_BLACK ? 3 : 2;
    }

    public boolean snapshot() {
        return this == SIGNAL_CRACK || this == LATE_FRAME;
    }

    public boolean needsMemory() {
        return this == IMPACT_MEMORY || this == MEMORY_VOID;
    }

    public static HitAftereffect byCode(int code) {
        for (HitAftereffect effect : HitAftereffect.values()) {
            if (effect.code != code) continue;
            return effect;
        }
        return null;
    }

    public static HitAftereffect byName(String name) {
        for (HitAftereffect effect : HitAftereffect.values()) {
            if (!effect.id.equalsIgnoreCase(name) && !Integer.toString(effect.code).equals(name)) continue;
            return effect;
        }
        return null;
    }

    public static HitAftereffect choose(Random random, boolean sweep, boolean memory, int previous, float intensity) {
        int total = 0;
        for (HitAftereffect effect : HitAftereffect.values()) {
            if (!HitAftereffect.eligible(effect, sweep, memory, previous)) continue;
            total += HitAftereffect.weight(effect, intensity);
        }
        int value = random.nextInt(total);
        for (HitAftereffect effect : HitAftereffect.values()) {
            if (!HitAftereffect.eligible(effect, sweep, memory, previous) || (value -= HitAftereffect.weight(effect, intensity)) >= 0) continue;
            return effect;
        }
        throw new AssertionError((Object)"Missing hit effect weight");
    }

    private static boolean eligible(HitAftereffect e, boolean sweep, boolean memory, int previous) {
        return !(e.code == previous || !sweep && e == FALSE_APPROACH || !memory && e.needsMemory());
    }

    private static int weight(HitAftereffect e, float intensity) {
        return e.weight == 1 && intensity > 0.75f ? 3 : e.weight;
    }
}

