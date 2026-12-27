package com.lidarhorror.client.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.sound.ModSounds;
import com.lidarhorror.sound.PresenceCue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class PresenceAudio {
   private static final List<SoundInstance> playing = new ArrayList<>();
   private static SoundInstance voice;
   private static final Map<Integer, List<SoundInstance>> sources = new HashMap<>();
   private static final Map<Integer, Long> faceExpiry = new HashMap<>();

   public static void faceDetected(int source, Vec3 at) {
      SimpleSoundInstance sound = new SimpleSoundInstance(
         (SoundEvent)ModSounds.FACE_DETECTED.get(), SoundSource.AMBIENT, volume(1.0F), 1.0F, RandomSource.create(), at.x, at.y, at.z
      );
      track(-source, sound);
      Minecraft.getInstance().getSoundManager().play(sound);
      faceExpiry.put(-source, Minecraft.getInstance().level.getGameTime() + 40L);
   }

   public static void tick() {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         ArrayList<Integer> expired = new ArrayList<>();
         faceExpiry.forEach((idx, until) -> {
            if (level.getGameTime() >= until) {
               expired.add(idx);
            }
         });

         for (int id : expired) {
            faceExpiry.remove(id);
            stopSource(id);
         }
      }
   }

   public static void play(HorrorMessage message) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !StoryClient.won && HorrorConfig.SPEC.isLoaded()) {
         PresenceCue extra = PresenceCue.fromCode(message.kind());
         if (extra != null) {
            if (extra.voice && voice != null) {
               mc.getSoundManager().stop(voice);
            }

            PresenceAudio.MovingSound instance = new PresenceAudio.MovingSound((SoundEvent)ModSounds.CUES.get(extra).get(), message, extra.gain);
            if (extra.voice) {
               voice = instance;
            }

            track(message.id(), instance);
            mc.getSoundManager().play(instance);
         } else {
            SoundEvent sound = switch (message.kind()) {
               case 1 -> (SoundEvent)ModSounds.PRESENCE_STEP.get();
               case 2 -> (SoundEvent)ModSounds.PRESENCE_SCRAPE.get();
               case 3 -> (SoundEvent)ModSounds.PRESENCE_SIGNAL.get();
               case 4 -> (SoundEvent)ModSounds.PRESENCE_BREATH.get();
               case 5 -> (SoundEvent)ModSounds.PRESENCE_OVERLOAD.get();
               default -> (SoundEvent)ModSounds.PRESENCE_KNOCK.get();
            };
            playing.removeIf(instancex -> !mc.getSoundManager().isActive(instancex));
            SimpleSoundInstance instance = new SimpleSoundInstance(
               sound,
               SoundSource.AMBIENT,
               volume(message.strength() * gain(message.kind())),
               0.88F + (float)(message.seed() & 7L) * 0.025F,
               RandomSource.create(message.seed()),
               message.x(),
               message.y(),
               message.z()
            );
            track(message.id(), instance);
            mc.getSoundManager().play(instance);
         }
      }
   }

   public static void track(int source, SoundInstance sound) {
      SoundManager manager = Minecraft.getInstance().getSoundManager();
      playing.removeIf(s -> !manager.isActive(s));
      playing.add(sound);
      sources.computeIfAbsent(source, id -> new ArrayList<>()).add(sound);
   }

   public static void move(HorrorMessage message) {
      List<SoundInstance> list = sources.get(message.id());
      if (list != null) {
         for (SoundInstance sound : list) {
            if (sound instanceof PresenceAudio.MovingSound moving) {
               moving.move(message);
            }
         }
      }
   }

   public static void stop() {
      SoundManager manager = Minecraft.getInstance().getSoundManager();

      for (SoundInstance sound : playing) {
         manager.stop(sound);
      }

      playing.clear();
      sources.clear();
      faceExpiry.clear();
      voice = null;
   }

   public static void stopSource(int id) {
      List<SoundInstance> items = sources.remove(id);
      if (items != null) {
         for (SoundInstance sound : items) {
            Minecraft.getInstance().getSoundManager().stop(sound);
            playing.remove(sound);
         }
      }
   }

   public static float volume(float strength) {
      Minecraft mc = Minecraft.getInstance();
      float dimension = mc.level != null && mc.level.dimension() == Level.END ? 2.0F : 1.0F;
      return 3.0F * Math.min(1.0F, ((Double)HorrorConfig.VOLUME.get()).floatValue() * strength * 4.0F * dimension);
   }

   public static float gain(int kind) {
      return switch (kind) {
         case 0 -> 4.0F;
         case 1 -> 3.0F;
         case 2 -> 1.6F;
         default -> 1.0F;
         case 5 -> 1.5F;
      };
   }

   private static final class MovingSound extends AbstractTickableSoundInstance {
      private final float gain;

      MovingSound(SoundEvent sound, HorrorMessage message, float gain) {
         super(sound, SoundSource.AMBIENT, RandomSource.create(message.seed()));
         this.gain = gain;
         this.pitch = 0.94F + (float)(message.seed() & 3L) * 0.025F;
         this.move(message);
      }

      void move(HorrorMessage message) {
         this.x = message.x();
         this.y = message.y();
         this.z = message.z();
         this.volume = PresenceAudio.volume(message.strength() * this.gain);
      }

      public void tick() {
         if (Minecraft.getInstance().level == null || StoryClient.won) {
            this.stop();
         }
      }
   }
}
