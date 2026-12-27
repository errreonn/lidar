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
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != null) {
         entityHitAt = level.m_46467_();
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
         SoundManager manager = Minecraft.m_91087_().m_91106_();
         boolean sphere = mode == ScanMode.SPHERE;
         boolean inverse = HitAftermath.inverseSound();
         if (this.loop != null
            && (
               this.loopMode != mode
                  || this.loopInverse != inverse
                  || !sphere && System.nanoTime() - this.startedAt > 500000000L && !manager.m_120403_(this.loop)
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
            manager.m_120367_(this.loop);
         }

         this.loop.setLevels(volume * 0.7F, 1.0F);
      } else {
         this.close();
      }
   }

   private static void cue(SoundEvent sound, float gain) {
      float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * gain * 0.8F * 4.0F;
      if (volume > 0.0F) {
         Minecraft.m_91087_().m_91106_().m_120367_(SimpleSoundInstance.m_119755_(sound, 1.0F, volume));
      }
   }

   public boolean hasLoop() {
      return this.loop != null;
   }

   public boolean isLoopPlaying() {
      return this.loop != null && Minecraft.m_91087_().m_91106_().m_120403_(this.loop);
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
         Minecraft.m_91087_().m_91106_().m_120399_(this.loop);
         this.loop = null;
      }
   }

   private static final class ScanLoop extends AbstractTickableSoundInstance {
      ScanLoop(SoundEvent sound, boolean repeat) {
         super(sound, SoundSource.PLAYERS, RandomSource.m_216327_());
         this.f_119578_ = repeat;
         this.f_119579_ = 0;
         this.f_119582_ = true;
         this.f_119580_ = Attenuation.NONE;
      }

      void setLevels(float volume, float pitch) {
         volume *= HitAftermath.audioGain();
         ClientLevel level = Minecraft.m_91087_().f_91073_;
         long time = level == null ? 0L : level.m_46467_();
         int day = StoryClient.day;
         if (!this.f_119578_) {
            this.f_119573_ = volume;
            this.f_119574_ = 1.0F;
            if (ScannerAudio.entityHitAt <= time && time - ScannerAudio.entityHitAt >= 0L && time - ScannerAudio.entityHitAt < 5L) {
               this.f_119573_ *= time % 3L == 0L ? 0.08F : 0.8F;
            }
         } else {
            if (StoryClient.won) {
               day = 1;
            }

            String path = this.m_7904_().m_135815_();
            this.f_119574_ = path.endsWith("_inverse") ? 1.0F : pitch * CorruptionAudio.pitch(path, day, time);
            this.f_119573_ = volume * (day >= 13 && (time + path.hashCode() & 31L) < 3L ? 0.45F : 1.0F);
            if (ScannerAudio.entityHitAt <= time && time - ScannerAudio.entityHitAt >= 0L && time - ScannerAudio.entityHitAt < 5L) {
               this.f_119574_ *= 0.64F + (float)(time % 3L) * 0.06F;
               this.f_119573_ *= time % 3L == 0L ? 0.25F : 0.9F;
            }
         }
      }

      void finish() {
         this.m_119609_();
      }

      public void m_7788_() {
      }
   }
}
