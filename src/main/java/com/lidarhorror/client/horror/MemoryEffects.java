/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.debug.SurfaceReality;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryTransitions;
import com.lidarhorror.client.horror.NegativeSpace;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EchoPlacement;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import com.lidarhorror.network.HorrorMessage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MemoryEffects {
    private static final Map<Integer, Effect> EFFECTS = new LinkedHashMap<Integer, Effect>();
    private static final Map<PointMemory, LinkedHashMap<Integer, Effect>> ARCHIVE = new WeakHashMap<PointMemory, LinkedHashMap<Integer, Effect>>();
    private static ArrayDeque<Frame> FRAMES = new ArrayDeque();
    private static final Map<ResourceKey<Level>, ArrayDeque<Frame>> HISTORY = new HashMap<ResourceKey<Level>, ArrayDeque<Frame>>();
    private static double scanStart;
    private static int scans;
    private static int rewriteIndex;
    private static long powerUntil;
    private static long darkUntil;
    private static long disarmedUntil;

    public static void dimension(ResourceKey<Level> key) {
        FRAMES = HISTORY.computeIfAbsent(key, k -> new ArrayDeque());
        scanStart = 0.0;
        scans = 0;
    }

    public static void clearDimensions() {
        HISTORY.clear();
        FRAMES = new ArrayDeque();
    }

    public static void forgetDimension(ResourceKey<Level> key) {
        HISTORY.remove(key);
    }

    public static boolean disarmed() {
        ClientLevel l = Minecraft.getInstance().level;
        return l != null && l.getGameTime() < disarmedUntil;
    }

    public static void disarmed(int ticks) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l != null) {
            disarmedUntil = ticks <= 0 ? 0L : l.getGameTime() + (long)ticks;
        }
    }

    public static boolean powerCut() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getGameTime() < powerUntil;
    }

    public static boolean forceDark() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getGameTime() < darkUntil;
    }

    public static void power(int ticks, boolean dark) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            powerUntil = level.getGameTime() + (long)ticks;
            if (dark) {
                darkUntil = powerUntil;
            }
        }
    }

    public static void darkness(int ticks) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            darkUntil = level.getGameTime() + (long)ticks;
        }
    }

    public static void scanStarted() {
        ++scans;
        scanStart = LidarClient.INSTANCE.memory().shutterSeconds();
        ArrayList<Integer> remove = new ArrayList<Integer>();
        for (Effect e : EFFECTS.values()) {
            if (e.pending) continue;
            int type = e.message.kind();
            if (type == 2 && !e.changed) {
                PointMemory memory = LidarClient.INSTANCE.memory();
                PointMemory.Mask broken = memory.selectWhere((x, y, z, c, s) -> s == e.message.id() && Math.floorMod(Double.hashCode(y), 11) != 0);
                MemoryTransitions.conceal(memory, broken, true);
                e.changed = true;
                continue;
            }
            if (type != 10 || scans <= e.scan + 2) continue;
            remove.add(e.message.id());
        }
        remove.forEach(id -> MemoryEffects.remove(id, true));
    }

    public static void scanCompleted() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        PointMemory m = LidarClient.INSTANCE.memory();
        double since = Math.max(0.0, Math.min(scanStart, m.shutterSeconds() - 3.0));
        int lo = 0;
        int hi = m.size();
        while (lo < hi) {
            int mid = lo + hi >>> 1;
            if (m.born(m.slotFromOldest(mid)) < since) {
                lo = mid + 1;
                continue;
            }
            hi = mid;
        }
        ArrayList<Sample> samples = new ArrayList<Sample>();
        Vec3 eye = mc.player.getEyePosition();
        int stride = Math.max(1, (m.size() - lo) / 12000);
        for (int i = lo; i < m.size(); i += stride) {
            int slot = m.slotFromOldest(i);
            if (m.source(slot) != 0 || (m.color(slot) & 0xFF) == 0) continue;
            samples.add(new Sample(m.x(slot) - eye.x, m.y(slot) - eye.y, m.z(slot) - eye.z, m.color(slot)));
        }
        if (!samples.isEmpty()) {
            FRAMES.addLast(new Frame(eye, mc.player.getYRot(), mc.player.getY() - eye.y, List.copyOf(samples)));
            while (FRAMES.size() > 8) {
                FRAMES.removeFirst();
            }
        }
    }

    public static void begin(HorrorMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || message.kind() == 13) {
            return;
        }
        if (message.kind() == 4) {
            MemoryEffects.eraseHead(message.id());
            return;
        }
        MemoryEffects.remove(message.id());
        Effect e = new Effect(message, mc.level.getGameTime() + (long)Math.max(20, message.duration()), scans);
        EFFECTS.put(message.id(), e);
        PointMemory m = LidarClient.INSTANCE.memory();
        int firstIndex = m.size();
        Vec3 center = new Vec3(message.x(), message.y(), message.z());
        m.sourceSeverity(message.id(), message.kind() == 5 || message.kind() == 9 || message.kind() == 14 ? 3 : 2);
        switch (message.kind()) {
            case 1: {
                MemoryEffects.afterPulse(message);
                break;
            }
            case 2: {
                MemoryEffects.line(message, 280);
                break;
            }
            case 3: {
                MemoryEffects.footprint(message, center);
                break;
            }
            case 4: {
                MemoryEffects.eraseHead(message.id());
                break;
            }
            case 5: {
                MemoryEffects.figure(message, center, false);
                break;
            }
            case 6: {
                NegativeSpace.begin(message.id(), message.x(), message.y(), message.z(), message.height());
                break;
            }
            case 7: {
                Vec3 forward;
                e.forward = forward = center.multiply(mc.player.position()).multiply(1.0, 0.0, 1.0).multiply();
                double floor = mc.player.getY();
                e.mask = m.selectWhere((x, y, z, c, s) -> {
                    double dx = x - center.x;
                    double dz = z - center.z;
                    double across = dx * forward.z - dz * forward.x;
                    double depth = dx * forward.x + dz * forward.z;
                    return s == 0 && Math.abs(across) < 1.35 + 0.09 * Math.sin(y * 7.0 + across * 3.0) && Math.abs(depth) < 0.4 && y > floor - 0.08 && y < floor + 2.75;
                });
                MemoryEffects.corridor(message, new Vec3(center.x, floor, center.z));
                break;
            }
            case 8: {
                MemoryEffects.copyFrame(message);
                break;
            }
            case 11: {
                MemoryEffects.turnHead(e, (int)message.yaw());
                break;
            }
            case 12: {
                e.mask = m.selectWhere((x, y, z, c, s) -> s == 0 && Math.abs(y - center.y) < 0.15 && Math.abs(x - center.x) < 1.15 + 0.12 * Math.sin(z * 5.0) && Math.abs(z - center.z) < 1.15 + 0.1 * Math.cos(x * 7.0));
                MemoryEffects.hole(message, center);
                break;
            }
            case 14: {
                for (Vec3 at : new Vec3[]{center, center.lambda$static$0(4.0, 0.0, 2.0), center.lambda$static$0(-4.0, 0.0, 2.0)}) {
                    int first = m.size();
                    MemoryEffects.figure(message, at, true);
                    MemoryTransitions.revealUnseen(message.id(), m.sourceSince(message.id(), first));
                }
                break;
            }
            case 16: {
                for (int i = 0; i < 8; ++i) {
                    double a = (double)i * Math.PI * 2.0 / 8.0;
                    m.addTagged(center.x + Math.cos(a) * 0.06, center.y + 0.015, center.z + Math.sin(a) * 0.06, 1987803903, m.shutterSeconds(), message.id());
                }
                break;
            }
        }
        if (message.kind() == 14) {
            return;
        }
        if (MemoryEffects.offscreen(message.kind())) {
            if (e.mask != null) {
                e.pending = true;
                PointMemory.Mask synthetic = m.sourceSince(message.id(), firstIndex);
                m.alpha(synthetic, 0);
                AABB area = MemoryTransitions.bounds(m, e.mask);
                AABB added = MemoryTransitions.bounds(m, synthetic);
                if (area == null) {
                    area = added;
                } else if (added != null) {
                    area = area.clip(added);
                }
                MemoryTransitions.whenUnseen(message.id(), area, () -> {
                    if (EFFECTS.get(message.id()) != e) {
                        return;
                    }
                    e.pending = false;
                    m.alpha(e.mask, 0);
                    m.restore(synthetic);
                });
            } else if (message.kind() == 8 || message.kind() == 14) {
                MemoryTransitions.revealUnseen(message.id(), firstIndex, false);
            } else {
                e.pending = true;
                PointMemory.Mask synthetic = m.sourceSince(message.id(), firstIndex);
                m.alpha(synthetic, 0);
                MemoryTransitions.whenUnseen(message.id(), MemoryTransitions.bounds(m, synthetic), () -> {
                    if (EFFECTS.get(message.id()) != e) {
                        return;
                    }
                    e.pending = false;
                    m.restore(synthetic);
                });
            }
        } else {
            if (e.mask != null) {
                MemoryTransitions.conceal(m, e.mask, true, message.id());
            }
            MemoryTransitions.revealSource(message.id(), firstIndex);
        }
    }

    private static boolean offscreen(int kind) {
        return Set.of(Integer.valueOf(2), Integer.valueOf(3), Integer.valueOf(5), Integer.valueOf(7), Integer.valueOf(8), Integer.valueOf(12), Integer.valueOf(14)).contains(kind);
    }

    public static Capture rewrite(Vec3 eye, double x, double y, double z, int color) {
        Minecraft mc = Minecraft.getInstance();
        int checked = 0;
        for (Effect e : EFFECTS.values()) {
            if (!MemoryEffects.probesOpening(e, x, y, z)) continue;
            if (mc.level.getGameTime() < e.until - (long)e.message.duration() + 60L) {
                return new Capture(x, y, z, color & 0xFFFFFF00, e.message.id());
            }
            checked = e.message.id();
            break;
        }
        if (checked != 0) {
            MemoryEffects.remove(checked, true);
        }
        for (Effect e : EFFECTS.values()) {
            double dz;
            double sin;
            double distance;
            int type;
            if (e.pending || (type = e.message.kind()) != 10 || scans <= e.scan || scans > e.scan + 2 || FRAMES.isEmpty() || !((distance = Math.hypot(x - eye.x, z - eye.z)) > 3.0) || !(Math.abs((y - eye.y) / distance) < 0.12)) continue;
            Frame old = FRAMES.getFirst();
            Sample sample = old.samples.get(Math.floorMod(rewriteIndex++, old.samples.size()));
            double angle = Math.toRadians(mc.player.getYRot() - old.yaw);
            double cos = Math.cos(angle);
            double dx = sample.x * cos - sample.z * (sin = Math.sin(angle));
            double oldDistance = Math.hypot(dx, dz = sample.x * sin + sample.z * cos);
            if (oldDistance < 0.05) {
                dx = (x - eye.x) / distance * 3.5;
                dz = (z - eye.z) / distance * 3.5;
            } else if (oldDistance < 3.5) {
                double factor = 3.5 / oldDistance;
                dx *= factor;
                dz *= factor;
            }
            return new Capture(eye.x + dx, eye.y + (y - eye.y) / distance * Math.hypot(dx, dz), eye.z + dz, sample.color, e.message.id());
        }
        return new Capture(x, y, z, color, 0);
    }

    private static boolean probesOpening(Effect effect, double x, double y, double z) {
        if (effect.pending) {
            return false;
        }
        int kind = effect.message.kind();
        double dx = x - effect.message.x();
        double dy = y - effect.message.y();
        double dz = z - effect.message.z();
        if (kind == 12) {
            return Math.abs(dx) < 1.3 && Math.abs(dz) < 1.3 && Math.abs(dy) < 0.2;
        }
        if (kind == 7 && effect.forward != null) {
            return Math.abs(dx * effect.forward.x + dz * effect.forward.z) < 0.4 && Math.abs(dx * effect.forward.z - dz * effect.forward.x) < 1.45 && dy > -0.2 && dy < 2.8;
        }
        return false;
    }

    public static void capture(PointMemory memory, Vec3 eye, double x, double y, double z, int color, double born) {
        if (EFFECTS.isEmpty()) {
            memory.addCaptured(x, y, z, color, born);
            HitAftermath.refreshed(memory, x, y, z);
            NegativeSpace.refreshed(memory, x, y, z);
            return;
        }
        Capture c = MemoryEffects.rewrite(eye, x, y, z, color);
        memory.addTagged(c.x, c.y, c.z, c.color, born, c.source);
        if (c.source == 0) {
            HitAftermath.refreshed(memory, c.x, c.y, c.z);
            NegativeSpace.refreshed(memory, c.x, c.y, c.z);
        }
    }

    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        ArrayList<Integer> done = new ArrayList<Integer>();
        for (Effect e : EFFECTS.values()) {
            if (level.getGameTime() < e.until) continue;
            done.add(e.message.id());
        }
        done.forEach(MemoryEffects::remove);
    }

    public static void remove(int source) {
        MemoryEffects.remove(source, false);
    }

    private static void remove(int source, boolean checkedByScan) {
        Effect e = EFFECTS.remove(source);
        if (e == null) {
            return;
        }
        PointMemory m = LidarClient.INSTANCE.memory();
        if (e.mask == null) {
            e.mask = NegativeSpace.mask(source);
        }
        MemoryTransitions.cancelSource(source);
        NegativeSpace.remove(source, false);
        if (e.message.kind() == 17) {
            checkedByScan = true;
        }
        if (e.message.kind() == 12 || e.message.kind() == 10) {
            checkedByScan = false;
        }
        if (e.message.kind() != 6) {
            MemoryTransitions.restore(m, e.mask, checkedByScan, source);
        }
        PointMemory.Mask synthetic = m.selectWhere((x, y, z, c, s) -> s == source, true);
        if (e.message.kind() == 10) {
            MemoryTransitions.concealFine(m, synthetic, source);
        } else {
            MemoryTransitions.conceal(m, synthetic, checkedByScan, source);
        }
        if (e.mask != null || !e.moved.isEmpty()) {
            LinkedHashMap archive = ARCHIVE.computeIfAbsent(m, k -> new LinkedHashMap());
            archive.put(source, e);
            while (archive.size() > 64) {
                archive.remove(archive.keySet().iterator().next());
            }
        }
        if (!e.moved.isEmpty()) {
            AABB area = new AABB(e.moved.get((int)0).x, e.moved.get((int)0).y, e.moved.get((int)0).z, e.moved.get((int)0).x, e.moved.get((int)0).y, e.moved.get((int)0).z);
            for (Moved point : e.moved) {
                area = area.clip(new AABB(point.x, point.y, point.z, point.x, point.y, point.z));
            }
            MemoryTransitions.whenUnseen(area, () -> {
                for (Moved old : e.moved) {
                    if (m.generation() != old.generation || !m.isStoredSlot(old.slot) || m.pageSerial(old.slot) != old.page || m.born(old.slot) != old.born) continue;
                    m.position(old.slot, old.x, old.y, old.z);
                }
            });
        }
    }

    public static void clear(boolean history) {
        for (int source : new ArrayList<Integer>(EFFECTS.keySet())) {
            MemoryEffects.remove(source);
        }
        if (!history) {
            disarmedUntil = 0L;
            darkUntil = 0L;
            powerUntil = 0L;
        }
        if (history) {
            FRAMES.clear();
            scans = 0;
            scanStart = 0.0;
            ARCHIVE.remove(LidarClient.INSTANCE.memory());
        }
    }

    public static Set<Integer> debugSources(DebugView view) {
        PointMemory m = LidarClient.INSTANCE.memory();
        LinkedHashSet<Integer> result = new LinkedHashSet<Integer>();
        LinkedHashMap<Integer, Effect> effects = new LinkedHashMap<Integer, Effect>(ARCHIVE.getOrDefault(m, new LinkedHashMap()));
        effects.putAll(EFFECTS);
        block0: for (Map.Entry entry : effects.entrySet()) {
            PointMemory.Mask mask;
            Effect e = (Effect)entry.getValue();
            if (e.pending) continue;
            PointMemory.Mask mask2 = mask = e.mask == null ? NegativeSpace.mask((Integer)entry.getKey()) : e.mask;
            if (mask == null) continue;
            int slot = mask.slots().nextSetBit(0);
            while (slot >= 0) {
                if (m.valid(mask, slot) && (m.color(slot) & 0xFF) == 0 && view.contains(m.x(slot), m.y(slot), m.z(slot))) {
                    result.add((Integer)entry.getKey());
                    continue block0;
                }
                slot = mask.slots().nextSetBit(slot + 1);
            }
        }
        result.addAll(HitAftermath.debugSources(view));
        return result;
    }

    public static void archiveLoss(PointMemory bank, int source, PointMemory.Mask mask) {
        if (bank == null || mask == null || mask.generation() != bank.generation()) {
            return;
        }
        bank.sourceSeverity(source, 2);
        Effect effect = new Effect(new HorrorMessage(8, source, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 1.0f), 0L, 0);
        effect.mask = mask;
        LinkedHashMap archive = ARCHIVE.computeIfAbsent(bank, k -> new LinkedHashMap());
        archive.put(source, effect);
        while (archive.size() > 64) {
            archive.remove(archive.keySet().iterator().next());
        }
    }

    public static void forgetLoss(PointMemory bank, int source) {
        LinkedHashMap<Integer, Effect> archive = ARCHIVE.get(bank);
        if (archive != null) {
            archive.remove(source);
        }
    }

    public static int debugRepair(int source, SurfaceReality reality) {
        PointMemory m = LidarClient.INSTANCE.memory();
        Effect e = EFFECTS.remove(source);
        LinkedHashMap<Integer, Effect> archive = ARCHIVE.get(m);
        if (e == null && archive != null) {
            e = (Effect)archive.remove(source);
        } else if (archive != null) {
            archive.remove(source);
        }
        MemoryTransitions.cancelSource(source);
        PointMemory.Mask negative = NegativeSpace.mask(source);
        NegativeSpace.remove(source, true);
        if (e == null && negative == null) {
            return 0;
        }
        PointMemory.Mask mask = e == null ? negative : (e.mask == null ? negative : e.mask);
        int restored = 0;
        MemoryTransitions.cancelMask(m, mask);
        if (mask != null) {
            int slot = mask.slots().nextSetBit(0);
            while (slot >= 0) {
                if (m.valid(mask, slot) && m.source(slot) == 0) {
                    boolean valid = reality.valid(m.x(slot), m.y(slot), m.z(slot));
                    m.color(slot, m.color(slot) & 0xFFFFFF00 | (valid ? 255 : 0));
                    if (valid) {
                        ++restored;
                    }
                }
                slot = mask.slots().nextSetBit(slot + 1);
            }
        }
        if (e != null) {
            for (Moved old : e.moved) {
                if (m.generation() != old.generation || !m.isStoredSlot(old.slot) || m.pageSerial(old.slot) != old.page || m.born(old.slot) != old.born) continue;
                m.position(old.slot, old.x, old.y, old.z);
            }
        }
        return restored;
    }

    private static void line(HorrorMessage message, int count) {
        PointMemory m = LidarClient.INSTANCE.memory();
        Random random = new Random(message.seed());
        for (int i = 0; i < count; ++i) {
            double y = message.y() + (count < 10 ? random.nextDouble() : (double)i / (double)count) * 2.5;
            m.addTagged(message.x(), y, message.z(), -16776961, m.shutterSeconds(), message.id());
        }
    }

    private static void afterPulse(HorrorMessage message) {
        Minecraft mc = Minecraft.getInstance();
        PointMemory m = LidarClient.INSTANCE.memory();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        Random random = new Random(message.seed());
        for (int i = 0; i < 1600; ++i) {
            double angle = Math.toRadians((double)(message.seed() % 2L == 0L ? 1 : -1) * (38.0 + random.nextDouble() * 20.0));
            Vec3 side = new Vec3(look.x * Math.cos(angle) - look.z * Math.sin(angle), -0.15 - random.nextDouble() * 0.4, look.x * Math.sin(angle) + look.z * Math.cos(angle)).multiply();
            BlockHitResult hit = mc.level.lambda$isBlockInLine$0(new ClipContext(eye, eye.reverse(side.lambda$static$1(20.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)mc.player));
            if (hit.getType() == HitResult.Type.MISS) continue;
            Vec3 p = hit.getLocation();
            m.addTagged(p.x, p.y, p.z, -522133249, m.shutterSeconds(), message.id());
        }
    }

    private static boolean silhouette(double dx, double dy, double dz, float yaw) {
        double a = Math.toRadians(yaw);
        double x = dx * Math.cos(a) + dz * Math.sin(a);
        double z = -dx * Math.sin(a) + dz * Math.cos(a);
        if (Math.abs(z) > 0.8) {
            return false;
        }
        return x * x + (dy - 2.7) * (dy - 2.7) < 0.16 || Math.abs(x) < 0.34 && dy > 0.8 && dy < 2.5 || Math.abs(Math.abs(x) - 0.48) < 0.12 && dy > 1.0 && dy < 2.35 || Math.abs(Math.abs(x) - 0.18) < 0.12 && dy > 0.0 && dy < 1.0;
    }

    private static void corridor(HorrorMessage message, Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        PointMemory m = LidarClient.INSTANCE.memory();
        Frame frame = MemoryEffects.scene();
        if (frame == null) {
            return;
        }
        Vec3 forward = at.multiply(mc.player.position()).multiply(1.0, 0.0, 1.0).multiply();
        Vec3 right = new Vec3(forward.z, 0.0, -forward.x);
        double a = Math.toRadians(frame.yaw);
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        for (Sample p : frame.samples) {
            double across = p.x * cos + p.z * sin;
            double depth = -p.x * sin + p.z * cos;
            double up = p.y - frame.floor;
            if (Math.abs(across) > 2.2 || depth < 0.5 || depth > 11.0 || up < -0.2 || up > 3.1) continue;
            Vec3 result = at.reverse(right.lambda$static$1(across * 0.72)).reverse(forward.lambda$static$1(depth - 0.45)).lambda$static$0(0.0, up, 0.0);
            m.addTagged(result.x, result.y, result.z, p.color, m.shutterSeconds(), message.id());
        }
    }

    private static void hole(HorrorMessage message, Vec3 at) {
        PointMemory m = LidarClient.INSTANCE.memory();
        Frame frame = MemoryEffects.scene();
        if (frame == null) {
            return;
        }
        double a = Math.toRadians(frame.yaw);
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        for (Sample p : frame.samples) {
            double x = p.x * cos + p.z * sin;
            double z = -p.x * sin + p.z * cos;
            double y = p.y - frame.floor;
            if (Math.abs(x) > 2.0 || z < 0.5 || z > 6.0 || y < -0.15 || y > 3.1) continue;
            m.addTagged(at.x + x * 0.58, at.y - 0.08 - (z - 0.5) * 0.5, at.z + (y - 1.5) * 0.72, p.color, m.shutterSeconds(), message.id());
        }
    }

    private static void copyFrame(HorrorMessage message) {
        PointMemory m = LidarClient.INSTANCE.memory();
        int size = m.size();
        int step = Math.max(1, size / 22000);
        Vec3 here = Minecraft.getInstance().player.position();
        double dx = 1.6 + (double)(message.seed() & 3L) * 0.18;
        double dz = 1.2;
        for (int i = 0; i < size; i += step) {
            int at = m.slotFromOldest(i);
            if (m.source(at) != 0 || (m.color(at) & 0xFF) <= 0 || !(Math.abs(m.x(at) - here.x) < 18.0) || !(Math.abs(m.z(at) - here.z) < 18.0)) continue;
            m.addTagged(m.x(at) + dx, m.y(at), m.z(at) + dz, m.color(at), m.shutterSeconds(), message.id());
        }
    }

    private static Frame scene() {
        if (FRAMES.isEmpty()) {
            MemoryEffects.scanCompleted();
        }
        Frame best = null;
        double score = -1.0;
        for (Frame frame : FRAMES) {
            double a = Math.toRadians(frame.yaw);
            double sin = Math.sin(a);
            double cos = Math.cos(a);
            double min = Double.POSITIVE_INFINITY;
            double max = -1.7976931348623157E308;
            int count = 0;
            for (Sample p : frame.samples) {
                double x = p.x * cos + p.z * sin;
                double z = -p.x * sin + p.z * cos;
                if (!(Math.abs(x) < 2.2) || !(z > 0.5) || !(z < 12.0)) continue;
                min = Math.min(min, z);
                max = Math.max(max, z);
                ++count;
            }
            double value = (double)count * Math.max(0.0, max - min);
            if (!(value > score)) continue;
            score = value;
            best = frame;
        }
        return best;
    }

    private static void footprint(HorrorMessage message, Vec3 center) {
        Minecraft mc = Minecraft.getInstance();
        PointMemory memory = LidarClient.INSTANCE.memory();
        BlockHitResult hit = mc.level.lambda$isBlockInLine$0(new ClipContext(center.lambda$static$0(0.0, 0.6, 0.0), center.lambda$static$0(0.0, -3.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)mc.player));
        if (hit.getType() == HitResult.Type.MISS) {
            return;
        }
        double floor = hit.getLocation().y + 0.006;
        Random random = new Random(message.seed());
        double angle = Math.toRadians(message.yaw());
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        int written = 0;
        for (int i = 0; i < 12000 && written < 650; ++i) {
            double z;
            double x = (random.nextDouble() - 0.5) * 0.24;
            boolean sole = x * x / 0.0031360000000000003 + ((z = (random.nextDouble() - 0.5) * 0.72) - 0.15) * (z - 0.15) / 0.0081 < 1.0 || Math.abs(x) < 0.04 && z > -0.13 && z < 0.18 || x * x / 0.007568999999999999 + (z + 0.1) * (z + 0.1) / 0.010000000000000002 < 1.0;
            for (int toe = 0; toe < 5; ++toe) {
                double tx = (double)(toe - 2) * 0.037;
                sole |= (x - tx) * (x - tx) / 1.69E-4 + (z + 0.24 + (double)Math.abs(toe - 2) * 0.009) * (z + 0.24 + (double)Math.abs(toe - 2) * 0.009) / 0.004096 < 1.0;
            }
            if (!sole) continue;
            memory.addTagged(center.x + x * cos - z * sin, floor, center.z + x * sin + z * cos, -16776961, memory.shutterSeconds(), message.id());
            ++written;
        }
    }

    public static void eraseBlocks(int source, List<BlockPos> blocks, int duration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || blocks.isEmpty()) {
            return;
        }
        MemoryEffects.remove(source);
        BlockPos at = blocks.get(0);
        HorrorMessage msg = new HorrorMessage(8, source, 15, at.setX(), at.getY(), at.getZ(), 0.0f, 1.0f, duration, 0L, 1.0f);
        Effect effect = new Effect(msg, mc.level.getGameTime() + (long)duration, scans);
        PointMemory memory = LidarClient.INSTANCE.memory();
        HashSet<BlockPos> removed = new HashSet<BlockPos>(blocks);
        ArrayList<ErasedRegion> regions = new ArrayList<ErasedRegion>();
        for (BlockPos block : blocks) {
            int protectedFaces = 0;
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = block.lambda$offsetCodec$3(direction);
                if (removed.contains(neighbor) || !mc.level.getBlockState(neighbor).isSolidRender((BlockGetter)mc.level, neighbor)) continue;
                protectedFaces |= 1 << direction.ordinal();
            }
            regions.add(new ErasedRegion(block, protectedFaces));
        }
        effect.mask = memory.selectWhere((x, y, z, c, s) -> {
            if (s != 0) {
                return false;
            }
            for (ErasedRegion region : regions) {
                if (!region.contains(x, y, z)) continue;
                return true;
            }
            return false;
        });
        EFFECTS.put(source, effect);
        MemoryTransitions.conceal(memory, effect.mask, false, source);
    }

    public static void blindSector(int source, int duration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        MemoryEffects.remove(source, true);
        PointMemory memory = LidarClient.INSTANCE.memory();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 f = mc.player.getLookAngle();
        double a = Math.toRadians(mc.player.getYRot());
        Vec3 right = new Vec3(Math.cos(a), 0.0, Math.sin(a));
        HorrorMessage message = new HorrorMessage(8, source, 17, eye.x, eye.y, eye.z, 0.0f, 1.0f, duration, 0L, 1.0f);
        Effect effect = new Effect(message, mc.level.getGameTime() + (long)duration, scans);
        effect.mask = memory.selectWhere((x, y, z, c, id) -> {
            Vec3 d = new Vec3(x - eye.x, y - eye.y, z - eye.z);
            double depth = d.lambda$static$0(f);
            return depth > 1.0 && Math.abs(d.lambda$static$0(right)) < depth * 0.19;
        });
        EFFECTS.put(source, effect);
        MemoryTransitions.fade(memory, effect.mask, 0, 12);
    }

    private static void figure(HorrorMessage message, Vec3 at, boolean localFloor) {
        float height = Math.max(1.9f, Math.min(4.65f, message.height()));
        if (localFloor) {
            AnomalyPlacement.Spot spot = EchoPlacement.find((Level)Minecraft.getInstance().level, at.lambda$static$0(0.0, 2.0, 0.0));
            if (spot == null) {
                return;
            }
            at = spot.feet();
            height = spot.height();
        }
        boolean reference = LidarClient.INSTANCE.upgrades().perception() == 3;
        AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(ManifestationForm.FIGURE, 4.65, message.seed(), 0.0f, reference);
        PointMemory m = LidarClient.INSTANCE.memory();
        Random random = new Random(message.seed());
        double angle = Math.toRadians(message.yaw());
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        int count = 0;
        for (int i = 0; i < 50000 && count < 2200; ++i) {
            AnomalyGeometry.Point p = mesh.sample(random);
            double y = p.y() + (double)height - 4.65;
            if (y < 0.0 || y > (double)height) continue;
            int color = reference ? AnomalyFaceColors.sample(mesh.face(), p, -16776961) : -16776961;
            m.addTagged(at.x + p.x() * cos - p.z() * sin, at.y + y, at.z + p.x() * sin + p.z() * cos, color, m.shutterSeconds(), message.id());
            ++count;
        }
    }

    private static void turnHead(Effect effect, int target) {
        double fz;
        Manifestation form = HorrorClient.INSTANCE.remembered(target);
        if (form == null) {
            return;
        }
        AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0f, LidarClient.INSTANCE.upgrades().perception() == 3);
        if (mesh.face() == null) {
            return;
        }
        double yaw = Math.toRadians(form.yaw());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        AnomalyGeometry.Point center = mesh.face().center();
        double cx = form.x() + center.x() * cos - center.z() * sin;
        double cy = form.y() + form.modelOffsetY() + center.y();
        double cz = form.z() + center.x() * sin + center.z() * cos;
        Vec3 look = Minecraft.getInstance().player.position().lambda$static$1(cx, cy, cz);
        AnomalyGeometry.Point gaze = mesh.eyes();
        double fx = (gaze.x() - center.x()) * cos - (gaze.z() - center.z()) * sin;
        double angle = Math.atan2(fx * look.z - (fz = (gaze.x() - center.x()) * sin + (gaze.z() - center.z()) * cos) * look.x, fx * look.x + fz * look.z);
        if (Math.abs(angle) < 0.65) {
            angle = (effect.message.seed() & 1L) == 0L ? 1.1 : -1.1;
        }
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        PointMemory m = LidarClient.INSTANCE.memory();
        PointMemory.Mask mask = MemoryEffects.headMask(target, form, mesh);
        MemoryTransitions.whenUnseen(MemoryTransitions.bounds(m, mask), () -> {
            if (EFFECTS.get(effect.message.id()) != effect) {
                return;
            }
            int slot = mask.slots().nextSetBit(0);
            while (slot >= 0) {
                if (m.valid(mask, slot)) {
                    double x = m.x(slot);
                    double y = m.y(slot);
                    double z = m.z(slot);
                    effect.moved.add(new Moved(slot, m.generation(), m.pageSerial(slot), m.born(slot), x, y, z));
                    m.position(slot, cx + (x - cx) * c - (z - cz) * s, y, cz + (x - cx) * s + (z - cz) * c);
                }
                slot = mask.slots().nextSetBit(slot + 1);
            }
        });
    }

    private static PointMemory.Mask headMask(int source, Manifestation form, AnomalyGeometry.Mesh mesh) {
        double a = Math.toRadians(form.yaw());
        double c = Math.cos(a);
        double s = Math.sin(a);
        return LidarClient.INSTANCE.memory().selectWhere((x, y, z, color, id) -> {
            if (id != source) {
                return false;
            }
            double dx = x - form.x();
            double dz = z - form.z();
            AnomalyGeometry.Point p = mesh.face().normalized(new AnomalyGeometry.Point(dx * c + dz * s, y - form.y() - form.modelOffsetY(), -dx * s + dz * c));
            return Math.abs(p.x()) < 1.6 && Math.abs(p.z()) < 1.75 && p.y() > -1.55 && p.y() < 1.65;
        });
    }

    private static void eraseHead(int source) {
        Manifestation form = HorrorClient.INSTANCE.remembered(source);
        if (form == null) {
            return;
        }
        AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0f, LidarClient.INSTANCE.upgrades().perception() == 3);
        if (mesh.face() != null) {
            MemoryTransitions.conceal(LidarClient.INSTANCE.memory(), MemoryEffects.headMask(source, form, mesh), false);
        }
    }

    private static final class Effect {
        final HorrorMessage message;
        final long until;
        final int scan;
        PointMemory.Mask mask;
        final List<Moved> moved = new ArrayList<Moved>();
        boolean changed;
        boolean pending;
        Vec3 forward;

        Effect(HorrorMessage m, long until, int scan) {
            this.message = m;
            this.until = until;
            this.scan = scan;
        }
    }

    private record Sample(double x, double y, double z, int color) {
    }

    private record Frame(Vec3 eye, float yaw, double floor, List<Sample> samples) {
    }

    public record Capture(double x, double y, double z, int color, int source) {
    }

    private record Moved(int slot, long generation, long page, double born, double x, double y, double z) {
    }

    private record ErasedRegion(BlockPos pos, int protectedFaces) {
        boolean contains(double x, double y, double z) {
            double dx = x - (double)this.pos.setX();
            double dy = y - (double)this.pos.getY();
            double dz = z - (double)this.pos.getZ();
            if (dx < -0.002 || dx > 1.002 || dy < -0.002 || dy > 1.002 || dz < -0.002 || dz > 1.002) {
                return false;
            }
            return !((this.protectedFaces & 1) != 0 && Math.abs(dy) < 0.002 || (this.protectedFaces & 2) != 0 && Math.abs(dy - 1.0) < 0.002 || (this.protectedFaces & 4) != 0 && Math.abs(dz) < 0.002 || (this.protectedFaces & 8) != 0 && Math.abs(dz - 1.0) < 0.002 || (this.protectedFaces & 0x10) != 0 && Math.abs(dx) < 0.002) && ((this.protectedFaces & 0x20) == 0 || !(Math.abs(dx - 1.0) < 0.002));
        }
    }
}

