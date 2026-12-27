package com.lidarhorror.client.sound;

import com.lidarhorror.Edition;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.sound.ModSounds;
import com.lidarhorror.sound.PresenceCue;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar",
   value = {Dist.CLIENT}
)
public class CorruptionAudio {
   private static CorruptionAudio.Ambient loop;
   private static int startGraceTicks;
   private static Field engineField;
   private static Field channelsField;
   private static boolean reflectionFailed;

   public static void stopAmbient() {
      if (loop != null) {
         loop.finish();
         Minecraft.getInstance().getSoundManager().stop(loop);
         loop = null;
      }

      startGraceTicks = 0;
   }

   public static boolean muted(String path, int day) {
      return day >= 9 && (path.startsWith("block.water") || path.startsWith("block.lava") || path.startsWith("ambient.underwater") || path.contains(".attack"));
   }

   public static float pitch(String path, int day, long tick) {
      boolean scanner = path.equals("scan_local_loop") || path.equals("scan_sweep_loop");
      if (day >= 11 && (!scanner || day >= 13)) {
         double phase = (path.hashCode() & 0xFF) * 0.13 + tick * (day >= 13 ? 0.41 : 0.14);
         return (float)(day >= 13 ? 0.7 + 0.18 * Math.sin(phase) + 0.07 * Math.sin(phase * 3.3) : 0.9 + 0.085 * Math.sin(phase));
      } else {
         return 1.0F;
      }
   }

   @SubscribeEvent
   public static void play(PlaySoundEvent event) {
      Minecraft mc = Minecraft.getInstance();
      SoundInstance sound = event.getSound();
      if (sound != null) {
         if (sound.getSource() != SoundSource.MUSIC && (!sound.getLocation().getNamespace().equals("minecraft") || !sound.getLocation().getPath().startsWith("music."))) {
            if (mc.level != null && !StoryClient.won) {
               if (sound.getLocation().getNamespace().equals("minecraft") && muted(sound.getLocation().getPath(), StoryClient.day)) {
                  event.setSound(null);
               }
            }
         } else {
            event.setSound(null);
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         mc.getMusicManager().stopPlaying();
         boolean wanted = Edition.ENTITY
            && mc.level != null
            && mc.player != null
            && mc.player.isAlive()
            && (StoryClient.introduced || mc.level.dimension() == Level.END)
            && !StoryClient.won;
         boolean audible = mc.options.getSoundSourceVolume(SoundSource.MASTER) > 0.0F && mc.options.getSoundSourceVolume(SoundSource.AMBIENT) > 0.0F;
         if (!wanted || !audible) {
            stopAmbient();
         } else if (!mc.isPaused()) {
            SoundManager manager = mc.getSoundManager();
            if (loop != null && (loop.isStopped() || startGraceTicks == 0 && !manager.isActive(loop))) {
               stopAmbient();
            }

            if (loop == null) {
               loop = new CorruptionAudio.Ambient();
               startGraceTicks = 20;
               manager.play(loop);
            } else if (startGraceTicks > 0) {
               startGraceTicks--;
            }
         }
      }
   }

   @SubscribeEvent
   public static void render(RenderTickEvent event) {
      if (event.phase == Phase.END) {
         applyChannels();
      }
   }

   private static void applyChannels() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !mc.isPaused() && !reflectionFailed) {
         try {
            if (engineField == null) {
               for (Field f : SoundManager.class.getDeclaredFields()) {
                  if (f.getType() == SoundEngine.class) {
                     engineField = f;
                     f.setAccessible(true);
                     break;
                  }
               }

               Field[] var17 = SoundEngine.class.getDeclaredFields();
               int var19 = var17.length;
               int var21 = 0;

               while (true) {
                  if (var21 < var19) {
                     Field fx = var17[var21];
                     if (!fx.getGenericType().getTypeName().contains("SoundInstance") || !fx.getGenericType().getTypeName().contains("ChannelHandle")) {
                        var21++;
                        continue;
                     }

                     channelsField = fx;
                     fx.setAccessible(true);
                  }

                  if (engineField == null || channelsField == null) {
                     throw new IllegalStateException("Audio channel map unavailable");
                  }
                  break;
               }
            }

            Map<SoundInstance, ChannelHandle> channels = (Map<SoundInstance, ChannelHandle>)channelsField.get(engineField.get(mc.getSoundManager()));
            long tick = mc.level.getGameTime();
            int day = StoryClient.day;

            for (Entry<SoundInstance, ChannelHandle> entry : new ArrayList<>(channels.entrySet())) {
               SoundInstance sound = entry.getKey();
               String namespace = sound.getLocation().getNamespace();
               String path = ModAudio.effectPath(sound);
               boolean vanilla = namespace.equals("minecraft");
               boolean scanner = namespace.equals("lidar") && path.startsWith("scan_");
               boolean distort = !StoryClient.won
                  && day >= 9
                  && !scanner
                  && !(sound instanceof CorruptionAudio.Ambient)
                  && (day >= 11 || vanilla && muted(path, day));
               if (ModAudio.owns(sound) || distort) {
                  float pitch = distort ? Mth.clamp(sound.getPitch() * pitch(path, day, tick), 0.5F, 2.0F) : sound.getPitch();
                  float volume = ModAudio.owns(sound)
                     ? ModAudio.baseline(sound)
                     : Mth.clamp(sound.getVolume() * mc.options.getSoundSourceVolume(sound.getSource()), 0.0F, 1.0F);
                  if (distort && vanilla && muted(path, day)) {
                     volume = 0.0F;
                  } else if (distort && day >= 13 && (tick + path.hashCode() & 31L) < 3L) {
                     volume *= 0.45F;
                  }

                  float level = ModAudio.volume(sound, volume);
                  entry.getValue().execute(channel -> {
                     if (distort) {
                        channel.setPitch(pitch);
                     }

                     channel.setVolume(level);
                  });
               }
            }
         } catch (Exception var16) {
            reflectionFailed = true;
            LogUtils.getLogger().error("Unable to apply corruption audio", var16);
         }
      }
   }

   private static final class Ambient extends AbstractTickableSoundInstance {
      private int age;

      Ambient() {
         super((SoundEvent)ModSounds.CUES.get(PresenceCue.AMBIENT).get(), SoundSource.AMBIENT, RandomSource.create());
         this.looping = true;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.volume = 0.0F;
      }

      public void tick() {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null && (StoryClient.introduced || mc.level.dimension() == Level.END) && !StoryClient.won) {
            this.age++;
            float fade = Math.min(1.0F, this.age / 160.0F);
            float dimension = mc.level.dimension() == Level.END ? 2.0F : 1.0F;
            this.volume = 0.15F * dimension * fade * fade * (3.0F - 2.0F * fade);
            this.pitch = 1.0F;
         } else {
            this.stop();
         }
      }

      public boolean canStartSilent() {
         return true;
      }

      void finish() {
         this.stop();
      }
   }
}
