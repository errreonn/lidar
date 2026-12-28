/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.logging.LogUtils
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance$Attenuation
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.Mth
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Matrix4f
 *  org.joml.Quaternionf
 *  org.joml.Quaternionfc
 *  org.joml.Vector3f
 *  org.joml.Vector3fc
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.debug.SurfaceReality;
import com.lidarhorror.client.horror.HitAudio;
import com.lidarhorror.client.horror.HitGeometry;
import com.lidarhorror.client.horror.HitOverlay;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.PresenceAudio;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.client.memory.FlyingVoid;
import com.lidarhorror.client.memory.MemoryLoss;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.memory.SurfaceEraser;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import com.lidarhorror.horror.shape.FaultVolume;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.scanner.ScanMode;
import com.lidarhorror.sound.ModSounds;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class HitAftermath {
    private static Active active;
    private static ClientLevel level;
    private static PointMemory memory;
    private static long generation;
    private static long reverseUntil;
    private static int reverseSource;
    private static int lastCode;
    private static int voidRemoved;
    private static SurfaceEraser reverse;
    private static FaultVolume lastVoid;
    private static Breath breath;
    private static double redirectedY;
    private static final Map<PointMemory, LinkedHashSet<Integer>> OWNED;
    private static final Map<PointMemory, LinkedHashMap<Integer, MemoryLoss>> LOSSES;
    private static final Map<Integer, SurfaceEraser> ERASERS;
    private static final Map<Integer, FlyingVoid> VOIDS;

    private static MemoryLoss loss(PointMemory bank, int source, PointMemory.Mask mask) {
        MemoryLoss entry = new MemoryLoss(bank, mask);
        LinkedHashMap losses = LOSSES.computeIfAbsent(bank, k -> new LinkedHashMap());
        losses.put(source, entry);
        while (losses.size() > 64) {
            losses.remove(losses.keySet().iterator().next());
        }
        return entry;
    }

    public static void refreshed(PointMemory bank, double x, double y, double z) {
        LinkedHashMap<Integer, MemoryLoss> losses = LOSSES.get(bank);
        if (losses != null) {
            for (MemoryLoss entry : losses.values()) {
                entry.refill(x, y, z);
            }
        }
    }

    private static long now() {
        ClientLevel l = Minecraft.getInstance().level;
        return l == null ? 0L : l.getGameTime();
    }

    public static void receive(HorrorMessage message) {
        if (message.kind() == 0) {
            HitAftermath.clear(true);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!LidarClient.INSTANCE.isActive() || mc.player == null || !mc.player.isAlive() || StoryClient.won) {
            return;
        }
        HitAftereffect effect = HitAftereffect.byCode(message.kind());
        if (effect == null) {
            return;
        }
        if (level != mc.level || memory != LidarClient.INSTANCE.memory() || memory.generation() != generation) {
            HitAftermath.reset();
        }
        level = mc.level;
        memory = LidarClient.INSTANCE.memory();
        generation = memory.generation();
        lastCode = effect.code;
        memory.sourceSeverity(message.id(), effect.severity());
        LinkedHashSet owned = OWNED.computeIfAbsent(memory, k -> new LinkedHashSet());
        owned.add(message.id());
        while (owned.size() > 64) {
            owned.remove(owned.iterator().next());
        }
        if (DebuggerClient.INSTANCE.exclusive()) {
            DebuggerClient.INSTANCE.cancel(true);
        }
        HitAudio.impact(message.seed());
        if (effect != HitAftereffect.MEMORY_VOID) {
            HitAudio.glitch(effect);
        }
        if (effect == HitAftereffect.IMPACT_MEMORY || effect == HitAftereffect.FACE_IN_BLACK || effect == HitAftereffect.FALSE_END) {
            WorldImprints.add(message);
            if (effect != HitAftereffect.FACE_IN_BLACK) {
                HitAftermath.finishVisual();
                return;
            }
        }
        if (effect == HitAftereffect.REVERSE_SCAN) {
            HitAftermath.finishReverse();
            reverseSource = message.id();
            reverseUntil = HitAftermath.now() + 200L;
            Vec3 eye = mc.player.getEyePosition();
            reverse = new SurfaceEraser(memory, eye.x, eye.y, eye.z, LidarClient.INSTANCE.range() + 96.0);
            PointMemory.Mask mask = reverse.liveMask();
            MemoryEffects.archiveLoss(memory, reverseSource, mask);
            reverse.onErased(HitAftermath.loss(memory, reverseSource, mask)::add);
            ERASERS.put(reverseSource, reverse);
            return;
        }
        if (effect == HitAftereffect.MEMORY_VOID) {
            HitAftermath.eraseVolume(message);
            return;
        }
        HitAftermath.finishVisual();
        active = new Active(message);
        if (effect == HitAftereffect.INSIDE_ENTITY) {
            HitAftermath.active.mesh = HitGeometry.interior(message.seed());
        }
        if (effect == HitAftereffect.HAND_PRINT) {
            HitOverlay.prepareHand(message.seed());
        }
        if (effect == HitAftereffect.SECOND_BREATH) {
            breath = new Breath(message.seed());
            mc.getSoundManager().apply((SoundInstance)breath);
        }
        if (effect == HitAftereffect.BRIEF_FAILURE) {
            LidarClient.INSTANCE.interruptScan();
        }
        LogUtils.getLogger().info("LIDAR_HIT start code={} source={}", (Object)effect.code, (Object)message.id());
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level || mc.player == null || !mc.player.isAlive() || StoryClient.won || !LidarClient.INSTANCE.isActive() || memory != null && memory.generation() != generation) {
            HitAftermath.reset();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (reverse != null && HitAftermath.now() >= reverseUntil) {
            HitAftermath.finishReverse();
        }
        if (active != null) {
            long scanned;
            long age = HitAftermath.now() - HitAftermath.active.start;
            long l = scanned = HitAftermath.active.scanAt < 0L ? -1L : HitAftermath.now() - HitAftermath.active.scanAt;
            if (HitAftermath.active.effect == HitAftereffect.BRIEF_FAILURE && age >= 60L && !HitAftermath.active.recoverySound) {
                HitAftermath.active.recoverySound = true;
                HitAudio.recovery();
            }
            if ((HitAftermath.active.effect != HitAftereffect.WRONG_DIRECTION ? age >= (long)HitAftermath.active.effect.ticks : (scanned >= 0L ? scanned >= 120L : age >= (long)HitAftermath.active.effect.ticks)) || HitAftermath.active.effect == HitAftereffect.HAND_PRINT && HitAftermath.recovery() >= 1.0f || HitAftermath.active.effect == HitAftereffect.FALSE_APPROACH && HitAftermath.active.ended) {
                HitAftermath.finishVisual();
            }
        }
    }

    public static void frame() {
        Object job;
        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        long deadline = System.nanoTime() + 2000000L;
        Iterator<Object> it = ERASERS.values().iterator();
        while (it.hasNext()) {
            job = it.next();
            ((SurfaceEraser)job).step(200000, Math.min(deadline, System.nanoTime() + 750000L));
            if (!((SurfaceEraser)job).complete()) continue;
            it.remove();
        }
        it = VOIDS.values().iterator();
        while (it.hasNext()) {
            job = (FlyingVoid)it.next();
            ((FlyingVoid)job).step((double)((float)HitAftermath.now() + Minecraft.getInstance().getFrameTime()) / 20.0, Math.min(deadline, System.nanoTime() + 750000L));
            voidRemoved = ((FlyingVoid)job).erased();
            if (!((FlyingVoid)job).complete()) continue;
            it.remove();
        }
        PointMemory bank = LidarClient.INSTANCE.memory();
        LinkedHashMap<Integer, MemoryLoss> losses = LOSSES.get(bank);
        if (losses != null) {
            Iterator<Map.Entry<Integer, MemoryLoss>> it2 = losses.entrySet().iterator();
            while (it2.hasNext()) {
                Map.Entry<Integer, MemoryLoss> e = it2.next();
                e.getValue().step(deadline);
                if (ERASERS.containsKey(e.getKey()) || VOIDS.containsKey(e.getKey()) || !e.getValue().mask.slots().isEmpty()) continue;
                MemoryEffects.forgetLoss(bank, e.getKey());
                it2.remove();
            }
        }
    }

    public static void scanStarted(ScanMode mode) {
        if (active == null || HitAftermath.active.scanAt >= 0L) {
            return;
        }
        if (HitAftermath.active.effect == HitAftereffect.FALSE_APPROACH && !mode.isSweep() || HitAftermath.powerCut()) {
            return;
        }
        HitAftermath.active.scanAt = HitAftermath.now();
    }

    public static void scanEnded() {
        if (active != null && HitAftermath.active.scanAt >= 0L && HitAftermath.active.effect == HitAftereffect.FALSE_APPROACH) {
            HitAftermath.active.ended = true;
        }
    }

    public static void samples(int source, int count) {
        if (active != null && HitAftermath.active.source == source) {
            HitAftermath.active.samples = (int)Math.min(1000000L, (long)HitAftermath.active.samples + (long)count);
        }
    }

    public static int code() {
        return active == null ? 0 : HitAftermath.active.effect.code;
    }

    public static int lastCode() {
        return lastCode;
    }

    public static int source() {
        return active == null ? 0 : HitAftermath.active.source;
    }

    public static float strength() {
        return active == null ? 0.0f : HitAftermath.active.strength;
    }

    public static float age() {
        return active == null ? 0.0f : ((float)(HitAftermath.now() - HitAftermath.active.start) + Minecraft.getInstance().getFrameTime()) / 20.0f;
    }

    public static float progress() {
        return active == null ? 0.0f : Math.min(1.0f, HitAftermath.age() * 20.0f / (float)HitAftermath.active.effect.ticks);
    }

    public static float recovery() {
        return active == null ? 0.0f : Math.min(1.0f, (float)HitAftermath.active.samples / (HitAftermath.active.effect == HitAftereffect.HAND_PRINT ? 120000.0f : 60000.0f));
    }

    public static int snapshotSource() {
        return active != null && HitAftermath.active.effect.snapshot() ? HitAftermath.active.source : 0;
    }

    public static float shiftX() {
        LocalPlayer p = Minecraft.getInstance().player;
        return active == null || p == null ? 0.0f : Mth.murmurHash3Mixer((float)(p.getYRot() - HitAftermath.active.yaw)) / 180.0f;
    }

    public static float shiftY() {
        LocalPlayer p = Minecraft.getInstance().player;
        return active == null || p == null ? 0.0f : (p.getXRot() - HitAftermath.active.pitch) / 180.0f;
    }

    public static boolean powerCut() {
        return active != null && HitAftermath.active.effect == HitAftereffect.BRIEF_FAILURE && HitAftermath.now() - HitAftermath.active.start < 60L;
    }

    public static boolean reversing() {
        return reverse != null && HitAftermath.now() < reverseUntil && reverse.current();
    }

    public static SurfaceEraser eraser() {
        return HitAftermath.reversing() && LidarClient.INSTANCE.displayedMode().isSweep() ? reverse : null;
    }

    public static int erased() {
        return reverse == null ? 0 : reverse.erased();
    }

    public static long reverseRemaining() {
        return reverse == null ? 0L : Math.max(0L, reverseUntil - HitAftermath.now());
    }

    public static FaultVolume voidVolume() {
        return lastVoid;
    }

    public static int voidRemoved() {
        return voidRemoved;
    }

    public static float dropRate() {
        return active != null && HitAftermath.active.effect == HitAftereffect.BRIEF_FAILURE && !HitAftermath.powerCut() ? 0.45f * Math.max(0.0f, 1.0f - (float)(HitAftermath.now() - HitAftermath.active.start - 60L) / 80.0f) : 0.0f;
    }

    public static float audioGain() {
        return HitAftermath.dropRate() > 0.0f ? (HitAftermath.now() % 4L == 0L ? 0.08f : (HitAftermath.now() % 4L == 1L ? 0.4f : 1.0f)) : 1.0f;
    }

    public static boolean redirecting() {
        return active != null && HitAftermath.active.effect == HitAftereffect.WRONG_DIRECTION && HitAftermath.active.scanAt >= 0L && HitAftermath.now() - HitAftermath.active.scanAt < 120L;
    }

    public static boolean inverseSound() {
        return HitAftermath.reversing() && LidarClient.INSTANCE.displayedMode().isSweep() || HitAftermath.redirecting();
    }

    public static float interference() {
        return HitAftermath.code() == HitAftereffect.BRIEF_FAILURE.code ? (HitAftermath.powerCut() ? 0.7f : 0.65f * Math.max(0.0f, 1.0f - (float)(HitAftermath.now() - HitAftermath.active.start - 60L) / 80.0f)) : 0.0f;
    }

    public static double redirectedY() {
        return redirectedY;
    }

    public static Vec3 breathPosition() {
        return breath == null ? null : new Vec3(breath.getX(), breath.getY(), breath.getZ());
    }

    public static void redirectUniforms(ShaderInstance shader, Vec3 origin) {
        if (!HitAftermath.redirecting()) {
            shader.parseUniformNode("AimAmount").set(0.0f);
            return;
        }
        Vec3 to = HitAftermath.active.attacker.multiply(origin);
        if (to.lengthSqr() < 0.01) {
            to = new Vec3(-HitAftermath.active.forward.z, HitAftermath.active.forward.y, HitAftermath.active.forward.x);
        }
        to = to.multiply();
        float amount = 1.0f - Math.min(1.0f, (float)(HitAftermath.now() - HitAftermath.active.scanAt) / 120.0f);
        Vec3 from = Minecraft.getInstance().player.getLookAngle();
        Quaternionf rotation = new Quaternionf().rotationTo((Vector3fc)new Vector3f((float)from.x, (float)from.y, (float)from.z), (Vector3fc)new Vector3f((float)to.x, (float)to.y, (float)to.z));
        shader.parseUniformNode("AimRotation").set(new Matrix4f().rotation((Quaternionfc)new Quaternionf().slerp((Quaternionfc)rotation, amount)));
        shader.parseUniformNode("AimTarget").set((float)to.x, (float)to.y, (float)to.z);
        shader.parseUniformNode("AimAmount").set(amount * 0.9f);
    }

    public static List<ScanMesh> meshes(Vec3 camera) {
        Vec3 f;
        if (active == null) {
            return List.of();
        }
        if (HitAftermath.active.effect == HitAftereffect.INSIDE_ENTITY) {
            return List.of(new ScanMesh(HitAftermath.active.mesh, camera, HitAftermath.active.yaw, -1000000.0, 1000000.0, HitAftermath.active.source));
        }
        if (HitAftermath.active.effect != HitAftereffect.FALSE_APPROACH || HitAftermath.active.scanAt < 0L || HitAftermath.active.ended) {
            return List.of();
        }
        if (HitAftermath.active.mesh == null) {
            HitAftermath.active.mesh = AnomalyGeometry.build(ManifestationForm.FIGURE, 4.65, HitAftermath.active.seed, 0.0f, false);
        }
        if ((f = HitAftermath.active.forward.multiply(1.0, 0.0, 1.0).multiply()).lengthSqr() < 0.1) {
            f = new Vec3(0.0, 0.0, 1.0);
        }
        Vec3 right = new Vec3(-f.z, 0.0, f.x);
        ArrayList<ScanMesh> result = new ArrayList<ScanMesh>();
        float progress = (float)LidarClient.INSTANCE.sweepProgress();
        for (int i = 0; i < 3; ++i) {
            Vec3 at;
            float fit;
            if (!((double)progress >= (double)i * 0.26) || (fit = AnomalyPlacement.fitHeight((Level)Minecraft.getInstance().level, at = HitAftermath.active.eye.lambda$static$0(0.0, (double)(-Minecraft.getInstance().player.getEyeHeight()), 0.0).reverse(f.lambda$static$1(6.5 - (double)i * 1.5)).reverse(right.lambda$static$1((double)(i - 1) * 0.8)), 4.65)) <= 0.0f) continue;
            result.add(new ScanMesh(HitAftermath.active.mesh, at.lambda$static$0(0.0, (double)fit - 4.65, 0.0), HitAftermath.active.yaw + 180.0f, at.y, at.y + (double)fit, HitAftermath.active.source));
        }
        return result;
    }

    private static void eraseVolume(HorrorMessage message) {
        LidarClient.INSTANCE.interruptScan();
        LocalPlayer p = Minecraft.getInstance().player;
        Vec3 anchor = p.getEyePosition().reverse(p.getLookAngle().lambda$static$1(7.0));
        Random random = new Random(message.seed());
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 128 && memory.size() > 0; ++i) {
            double score;
            Vec3 at;
            double d;
            int slot2 = memory.slotFromOldest(random.nextInt(memory.size()));
            if ((memory.color(slot2) & 0xFF) == 0 || (d = (at = new Vec3(memory.x(slot2), memory.y(slot2), memory.z(slot2))).lengthSqr(p.getEyePosition())) > LidarClient.INSTANCE.range() * LidarClient.INSTANCE.range() || d < 4.0 || !((score = at.lengthSqr(p.getEyePosition().reverse(p.getLookAngle().lambda$static$1(7.0)))) < best)) continue;
            best = score;
            anchor = at;
        }
        FaultVolume shape = lastVoid = new FaultVolume(anchor.x, anchor.y, anchor.z, message.seed());
        MemoryLoss[] tracker = new MemoryLoss[1];
        FlyingVoid job = new FlyingVoid(memory, shape, slot -> tracker[0].add(slot), () -> HitAudio.glitch(HitAftereffect.MEMORY_VOID));
        tracker[0] = HitAftermath.loss(memory, message.id(), job.mask());
        MemoryEffects.archiveLoss(memory, message.id(), job.mask());
        VOIDS.put(message.id(), job);
        voidRemoved = 0;
        LogUtils.getLogger().info("LIDAR_HIT void source={} shape={} size={}x{}x{} removed={}", new Object[]{message.id(), shape.shape, shape.width, shape.height, shape.depth, voidRemoved});
    }

    public static Set<Integer> debugSources(DebugView view) {
        LinkedHashSet<Integer> result = new LinkedHashSet<Integer>();
        if (active != null && HitAftermath.active.effect != HitAftereffect.SECOND_BREATH && HitAftermath.active.effect != HitAftereffect.FALSE_APPROACH && HitAftermath.active.effect != HitAftereffect.WRONG_DIRECTION && !HitAftermath.powerCut()) {
            result.add(HitAftermath.active.source);
        }
        if (reverse != null && reverse.erased() > 0) {
            PointMemory.Mask mask = reverse.liveMask();
            int slot = mask.slots().nextSetBit(0);
            while (slot >= 0) {
                if (memory.valid(mask, slot) && view.contains(memory.x(slot), memory.y(slot), memory.z(slot))) {
                    result.add(reverseSource);
                    break;
                }
                slot = mask.slots().nextSetBit(slot + 1);
            }
        }
        result.addAll(WorldImprints.debugSources(view));
        return result;
    }

    public static void cure(int source) {
        LinkedHashMap<Integer, MemoryLoss> losses;
        FlyingVoid v;
        SurfaceEraser e;
        WorldImprints.cure(source);
        if (active != null && HitAftermath.active.source == source) {
            HitAftermath.finishVisual();
        }
        if (reverse != null && reverseSource == source) {
            HitAftermath.finishReverse();
        }
        if ((e = ERASERS.remove(source)) != null) {
            e.cancel();
        }
        if ((v = VOIDS.remove(source)) != null) {
            v.cancel();
        }
        if ((losses = LOSSES.get(LidarClient.INSTANCE.memory())) != null) {
            losses.remove(source);
        }
    }

    private static void finishReverse() {
        if (reverse != null) {
            reverse.finish();
            reverse = null;
        }
        reverseUntil = 0L;
        reverseSource = 0;
    }

    private static void cancelJobs() {
        ERASERS.values().forEach(SurfaceEraser::cancel);
        ERASERS.clear();
        VOIDS.values().forEach(FlyingVoid::cancel);
        VOIDS.clear();
    }

    private static void finishVisual() {
        if (active != null && HitAftermath.active.effect == HitAftereffect.INSIDE_ENTITY) {
            HorrorClient.INSTANCE.discardCapturedSource(HitAftermath.active.source);
        }
        active = null;
        if (breath != null) {
            breath.finish();
            Minecraft.getInstance().getSoundManager().prepare((SoundInstance)breath);
            breath = null;
        }
    }

    public static void clear(boolean restore) {
        HitAudio.clear();
        if (restore) {
            LidarClient.INSTANCE.interruptScan();
            WorldImprints.clearCurrent();
        }
        HitAftermath.finishVisual();
        HitAftermath.finishReverse();
        HitAftermath.cancelJobs();
        PointMemory m = LidarClient.INSTANCE.memory();
        LinkedHashSet<Integer> sources = OWNED.remove(m);
        if (sources != null && restore) {
            SurfaceReality reality = new SurfaceReality();
            Iterator iterator = sources.iterator();
            while (iterator.hasNext()) {
                int source = (Integer)iterator.next();
                MemoryEffects.debugRepair(source, reality);
                HorrorClient.INSTANCE.discardCapturedSource(source);
            }
        }
        LOSSES.remove(m);
        lastVoid = null;
        lastCode = 0;
        voidRemoved = 0;
    }

    public static void reset() {
        HitAudio.clear();
        HitAftermath.finishVisual();
        HitAftermath.finishReverse();
        HitAftermath.cancelJobs();
        level = null;
        memory = null;
        generation = 0L;
        lastVoid = null;
        lastCode = 0;
        voidRemoved = 0;
    }

    static {
        OWNED = new WeakHashMap<PointMemory, LinkedHashSet<Integer>>();
        LOSSES = new WeakHashMap<PointMemory, LinkedHashMap<Integer, MemoryLoss>>();
        ERASERS = new LinkedHashMap<Integer, SurfaceEraser>();
        VOIDS = new LinkedHashMap<Integer, FlyingVoid>();
    }

    private static final class Active {
        final HitAftereffect effect;
        final int source;
        final long seed;
        final long start;
        final float strength;
        final float yaw;
        final float pitch;
        final Vec3 attacker;
        final Vec3 eye;
        final Vec3 forward;
        long scanAt = -1L;
        int samples;
        boolean ended;
        boolean recoverySound;
        AnomalyGeometry.Mesh mesh;

        Active(HorrorMessage m) {
            LocalPlayer p = Minecraft.getInstance().player;
            this.effect = HitAftereffect.byCode(m.kind());
            this.source = m.id();
            this.seed = m.seed();
            this.start = HitAftermath.now();
            this.strength = m.strength();
            this.yaw = p.getYRot();
            this.pitch = p.getXRot();
            this.attacker = new Vec3(m.x(), m.y(), m.z());
            this.eye = p.getEyePosition();
            this.forward = p.getLookAngle();
        }
    }

    private static final class Breath
    extends AbstractTickableSoundInstance {
        Breath(long seed) {
            super((SoundEvent)ModSounds.PRESENCE_BREATH.get(), SoundSource.AMBIENT, RandomSource.triangle((long)seed));
            this.looping = true;
            this.delay = 0;
            this.pitch = 0.78f;
            this.attenuation = SoundInstance.Attenuation.NONE;
            Vec3 eye = Minecraft.getInstance().player.getEyePosition();
            this.x = eye.x;
            this.y = eye.y;
            this.z = eye.z;
            this.volume = 0.0f;
        }

        public boolean canStartSilent() {
            return true;
        }

        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (active == null || HitAftermath.active.effect != HitAftereffect.SECOND_BREATH || mc.player == null || !mc.player.isAlive()) {
                this.stop();
                return;
            }
            Vec3 f = mc.player.getLookAngle();
            Vec3 target = mc.player.getEyePosition().lambda$static$0(-f.z * 0.45 - f.x * 0.2, 0.06, f.x * 0.45 - f.z * 0.2);
            double follow = HitAftermath.now() % 17L < 4L ? 0.12 : 0.35;
            this.x += (target.x - this.x) * follow;
            this.y += (target.y - this.y) * follow;
            this.z += (target.z - this.z) * follow;
            float elapsed = (float)(HitAftermath.now() - HitAftermath.active.start) / 20.0f;
            this.volume = PresenceAudio.volume(0.24f) * Math.min(1.0f, elapsed * 3.0f) * Math.min(1.0f, Math.max(0.0f, 6.0f - elapsed) / 2.0f);
        }

        void finish() {
            this.stop();
        }
    }

    public record ScanMesh(AnomalyGeometry.Mesh mesh, Vec3 position, float yaw, double bottom, double top, int source) {
    }
}

