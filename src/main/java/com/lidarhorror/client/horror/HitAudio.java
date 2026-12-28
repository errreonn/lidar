/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance$Attenuation
 *  net.minecraft.client.sounds.SoundManager
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.RandomSource
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.sound.ModSounds;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class HitAudio {
    private static final ArrayList<SoundInstance> playing = new ArrayList();

    public static float gain() {
        return Math.min(1.0f, ((Double)HorrorConfig.VOLUME.get()).floatValue() * 4.0f);
    }

    public static void impact(long seed) {
        HitAudio.play((SoundEvent)ModSounds.HITS.get(Math.floorMod(seed, 5)).get());
    }

    public static void glitch(HitAftereffect effect) {
        SoundEvent sound;
        switch (effect) {
            case SIGNAL_CRACK: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_CRACK.get();
                break;
            }
            case IMPACT_MEMORY: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_STAMP.get();
                break;
            }
            case BRIEF_FAILURE: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_FAILURE.get();
                break;
            }
            case FACE_IN_BLACK: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_FACE.get();
                break;
            }
            case LATE_FRAME: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_FRAME.get();
                break;
            }
            case FALSE_END: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_END.get();
                break;
            }
            case MEMORY_VOID: {
                SoundEvent soundEvent = (SoundEvent)ModSounds.HIT_VOID.get();
                break;
            }
            default: {
                SoundEvent soundEvent = sound = null;
            }
        }
        if (sound != null) {
            HitAudio.play(sound);
        }
    }

    public static void recovery() {
        HitAudio.play((SoundEvent)ModSounds.HIT_RECOVERY.get());
    }

    private static void play(SoundEvent sound) {
        Minecraft mc = Minecraft.getInstance();
        playing.removeIf(s -> !mc.getSoundManager().isActive(s));
        SimpleSoundInstance instance = new SimpleSoundInstance(sound.lambda$static$0(), SoundSource.PLAYERS, HitAudio.gain(), 1.0f, RandomSource.triangle(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
        playing.add((SoundInstance)instance);
        mc.getSoundManager().apply((SoundInstance)instance);
    }

    public static void clear() {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (SoundInstance sound : playing) {
            manager.prepare(sound);
        }
        playing.clear();
    }
}

