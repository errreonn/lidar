/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance$Attenuation
 *  net.minecraft.client.sounds.SoundManager
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.RandomSource
 */
package com.lidarhorror.client.sound;

import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.client.sound.CorruptionAudio;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.scanner.ScanMode;
import com.lidarhorror.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class ScannerAudio
implements AutoCloseable {
    private static final float VOLUME_SCALE = 0.8f;
    private ScanLoop loop;
    private ScanMode loopMode;
    private boolean loopInverse;
    private long startedAt;
    private int loopsStarted;
    private int completions;
    private static long entityHitAt = Long.MIN_VALUE;

    public void entityHit() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            entityHitAt = level.getGameTime();
        }
    }

    public void modeChanged() {
        ScannerAudio.cue((SoundEvent)ModSounds.MODE.get(), 0.5f);
    }

    public void complete() {
        this.close();
        ++this.completions;
    }

    public void update(ScanMode mode, boolean audible, double progress) {
        float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * 0.8f;
        if (mode == null || !audible || volume == 0.0f) {
            this.close();
            return;
        }
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        boolean sphere = mode == ScanMode.SPHERE;
        boolean inverse = HitAftermath.inverseSound();
        if (this.loop != null && (this.loopMode != mode || this.loopInverse != inverse || !sphere && System.nanoTime() - this.startedAt > 500000000L && !manager.isActive((SoundInstance)this.loop))) {
            this.close();
        }
        if (this.loop == null) {
            this.loop = new ScanLoop(inverse ? (sphere ? (SoundEvent)ModSounds.INVERSE_SPHERE.get() : (mode.isSweep() ? (SoundEvent)ModSounds.INVERSE_SWEEP.get() : (SoundEvent)ModSounds.INVERSE_LOCAL.get())) : (sphere ? (SoundEvent)ModSounds.SPHERE_SCAN.get() : (mode.isSweep() ? (SoundEvent)ModSounds.SWEEP_LOOP.get() : (SoundEvent)ModSounds.LOCAL_LOOP.get())), !sphere);
            this.loopMode = mode;
            this.loopInverse = inverse;
            this.startedAt = System.nanoTime();
            ++this.loopsStarted;
            this.loop.setLevels(volume * 0.7f, 1.0f);
            manager.apply((SoundInstance)this.loop);
        }
        this.loop.setLevels(volume * 0.7f, 1.0f);
    }

    private static void cue(SoundEvent sound, float gain) {
        float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * gain * 0.8f * 4.0f;
        if (volume > 0.0f) {
            Minecraft.getInstance().getSoundManager().apply((SoundInstance)SimpleSoundInstance.forAmbientMood((SoundEvent)sound, (float)1.0f, (float)volume));
        }
    }

    public boolean hasLoop() {
        return this.loop != null;
    }

    public boolean isLoopPlaying() {
        return this.loop != null && Minecraft.getInstance().getSoundManager().isActive((SoundInstance)this.loop);
    }

    public int loopsStarted() {
        return this.loopsStarted;
    }

    public int completions() {
        return this.completions;
    }

    @Override
    public void close() {
        if (this.loop != null) {
            this.loop.finish();
            Minecraft.getInstance().getSoundManager().prepare((SoundInstance)this.loop);
            this.loop = null;
        }
    }

    private static final class ScanLoop
    extends AbstractTickableSoundInstance {
        ScanLoop(SoundEvent sound, boolean repeat) {
            super(sound, SoundSource.PLAYERS, RandomSource.triangle());
            this.looping = repeat;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        void setLevels(float volume, float pitch) {
            String path;
            volume *= HitAftermath.audioGain();
            ClientLevel level = Minecraft.getInstance().level;
            long time = level == null ? 0L : level.getGameTime();
            int day = StoryClient.day;
            if (!this.looping) {
                this.volume = volume;
                this.pitch = 1.0f;
                if (entityHitAt <= time && time - entityHitAt >= 0L && time - entityHitAt < 5L) {
                    this.volume *= time % 3L == 0L ? 0.08f : 0.8f;
                }
                return;
            }
            if (StoryClient.won) {
                day = 1;
            }
            this.pitch = (path = this.resolve().lambda$read$0()).endsWith("_inverse") ? 1.0f : pitch * CorruptionAudio.pitch(path, day, time);
            this.volume = volume * (day >= 13 && (time + (long)path.hashCode() & 0x1FL) < 3L ? 0.45f : 1.0f);
            if (entityHitAt <= time && time - entityHitAt >= 0L && time - entityHitAt < 5L) {
                this.pitch *= 0.64f + (float)(time % 3L) * 0.06f;
                this.volume *= time % 3L == 0L ? 0.25f : 0.9f;
            }
        }

        void finish() {
            this.stop();
        }

        public void tick() {
        }
    }
}

