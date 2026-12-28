/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.logging.LogUtils
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance$Attenuation
 *  net.minecraft.client.sounds.ChannelAccess$ChannelHandle
 *  net.minecraft.client.sounds.SoundEngine
 *  net.minecraft.client.sounds.SoundManager
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.Mth
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.level.Level
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.client.event.sound.PlaySoundEvent
 *  net.minecraftforge.event.TickEvent$ClientTickEvent
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$RenderTickEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.client.sound;

import com.lidarhorror.Edition;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.client.sound.ModAudio;
import com.lidarhorror.sound.ModSounds;
import com.lidarhorror.sound.PresenceCue;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar", value={Dist.CLIENT})
public class CorruptionAudio {
    private static Ambient loop;
    private static int startGraceTicks;
    private static Field engineField;
    private static Field channelsField;
    private static boolean reflectionFailed;

    public static void stopAmbient() {
        if (loop != null) {
            loop.finish();
            Minecraft.getInstance().getSoundManager().prepare((SoundInstance)loop);
            loop = null;
        }
        startGraceTicks = 0;
    }

    public static boolean muted(String path, int day) {
        return day >= 9 && (path.startsWith("block.water") || path.startsWith("block.lava") || path.startsWith("ambient.underwater") || path.contains(".attack"));
    }

    public static float pitch(String path, int day, long tick) {
        boolean scanner;
        boolean bl = scanner = path.equals("scan_local_loop") || path.equals("scan_sweep_loop");
        if (day < 11 || scanner && day < 13) {
            return 1.0f;
        }
        double phase = (double)(path.hashCode() & 0xFF) * 0.13 + (double)tick * (day >= 13 ? 0.41 : 0.14);
        return (float)(day >= 13 ? 0.7 + 0.18 * Math.sin(phase) + 0.07 * Math.sin(phase * 3.3) : 0.9 + 0.085 * Math.sin(phase));
    }

    @SubscribeEvent
    public static void play(PlaySoundEvent event) {
        Minecraft mc = Minecraft.getInstance();
        SoundInstance sound = event.getSound();
        if (sound == null) {
            return;
        }
        if (sound.getSource() == SoundSource.MUSIC || sound.resolve().validPathChar().equals("minecraft") && sound.resolve().lambda$read$0().startsWith("music.")) {
            event.setSound(null);
            return;
        }
        if (mc.level == null || StoryClient.won) {
            return;
        }
        if (sound.resolve().validPathChar().equals("minecraft") && CorruptionAudio.muted(sound.resolve().lambda$read$0(), StoryClient.day)) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        boolean audible;
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.getMusicManager().stopPlaying();
        boolean wanted = Edition.ENTITY && mc.level != null && mc.player != null && mc.player.isAlive() && (StoryClient.introduced || mc.level.dimension() == Level.END) && !StoryClient.won;
        boolean bl = audible = mc.options.lambda$new$11(SoundSource.MASTER) > 0.0f && mc.options.lambda$new$11(SoundSource.AMBIENT) > 0.0f;
        if (!wanted || !audible) {
            CorruptionAudio.stopAmbient();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        SoundManager manager = mc.getSoundManager();
        if (loop != null && (loop.isStopped() || startGraceTicks == 0 && !manager.isActive((SoundInstance)loop))) {
            CorruptionAudio.stopAmbient();
        }
        if (loop == null) {
            loop = new Ambient();
            startGraceTicks = 20;
            manager.apply((SoundInstance)loop);
        } else if (startGraceTicks > 0) {
            --startGraceTicks;
        }
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            CorruptionAudio.applyChannels();
        }
    }

    private static void applyChannels() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || reflectionFailed) {
            return;
        }
        try {
            if (engineField == null) {
                for (Field f : SoundManager.class.getDeclaredFields()) {
                    if (f.getType() != SoundEngine.class) continue;
                    engineField = f;
                    f.setAccessible(true);
                    break;
                }
                for (Field f : SoundEngine.class.getDeclaredFields()) {
                    if (!f.getGenericType().getTypeName().contains("SoundInstance") || !f.getGenericType().getTypeName().contains("ChannelHandle")) continue;
                    channelsField = f;
                    f.setAccessible(true);
                    break;
                }
                if (engineField == null || channelsField == null) {
                    throw new IllegalStateException("Audio channel map unavailable");
                }
            }
            Map channels = (Map)channelsField.get(engineField.get(mc.getSoundManager()));
            long tick = mc.level.getGameTime();
            int day = StoryClient.day;
            for (Map.Entry entry : new ArrayList(channels.entrySet())) {
                float volume;
                boolean distort;
                SoundInstance sound = (SoundInstance)entry.getKey();
                String namespace = sound.resolve().validPathChar();
                String path = ModAudio.effectPath(sound);
                boolean vanilla = namespace.equals("minecraft");
                boolean scanner = namespace.equals("lidar") && path.startsWith("scan_");
                boolean bl = distort = !StoryClient.won && day >= 9 && !scanner && !(sound instanceof Ambient) && (day >= 11 || vanilla && CorruptionAudio.muted(path, day));
                if (!ModAudio.owns(sound) && !distort) continue;
                float pitch = distort ? Mth.lambda$static$0((float)(sound.getPitch() * CorruptionAudio.pitch(path, day, tick)), (float)0.5f, (float)2.0f) : sound.getPitch();
                float f = volume = ModAudio.owns(sound) ? ModAudio.baseline(sound) : Mth.lambda$static$0((float)(sound.getVolume() * mc.options.lambda$new$11(sound.getSource())), (float)0.0f, (float)1.0f);
                if (distort && vanilla && CorruptionAudio.muted(path, day)) {
                    volume = 0.0f;
                } else if (distort && day >= 13 && (tick + (long)path.hashCode() & 0x1FL) < 3L) {
                    volume *= 0.45f;
                }
                float level = ModAudio.volume(sound, volume);
                ((ChannelAccess.ChannelHandle)entry.getValue()).execute(channel -> {
                    if (distort) {
                        channel.pumpBuffers(pitch);
                    }
                    channel.lambda$pumpBuffers$1(level);
                });
            }
        }
        catch (Exception error) {
            reflectionFailed = true;
            LogUtils.getLogger().error("Unable to apply corruption audio", (Throwable)error);
        }
    }

    private static final class Ambient
    extends AbstractTickableSoundInstance {
        private int age;

        Ambient() {
            super((SoundEvent)ModSounds.CUES.get((Object)PresenceCue.AMBIENT).get(), SoundSource.AMBIENT, RandomSource.triangle());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = 0.0f;
        }

        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || !StoryClient.introduced && mc.level.dimension() != Level.END || StoryClient.won) {
                this.stop();
                return;
            }
            ++this.age;
            float fade = Math.min(1.0f, (float)this.age / 160.0f);
            float dimension = mc.level.dimension() == Level.END ? 2.0f : 1.0f;
            this.volume = 0.15f * dimension * fade * fade * (3.0f - 2.0f * fade);
            this.pitch = 1.0f;
        }

        public boolean canStartSilent() {
            return true;
        }

        void finish() {
            this.stop();
        }
    }
}

