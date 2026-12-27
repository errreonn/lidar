package com.lidarhorror.client.sound;

import com.lidarhorror.client.horror.ActionSounds;
import com.lidarhorror.sound.ModSounds;
import com.mojang.blaze3d.audio.Channel;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;

@EventBusSubscriber(
   modid = "lidar",
   value = {Dist.CLIENT}
)
public class ModAudio {
   public static final float GAIN = 1.5F;
   private static final Map<Channel, ModAudio.Bounds> BOUNDS = new WeakHashMap<>();
   private static Field sourceField;
   private static boolean sourceAccessFailed;

   public static boolean owns(SoundInstance sound) {
      return sound.getLocation().getNamespace().equals("lidar") || ActionSounds.isReplay(sound);
   }

   public static String effectPath(SoundInstance sound) {
      String path = sound.getLocation().getPath();
      if (sound.getLocation().getNamespace().equals("lidar") && path.startsWith("block_")) {
         int split = path.lastIndexOf(95);
         if (split > 6) {
            String key = path.substring(6, split) + "." + path.substring(split + 1);
            if (ModSounds.BLOCK_AUDIO.containsKey(key)) {
               return "block." + key;
            }
         }
      }

      return path;
   }

   public static float volume(SoundInstance sound, float baseline) {
      return owns(sound) ? baseline * 1.5F : baseline;
   }

   public static float baseline(SoundInstance sound) {
      float category = sound.getSource() == SoundSource.MASTER ? 1.0F : Minecraft.getInstance().options.getSoundSourceVolume(sound.getSource());
      return Mth.clamp(sound.getVolume() * category, 0.0F, 1.0F);
   }

   private static void start(SoundInstance sound, Channel channel) {
      boolean owned = owns(sound);
      configure(channel, owned);
      if (owned) {
         channel.setVolume(volume(sound, baseline(sound)));
      }
   }

   private static void configure(Channel channel, boolean owned) {
      if (!sourceAccessFailed && AL.getCapabilities().AL_SOFT_gain_clamp_ex) {
         try {
            if (sourceField == null) {
               for (Field field : Channel.class.getDeclaredFields()) {
                  if (field.getType() == int.class && Modifier.isFinal(field.getModifiers()) && !Modifier.isStatic(field.getModifiers())) {
                     sourceField = field;
                     field.setAccessible(true);
                     break;
                  }
               }
            }

            if (sourceField == null) {
               throw new IllegalStateException("Audio source field unavailable");
            }

            int source = sourceField.getInt(channel);
            if (owned) {
               ModAudio.Bounds original = BOUNDS.computeIfAbsent(
                  channel, c -> new ModAudio.Bounds(AL10.alGetSourcef(source, 4109), AL10.alGetSourcef(source, 4110))
               );
               float limit = AL10.alGetFloat(8206);
               AL10.alSourcef(source, 4110, Math.min(limit, original.maximum * 1.5F));
               AL10.alSourcef(source, 4109, Math.min(limit, original.minimum * 1.5F));
            } else {
               ModAudio.Bounds original = BOUNDS.remove(channel);
               if (original == null) {
                  return;
               }

               AL10.alSourcef(source, 4109, original.minimum);
               AL10.alSourcef(source, 4110, original.maximum);
            }
         } catch (IllegalStateException | ReflectiveOperationException var6) {
            sourceAccessFailed = true;
            LogUtils.getLogger().error("Unable to configure audio gain bounds", var6);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void sound(PlaySoundSourceEvent event) {
      start(event.getSound(), event.getChannel());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void stream(PlayStreamingSourceEvent event) {
      start(event.getSound(), event.getChannel());
   }

   private record Bounds(float minimum, float maximum) {
   }
}
