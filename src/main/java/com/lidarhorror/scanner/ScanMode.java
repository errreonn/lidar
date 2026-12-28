/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.scanner;

import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.scanner.ScanProfile;

public enum ScanMode {
    PRECISION("precision"),
    SPREAD("spread"),
    SWEEP("sweep"),
    SPHERE("sphere");

    public static final double SPHERE_SECONDS = 1.5;
    public static final double SPHERE_DENSITY = 2.5;
    private final String id;

    public boolean isSweep() {
        return this == SWEEP || this == SPHERE;
    }

    public int reportId() {
        return this.isSweep() ? 3 : this.ordinal() + 1;
    }

    private ScanMode(String id) {
        this.id = id;
    }

    public String translationKey() {
        return "mode.lidar." + this.id;
    }

    public ScanMode next() {
        return switch (this) {
            default -> throw new IncompatibleClassChangeError();
            case PRECISION -> SPREAD;
            case SPREAD -> SWEEP;
            case SWEEP, SPHERE -> PRECISION;
        };
    }

    public ScanProfile profile() {
        LidarConfig.ModeValues values;
        switch (this) {
            default: {
                throw new IncompatibleClassChangeError();
            }
            case PRECISION: {
                LidarConfig.ModeValues modeValues = LidarConfig.PRECISION;
                break;
            }
            case SPREAD: {
                LidarConfig.ModeValues modeValues = LidarConfig.SPREAD;
                break;
            }
            case SWEEP: 
            case SPHERE: {
                LidarConfig.ModeValues modeValues = values = LidarConfig.SWEEP;
            }
        }
        if (this == SPHERE) {
            return new ScanProfile((Double)values.range.get(), (double)((Integer)values.samplesPerSecond.get()).intValue() * (Double)values.sweepSeconds.get() * 2.5 / 1.5, (Double)values.coneDegrees.get(), 1.5);
        }
        return new ScanProfile((Double)values.range.get(), ((Integer)values.samplesPerSecond.get()).intValue(), (Double)values.coneDegrees.get(), (Double)values.sweepSeconds.get());
    }
}

