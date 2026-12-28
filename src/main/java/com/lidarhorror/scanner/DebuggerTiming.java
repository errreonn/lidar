/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.scanner;

public class DebuggerTiming {
    public static final double SCAN_SECONDS = 1.8166666666666667;

    public static double repairSeconds(int severity) {
        return switch (severity) {
            case 1 -> 0.6666666666666666;
            case 2 -> 1.45;
            case 3 -> 1.9166666666666667;
            default -> throw new IllegalArgumentException("Not a repair level");
        };
    }
}

