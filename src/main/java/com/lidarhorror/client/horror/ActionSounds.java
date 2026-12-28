/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.Sound
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance$Attenuation
 *  net.minecraft.client.sounds.SoundManager
 *  net.minecraft.client.sounds.WeighedSoundEvents
 *  net.minecraft.core.BlockPos
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.level.LevelReader
 *  net.minecraft.world.level.block.SoundType
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.client.event.sound.PlaySoundSourceEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.horror.PresenceAudio;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.WorldSoundMessage;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidarhorror", value={Dist.CLIENT})
public class ActionSounds {
    private static volatile Recording step;
    private static volatile Recording block;
    private static final ArrayDeque<Recording> impacts;
    private static List<Recording> reply;

    public static boolean isReplay(SoundInstance sound) {
        return sound instanceof Replay;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void played(PlaySoundSourceEvent event) {
        Minecraft mc = Minecraft.getInstance();
        SoundInstance sound = event.getSound();
        if (mc.player == null || sound instanceof Replay) {
            return;
        }
        String path = sound.resolve().lambda$read$0();
        Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        if (sound.getSound() == null) {
            return;
        }
        if (sound.getSource() == SoundSource.PLAYERS && (path.endsWith(".step") || path.endsWith("_step")) && at.lengthSqr(mc.player.position()) < 2.0) {
            step = new Recording(sound.resolve(), sound.getSound(), sound.getVolume(), sound.getPitch());
        }
        if (sound.getSource() == SoundSource.BLOCKS && (path.endsWith(".hit") || path.endsWith(".break") || path.endsWith("_step")) && at.lengthSqr(mc.player.position()) < 40.0 && mc.options.keyAttack.isDown()) {
            block = new Recording(sound.resolve(), sound.getSound(), sound.getVolume(), sound.getPitch());
            ArrayDeque<Recording> arrayDeque = impacts;
            synchronized (arrayDeque) {
                impacts.addLast(block);
                while (impacts.size() > 3) {
                    impacts.removeFirst();
                }
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void replay(HorrorMessage message) {
        Recording record;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || StoryClient.won) {
            return;
        }
        Recording recording = record = message.kind() == 0 ? step : block;
        if (message.kind() >= 2 && message.kind() <= 4) {
            ArrayDeque<Recording> arrayDeque = impacts;
            synchronized (arrayDeque) {
                if (message.kind() == 2) {
                    reply = List.copyOf(impacts);
                }
                if (!reply.isEmpty()) {
                    record = reply.get(Math.min(reply.size() - 1, message.kind() - 2));
                }
            }
        }
        if (record == null) {
            BlockPos pos = message.kind() == 0 ? mc.player.getOnPos() : BlockPos.lambda$static$0((double)message.x(), (double)message.y(), (double)message.z());
            SoundType material = mc.level.getBlockState(pos).getSoundType((LevelReader)mc.level, pos, (Entity)mc.player);
            SoundEvent sound = message.kind() == 0 ? material.getStepSound() : material.getHitSound();
            record = new Recording(sound.lambda$static$0(), null, message.kind() == 0 ? 0.15f : 0.25f, material.getPitch());
        }
        Replay replay = new Replay(record, new Vec3(message.x(), message.y(), message.z()), Math.max(0.3f, message.strength()) * 6.0f, SoundSource.AMBIENT);
        PresenceAudio.track(message.id(), (SoundInstance)replay);
        mc.getSoundManager().apply((SoundInstance)replay);
    }

    public static void world(WorldSoundMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        mc.getSoundManager().apply((SoundInstance)new Replay(new Recording(message.sound(), null, message.volume(), message.pitch()), message.at(), 1.0f, SoundSource.BLOCKS));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void reset() {
        block = null;
        step = null;
        ArrayDeque<Recording> arrayDeque = impacts;
        synchronized (arrayDeque) {
            impacts.clear();
            reply = List.of();
        }
    }

    public static ResourceLocation lastStepSample() {
        return step == null || ActionSounds.step.sample == null ? null : ActionSounds.step.sample.preloadIfRequired();
    }

    public static ResourceLocation lastBlockSample() {
        return block == null || ActionSounds.block.sample == null ? null : ActionSounds.block.sample.preloadIfRequired();
    }

    static {
        impacts = new ArrayDeque();
        reply = List.of();
    }

    private static final class Replay
    extends SimpleSoundInstance {
        private final Sound sample;

        Replay(Recording record, Vec3 at, float strength, SoundSource category) {
            super(record.event, category, record.volume * strength, record.pitch, RandomSource.triangle(), false, 0, SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false);
            this.sample = record.sample;
        }

        public WeighedSoundEvents resolve(SoundManager manager) {
            WeighedSoundEvents event = super.resolve(manager);
            if (this.sample != null) {
                this.sound = this.sample;
            }
            return event;
        }
    }

    private record Recording(ResourceLocation event, Sound sample, float volume, float pitch) {
    }
}

