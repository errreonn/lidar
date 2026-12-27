package com.lidarhorror.client.sound;

import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.scanner.ScanMode;
import com.lidarhorror.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class ScannerAudio implements AutoCloseable {
   private static final float VOLUME_SCALE = 0.8F;
   private ScannerAudio.ScanLoop loop;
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
      cue((SoundEvent)ModSounds.MODE.get(), 0.5F);
   }

   public void complete() {
      this.close();
      this.completions++;
   }

   public void update(ScanMode mode, boolean audible, double progress) {
      float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * 0.8F;
      if (mode != null && audible && volume != 0.0F) {
         SoundManager manager = Minecraft.getInstance().getSoundManager();
         boolean sphere = mode == ScanMode.SPHERE;
         boolean inverse = HitAftermath.inverseSound();
         if (this.loop != null
            && (
               this.loopMode != mode
                  || this.loopInverse != inverse
                  || !sphere && System.nanoTime() - this.startedAt > 500000000L && !manager.isActive(this.loop)
            )) {
            this.close();
         }

         if (this.loop == null) {
            this.loop = new ScannerAudio.ScanLoop(
               inverse
                  ? (
                     sphere
                        ? (SoundEvent)ModSounds.INVERSE_SPHERE.get()
                        : (mode.isSweep() ? (SoundEvent)ModSounds.INVERSE_SWEEP.get() : (SoundEvent)ModSounds.INVERSE_LOCAL.get())
                  )
                  : (
                     sphere
                        ? (SoundEvent)ModSounds.SPHERE_SCAN.get()
                        : (mode.isSweep() ? (SoundEvent)ModSounds.SWEEP_LOOP.get() : (SoundEvent)ModSounds.LOCAL_LOOP.get())
                  ),
               !sphere
            );
            this.loopMode = mode;
            this.loopInverse = inverse;
            this.startedAt = System.nanoTime();
            this.loopsStarted++;
            this.loop.setLevels(volume * 0.7F, 1.0F);
            manager.play(this.loop);
         }

         this.loop.setLevels(volume * 0.7F, 1.0F);
      } else {
         this.close();
      }
   }

   private static void cue(SoundEvent sound, float gain) {
      float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * gain * 0.8F * 4.0F;
      if (volume > 0.0F) {
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, volume));
      }
   }

   public boolean hasLoop() {
      return this.loop != null;
   }

   public boolean isLoopPlaying() {
      return this.loop != null && Minecraft.getInstance().getSoundManager().isActive(this.loop);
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
         Minecraft.getInstance().getSoundManager().stop(this.loop);
         this.loop = null;
      }
   }

   private static final class ScanLoop extends AbstractTickableSoundInstance {
      ScanLoop(SoundEvent sound, boolean repeat) {
         super(sound, SoundSource.PLAYERS, RandomSource.create());
         this.looping = repeat;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      void setLevels(float volume, float pitch) {
         volume *= HitAftermath.audioGain();
         ClientLevel level = Minecraft.getInstance().level;
         long time = level == null ? 0L : level.getGameTime();
         int day = StoryClient.day;
         if (!this.looping) {
            this.volume = volume;
            this.pitch = 1.0F;
            if (ScannerAudio.entityHitAt <= time && time - ScannerAudio.entityHitAt >= 0L && time - ScannerAudio.entityHitAt < 5L) {
               this.volume *= time % 3L == 0L ? 0.08F : 0.8F;
            }
         } else {
            if (StoryClient.won) {
               day = 1;
            }

            String path = this.getLocation().getPath();
            this.pitch = path.endsWith("_inverse") ? 1.0F : pitch * CorruptionAudio.pitch(path, day, time);
            this.volume = volume * (day >= 13 && (time + path.hashCode() & 31L) < 3L ? 0.45F : 1.0F);
            if (ScannerAudio.entityHitAt <= time && time - ScannerAudio.entityHitAt >= 0L && time - ScannerAudio.entityHitAt < 5L) {
               this.pitch *= 0.64F + (float)(time % 3L) * 0.06F;
               this.volume *= time % 3L == 0L ? 0.25F : 0.9F;
            }
         }
      }

      void finish() {
         this.stop();
      }

      public void tick() {
      }
   }
}
