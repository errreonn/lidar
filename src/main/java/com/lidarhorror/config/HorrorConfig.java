/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraftforge.common.ForgeConfigSpec
 *  net.minecraftforge.common.ForgeConfigSpec$BooleanValue
 *  net.minecraftforge.common.ForgeConfigSpec$Builder
 *  net.minecraftforge.common.ForgeConfigSpec$DoubleValue
 *  net.minecraftforge.common.ForgeConfigSpec$IntValue
 */
package com.lidarhorror.config;

import com.lidarhorror.horror.TensionState;
import net.minecraftforge.common.ForgeConfigSpec;

public class HorrorConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue WORLD_INTERFERENCE;
    public static final ForgeConfigSpec.BooleanValue CHASES;
    public static final ForgeConfigSpec.IntValue JOIN_MIN;
    public static final ForgeConfigSpec.IntValue JOIN_MAX;
    public static final ForgeConfigSpec.IntValue QUIET_MIN;
    public static final ForgeConfigSpec.IntValue QUIET_MAX;
    public static final ForgeConfigSpec.DoubleValue ACTIVITY_GAIN;
    public static final ForgeConfigSpec.DoubleValue DAMAGE;
    public static final ForgeConfigSpec.DoubleValue VOLUME;

    public static TensionState.Tuning tuning() {
        return new TensionState.Tuning((Integer)JOIN_MIN.get(), Math.max((Integer)JOIN_MIN.get(), (Integer)JOIN_MAX.get()), (Integer)QUIET_MIN.get(), Math.max((Integer)QUIET_MIN.get(), (Integer)QUIET_MAX.get()), (Double)ACTIVITY_GAIN.get());
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("presence");
        ENABLED = b.comment("Enable the Entity for players carrying a scanner.").define("enabled", true);
        JOIN_MIN = b.defineInRange("joinMinimumSeconds", 300, 0, 7200);
        JOIN_MAX = b.defineInRange("joinMaximumSeconds", 600, 0, 7200);
        QUIET_MIN = b.comment("Minimum quiet time after an encounter.").defineInRange("quietMinimumSeconds", 100, 15, 1800);
        QUIET_MAX = b.defineInRange("quietMaximumSeconds", 240, 15, 3600);
        ACTIVITY_GAIN = b.defineInRange("scanAttention", 1.0, 0.0, 10.0);
        WORLD_INTERFERENCE = b.comment("Allow temporary breakable blocks in doorways. They are removed later.").define("temporaryObstructions", true);
        CHASES = b.comment("Allow rare short chases.").define("rarePursuits", true);
        DAMAGE = b.comment("Max damage from one chase. Leaves at least two hearts.").defineInRange("pursuitDamage", 3.0, 0.0, 8.0);
        VOLUME = b.comment("Volume of presence sounds.").defineInRange("presenceVolume", 0.16, 0.0, 1.0);
        b.pop();
        SPEC = b.build();
    }
}

