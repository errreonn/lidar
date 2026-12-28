/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.audio.Channel
 *  com.mojang.logging.LogUtils
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.Mth
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.client.event.sound.PlaySoundSourceEvent
 *  net.minecraftforge.client.event.sound.PlayStreamingSourceEvent
 *  net.minecraftforge.eventbus.api.EventPriority
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 *  org.lwjgl.openal.AL
 *  org.lwjgl.openal.AL10
 */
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
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;

@Mod.EventBusSubscriber(modid="lidar", value={Dist.CLIENT})
public class ModAudio {
    public static final float GAIN = 1.5f;
    private static final Map<Channel, Bounds> BOUNDS = new WeakHashMap<Channel, Bounds>();
    private static Field sourceField;
    private static boolean sourceAccessFailed;

    public static boolean owns(SoundInstance sound) {
        return sound.resolve().validPathChar().equals("lidar") || ActionSounds.isReplay(sound);
    }

    public static String effectPath(SoundInstance sound) {
        String key;
        int split;
        String path = sound.resolve().lambda$read$0();
        if (sound.resolve().validPathChar().equals("lidar") && path.startsWith("block_") && (split = path.lastIndexOf(95)) > 6 && ModSounds.BLOCK_AUDIO.containsKey(key = path.substring(6, split) + "." + path.substring(split + 1))) {
            return "block." + key;
        }
        return path;
    }

    public static float volume(SoundInstance sound, float baseline) {
        return ModAudio.owns(sound) ? baseline * 1.5f : baseline;
    }

    public static float baseline(SoundInstance sound) {
        float category = sound.getSource() == SoundSource.MASTER ? 1.0f : Minecraft.getInstance().options.lambda$new$11(sound.getSource());
        return Mth.lambda$static$0((float)(sound.getVolume() * category), (float)0.0f, (float)1.0f);
    }

    private static void start(SoundInstance sound, Channel channel) {
        boolean owned = ModAudio.owns(sound);
        ModAudio.configure(channel, owned);
        if (!owned) {
            return;
        }
        channel.lambda$pumpBuffers$1(ModAudio.volume(sound, ModAudio.baseline(sound)));
    }

    private static void configure(Channel channel, boolean owned) {
        if (sourceAccessFailed || !AL.getCapabilities().AL_SOFT_gain_clamp_ex) {
            return;
        }
        try {
            if (sourceField == null) {
                for (Field field : Channel.class.getDeclaredFields()) {
                    if (field.getType() != Integer.TYPE || !Modifier.isFinal(field.getModifiers()) || Modifier.isStatic(field.getModifiers())) continue;
                    sourceField = field;
                    field.setAccessible(true);
                    break;
                }
            }
            if (sourceField == null) {
                throw new IllegalStateException("Audio source field unavailable");
            }
            int source = sourceField.getInt(channel);
            if (owned) {
                Bounds original = BOUNDS.computeIfAbsent(channel, c -> new Bounds(AL10.alGetSourcef((int)source, (int)4109), AL10.alGetSourcef((int)source, (int)4110)));
                float limit = AL10.alGetFloat((int)8206);
                AL10.alSourcef((int)source, (int)4110, (float)Math.min(limit, original.maximum * 1.5f));
                AL10.alSourcef((int)source, (int)4109, (float)Math.min(limit, original.minimum * 1.5f));
            } else {
                Bounds original = BOUNDS.remove(channel);
                if (original == null) {
                    return;
                }
                AL10.alSourcef((int)source, (int)4109, (float)original.minimum);
                AL10.alSourcef((int)source, (int)4110, (float)original.maximum);
            }
        }
        catch (IllegalStateException | ReflectiveOperationException error) {
            sourceAccessFailed = true;
            LogUtils.getLogger().error("Unable to configure audio gain bounds", (Throwable)error);
        }
    }

    @SubscribeEvent(priority=Priority.LOWEST)
    public static void sound(PlaySoundSourceEvent event) {
        ModAudio.start(event.getSound(), event.getChannel());
    }

    @SubscribeEvent(priority=Priority.LOWEST)
    public static void stream(PlayStreamingSourceEvent event) {
        ModAudio.start(event.getSound(), event.getChannel());
    }

    private record Bounds(float minimum, float maximum) {
    }
}

