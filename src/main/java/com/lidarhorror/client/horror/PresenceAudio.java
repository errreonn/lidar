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
         (SoundEvent)ModSounds.FACE_DETECTED.get(), SoundSource.AMBIENT, volume(1.0F), 1.0F, RandomSource.m_216327_(), at.f_82479_, at.f_82480_, at.f_82481_
      );
      track(-source, sound);
      Minecraft.m_91087_().m_91106_().m_120367_(sound);
      faceExpiry.put(-source, Minecraft.m_91087_().f_91073_.m_46467_() + 40L);
   }

   public static void tick() {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != null) {
         ArrayList<Integer> expired = new ArrayList<>();
         faceExpiry.forEach((idx, until) -> {
            if (level.m_46467_() >= until) {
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
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && !StoryClient.won && HorrorConfig.SPEC.isLoaded()) {
         PresenceCue extra = PresenceCue.fromCode(message.kind());
         if (extra != null) {
            if (extra.voice && voice != null) {
               mc.m_91106_().m_120399_(voice);
            }

            PresenceAudio.MovingSound instance = new PresenceAudio.MovingSound((SoundEvent)ModSounds.CUES.get(extra).get(), message, extra.gain);
            if (extra.voice) {
               voice = instance;
            }

            track(message.id(), instance);
            mc.m_91106_().m_120367_(instance);
         } else {
            SoundEvent sound = switch (message.kind()) {
               case 1 -> (SoundEvent)ModSounds.PRESENCE_STEP.get();
               case 2 -> (SoundEvent)ModSounds.PRESENCE_SCRAPE.get();
               case 3 -> (SoundEvent)ModSounds.PRESENCE_SIGNAL.get();
               case 4 -> (SoundEvent)ModSounds.PRESENCE_BREATH.get();
               case 5 -> (SoundEvent)ModSounds.PRESENCE_OVERLOAD.get();
               default -> (SoundEvent)ModSounds.PRESENCE_KNOCK.get();
            };
            playing.removeIf(instancex -> !mc.m_91106_().m_120403_(instancex));
            SimpleSoundInstance instance = new SimpleSoundInstance(
               sound,
               SoundSource.AMBIENT,
               volume(message.strength() * gain(message.kind())),
               0.88F + (float)(message.seed() & 7L) * 0.025F,
               RandomSource.m_216335_(message.seed()),
               message.x(),
               message.y(),
               message.z()
            );
            track(message.id(), instance);
            mc.m_91106_().m_120367_(instance);
         }
      }
   }

   public static void track(int source, SoundInstance sound) {
      SoundManager manager = Minecraft.m_91087_().m_91106_();
      playing.removeIf(s -> !manager.m_120403_(s));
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
      SoundManager manager = Minecraft.m_91087_().m_91106_();

      for (SoundInstance sound : playing) {
         manager.m_120399_(sound);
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
            Minecraft.m_91087_().m_91106_().m_120399_(sound);
            playing.remove(sound);
         }
      }
   }

   public static float volume(float strength) {
      Minecraft mc = Minecraft.m_91087_();
      float dimension = mc.f_91073_ != null && mc.f_91073_.m_46472_() == Level.f_46430_ ? 2.0F : 1.0F;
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
         super(sound, SoundSource.AMBIENT, RandomSource.m_216335_(message.seed()));
         this.gain = gain;
         this.f_119574_ = 0.94F + (float)(message.seed() & 3L) * 0.025F;
         this.move(message);
      }

      void move(HorrorMessage message) {
         this.f_119575_ = message.x();
         this.f_119576_ = message.y();
         this.f_119577_ = message.z();
         this.f_119573_ = PresenceAudio.volume(message.strength() * this.gain);
      }

      public void m_7788_() {
         if (Minecraft.m_91087_().f_91073_ == null || StoryClient.won) {
            this.m_119609_();
         }
      }
   }
}
