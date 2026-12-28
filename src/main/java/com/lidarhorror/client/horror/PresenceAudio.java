/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.sounds.SoundManager
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.sound.ModSounds;
import com.lidarhorror.sound.PresenceCue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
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
    private static final List<SoundInstance> playing = new ArrayList<SoundInstance>();
    private static SoundInstance voice;
    private static final Map<Integer, List<SoundInstance>> sources;
    private static final Map<Integer, Long> faceExpiry;

    public static void faceDetected(int source, Vec3 at) {
        SimpleSoundInstance sound = new SimpleSoundInstance((SoundEvent)ModSounds.FACE_DETECTED.get(), SoundSource.AMBIENT, PresenceAudio.volume(1.0f), 1.0f, RandomSource.triangle(), at.x, at.y, at.z);
        PresenceAudio.track(-source, (SoundInstance)sound);
        Minecraft.getInstance().getSoundManager().apply((SoundInstance)sound);
        faceExpiry.put(-source, Minecraft.getInstance().level.getGameTime() + 40L);
    }

    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        ArrayList expired = new ArrayList();
        faceExpiry.forEach((id, until) -> {
            if (level.getGameTime() >= until) {
                expired.add(id);
            }
        });
        Iterator iterator = expired.iterator();
        while (iterator.hasNext()) {
            int id2 = (Integer)iterator.next();
            faceExpiry.remove(id2);
            PresenceAudio.stopSource(id2);
        }
    }

    public static void play(HorrorMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || StoryClient.won || !HorrorConfig.SPEC.isLoaded()) {
            return;
        }
        PresenceCue extra = PresenceCue.fromCode(message.kind());
        if (extra != null) {
            if (extra.voice && voice != null) {
                mc.getSoundManager().prepare(voice);
            }
            MovingSound instance2 = new MovingSound((SoundEvent)ModSounds.CUES.get((Object)extra).get(), message, extra.gain);
            if (extra.voice) {
                voice = instance2;
            }
            PresenceAudio.track(message.id(), (SoundInstance)instance2);
            mc.getSoundManager().apply((SoundInstance)instance2);
            return;
        }
        SoundEvent sound = switch (message.kind()) {
            case 1 -> (SoundEvent)ModSounds.PRESENCE_STEP.get();
            case 2 -> (SoundEvent)ModSounds.PRESENCE_SCRAPE.get();
            case 3 -> (SoundEvent)ModSounds.PRESENCE_SIGNAL.get();
            case 4 -> (SoundEvent)ModSounds.PRESENCE_BREATH.get();
            case 5 -> (SoundEvent)ModSounds.PRESENCE_OVERLOAD.get();
            default -> (SoundEvent)ModSounds.PRESENCE_KNOCK.get();
        };
        playing.removeIf(instance -> !mc.getSoundManager().isActive(instance));
        SimpleSoundInstance instance3 = new SimpleSoundInstance(sound, SoundSource.AMBIENT, PresenceAudio.volume(message.strength() * PresenceAudio.gain(message.kind())), 0.88f + (float)(message.seed() & 7L) * 0.025f, RandomSource.triangle((long)message.seed()), message.x(), message.y(), message.z());
        PresenceAudio.track(message.id(), (SoundInstance)instance3);
        mc.getSoundManager().apply((SoundInstance)instance3);
    }

    public static void track(int source, SoundInstance sound) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        playing.removeIf(s -> !manager.isActive(s));
        playing.add(sound);
        sources.computeIfAbsent(source, id -> new ArrayList()).add(sound);
    }

    public static void move(HorrorMessage message) {
        List<SoundInstance> list = sources.get(message.id());
        if (list != null) {
            for (SoundInstance sound : list) {
                if (!(sound instanceof MovingSound)) continue;
                MovingSound moving = (MovingSound)sound;
                moving.move(message);
            }
        }
    }

    public static void stop() {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (SoundInstance sound : playing) {
            manager.prepare(sound);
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
                Minecraft.getInstance().getSoundManager().prepare(sound);
                playing.remove(sound);
            }
        }
    }

    public static float volume(float strength) {
        Minecraft mc = Minecraft.getInstance();
        float dimension = mc.level != null && mc.level.dimension() == Level.END ? 2.0f : 1.0f;
        return 3.0f * Math.min(1.0f, ((Double)HorrorConfig.VOLUME.get()).floatValue() * strength * 4.0f * dimension);
    }

    public static float gain(int kind) {
        return switch (kind) {
            case 0 -> 4.0f;
            case 1 -> 3.0f;
            case 2 -> 1.6f;
            case 5 -> 1.5f;
            default -> 1.0f;
        };
    }

    static {
        sources = new HashMap<Integer, List<SoundInstance>>();
        faceExpiry = new HashMap<Integer, Long>();
    }

    private static final class MovingSound
    extends AbstractTickableSoundInstance {
        private final float gain;

        MovingSound(SoundEvent sound, HorrorMessage message, float gain) {
            super(sound, SoundSource.AMBIENT, RandomSource.triangle((long)message.seed()));
            this.gain = gain;
            this.pitch = 0.94f + (float)(message.seed() & 3L) * 0.025f;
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

