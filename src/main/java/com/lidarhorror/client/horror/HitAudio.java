package com.lidarhorror.client.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.sound.ModSounds;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class HitAudio {
   private static final ArrayList<SoundInstance> playing = new ArrayList<>();

   public static float gain() {
      return Math.min(1.0F, ((Double)HorrorConfig.VOLUME.get()).floatValue() * 4.0F);
   }

   public static void impact(long seed) {
      play((SoundEvent)ModSounds.HITS.get(Math.floorMod(seed, 5)).get());
   }

   public static void glitch(HitAftereffect effect) {
      SoundEvent sound = switch (effect) {
         case SIGNAL_CRACK -> (SoundEvent)ModSounds.HIT_CRACK.get();
         case IMPACT_MEMORY -> (SoundEvent)ModSounds.HIT_STAMP.get();
         case BRIEF_FAILURE -> (SoundEvent)ModSounds.HIT_FAILURE.get();
         case FACE_IN_BLACK -> (SoundEvent)ModSounds.HIT_FACE.get();
         case LATE_FRAME -> (SoundEvent)ModSounds.HIT_FRAME.get();
         case FALSE_END -> (SoundEvent)ModSounds.HIT_END.get();
         case MEMORY_VOID -> (SoundEvent)ModSounds.HIT_VOID.get();
         default -> null;
      };
      if (sound != null) {
         play(sound);
      }
   }

   public static void recovery() {
      play((SoundEvent)ModSounds.HIT_RECOVERY.get());
   }

   private static void play(SoundEvent sound) {
      Minecraft mc = Minecraft.getInstance();
      playing.removeIf(s -> !mc.getSoundManager().isActive(s));
      SimpleSoundInstance instance = new SimpleSoundInstance(
         sound.getLocation(), SoundSource.PLAYERS, gain(), 1.0F, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
      );
      playing.add(instance);
      mc.getSoundManager().play(instance);
   }

   public static void clear() {
      SoundManager manager = Minecraft.getInstance().getSoundManager();

      for (SoundInstance sound : playing) {
         manager.stop(sound);
      }

      playing.clear();
   }
}
