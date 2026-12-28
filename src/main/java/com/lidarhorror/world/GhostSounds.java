/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.world.level.block.SoundType
 *  net.minecraftforge.common.util.ForgeSoundType
 */
package com.lidarhorror.world;

import com.lidarhorror.sound.ModSounds;
import com.lidarhorror.world.GhostMaterial;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.common.util.ForgeSoundType;

public class GhostSounds {
    private static final SoundType FLESH = new ForgeSoundType(1.5f, 0.85f, () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get());
    private static final SoundType RED = new ForgeSoundType(1.2f, 1.0f, () -> ModSounds.block("wart_block", "break"), () -> (SoundEvent)ModSounds.RED_STEP.get(), () -> ModSounds.block("wart_block", "place"), () -> ModSounds.block("wart_block", "hit"), () -> (SoundEvent)ModSounds.RED_STEP.get());
    private static final SoundType BRITTLE = new ForgeSoundType(1.5f, 1.0f, () -> (SoundEvent)ModSounds.BRITTLE_BREAK.get(), () -> (SoundEvent)ModSounds.BRITTLE_SOUND.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.BRITTLE_SOUND.get());
    private static final SoundType QUIET = new ForgeSoundType(1.5f, 1.0f, () -> (SoundEvent)ModSounds.QUIET_STONE_SOUND.get(), () -> (SoundEvent)ModSounds.QUIET_STONE_SOUND.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.FLESH_STEP.get(), () -> (SoundEvent)ModSounds.QUIET_STONE_SOUND.get());
    private static final SoundType BONE = GhostSounds.owned("bone_block", SoundType.BONE_BLOCK);
    private static final SoundType HONEY = GhostSounds.owned("honey_block", SoundType.HONEY_BLOCK);
    private static final SoundType AMETHYST = GhostSounds.owned("amethyst_block", SoundType.AMETHYST);

    private static SoundType owned(String material, SoundType original) {
        return new ForgeSoundType(original.getVolume(), original.getPitch(), () -> ModSounds.block(material, "break"), () -> ModSounds.block(material, "step"), () -> ModSounds.block(material, "place"), () -> ModSounds.block(material, "hit"), () -> ModSounds.block(material, "fall"));
    }

    public static SoundType forMaterial(GhostMaterial material) {
        return switch (material) {
            default -> throw new IncompatibleClassChangeError();
            case GhostMaterial.CORE -> FLESH;
            case GhostMaterial.ISLAND -> QUIET;
            case GhostMaterial.BRITTLE -> BRITTLE;
            case GhostMaterial.SOLID -> BONE;
            case GhostMaterial.RED -> RED;
            case GhostMaterial.PLATFORM -> HONEY;
            case GhostMaterial.PEDESTAL, GhostMaterial.EYE -> BONE;
            case GhostMaterial.GLASS, GhostMaterial.EXIT -> AMETHYST;
        };
    }
}

