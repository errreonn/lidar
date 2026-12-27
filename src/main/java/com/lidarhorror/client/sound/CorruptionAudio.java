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
         Minecraft.m_91087_().m_91106_().m_120399_(loop);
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
      Minecraft mc = Minecraft.m_91087_();
      SoundInstance sound = event.getSound();
      if (sound != null) {
         if (sound.m_8070_() != SoundSource.MUSIC && (!sound.m_7904_().m_135827_().equals("minecraft") || !sound.m_7904_().m_135815_().startsWith("music."))) {
            if (mc.f_91073_ != null && !StoryClient.won) {
               if (sound.m_7904_().m_135827_().equals("minecraft") && muted(sound.m_7904_().m_135815_(), StoryClient.day)) {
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
         Minecraft mc = Minecraft.m_91087_();
         mc.m_91397_().m_120186_();
         boolean wanted = Edition.ENTITY
            && mc.f_91073_ != null
            && mc.f_91074_ != null
            && mc.f_91074_.m_6084_()
            && (StoryClient.introduced || mc.f_91073_.m_46472_() == Level.f_46430_)
            && !StoryClient.won;
         boolean audible = mc.f_91066_.m_92147_(SoundSource.MASTER) > 0.0F && mc.f_91066_.m_92147_(SoundSource.AMBIENT) > 0.0F;
         if (!wanted || !audible) {
            stopAmbient();
         } else if (!mc.m_91104_()) {
            SoundManager manager = mc.m_91106_();
            if (loop != null && (loop.m_7801_() || startGraceTicks == 0 && !manager.m_120403_(loop))) {
               stopAmbient();
            }

            if (loop == null) {
               loop = new CorruptionAudio.Ambient();
               startGraceTicks = 20;
               manager.m_120367_(loop);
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
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && !mc.m_91104_() && !reflectionFailed) {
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

            Map<SoundInstance, ChannelHandle> channels = (Map<SoundInstance, ChannelHandle>)channelsField.get(engineField.get(mc.m_91106_()));
            long tick = mc.f_91073_.m_46467_();
            int day = StoryClient.day;

            for (Entry<SoundInstance, ChannelHandle> entry : new ArrayList<>(channels.entrySet())) {
               SoundInstance sound = entry.getKey();
               String namespace = sound.m_7904_().m_135827_();
               String path = ModAudio.effectPath(sound);
               boolean vanilla = namespace.equals("minecraft");
               boolean scanner = namespace.equals("lidar") && path.startsWith("scan_");
               boolean distort = !StoryClient.won
                  && day >= 9
                  && !scanner
                  && !(sound instanceof CorruptionAudio.Ambient)
                  && (day >= 11 || vanilla && muted(path, day));
               if (ModAudio.owns(sound) || distort) {
                  float pitch = distort ? Mth.m_14036_(sound.m_7783_() * pitch(path, day, tick), 0.5F, 2.0F) : sound.m_7783_();
                  float volume = ModAudio.owns(sound)
                     ? ModAudio.baseline(sound)
                     : Mth.m_14036_(sound.m_7769_() * mc.f_91066_.m_92147_(sound.m_8070_()), 0.0F, 1.0F);
                  if (distort && vanilla && muted(path, day)) {
                     volume = 0.0F;
                  } else if (distort && day >= 13 && (tick + path.hashCode() & 31L) < 3L) {
                     volume *= 0.45F;
                  }

                  float level = ModAudio.volume(sound, volume);
                  entry.getValue().m_120154_(channel -> {
                     if (distort) {
                        channel.m_83650_(pitch);
                     }

                     channel.m_83666_(level);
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
         super((SoundEvent)ModSounds.CUES.get(PresenceCue.AMBIENT).get(), SoundSource.AMBIENT, RandomSource.m_216327_());
         this.f_119578_ = true;
         this.f_119579_ = 0;
         this.f_119582_ = true;
         this.f_119580_ = Attenuation.NONE;
         this.f_119573_ = 0.0F;
      }

      public void m_7788_() {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null && mc.f_91074_ != null && (StoryClient.introduced || mc.f_91073_.m_46472_() == Level.f_46430_) && !StoryClient.won) {
            this.age++;
            float fade = Math.min(1.0F, this.age / 160.0F);
            float dimension = mc.f_91073_.m_46472_() == Level.f_46430_ ? 2.0F : 1.0F;
            this.f_119573_ = 0.15F * dimension * fade * fade * (3.0F - 2.0F * fade);
            this.f_119574_ = 1.0F;
         } else {
            this.m_119609_();
         }
      }

      public boolean m_7784_() {
         return true;
      }

      void finish() {
         this.m_119609_();
      }
   }
}
