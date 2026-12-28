/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.config.LidarConfig;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MemoryTransitions {
    private static final List<Pending> WAITING = new ArrayList<Pending>();
    private static final List<Fade> FADES = new ArrayList<Fade>();
    private static final List<Runnable> COLOR_TICKS = new ArrayList<Runnable>();

    public static boolean inView(AABB box) {
        double range;
        double dz;
        double dy;
        Minecraft mc = Minecraft.getInstance();
        if (box == null || mc.player == null || mc.level == null) {
            return false;
        }
        Vec3 eye = mc.player.getEyePosition();
        Vec3 f = mc.player.getLookAngle();
        double yaw = Math.toRadians(mc.player.getYRot());
        double dx = Math.max(0.0, Math.max(box.minX - eye.x, eye.x - box.maxX));
        if (dx * dx + (dy = Math.max(0.0, Math.max(box.minY - eye.y, eye.y - box.maxY))) * dy + (dz = Math.max(0.0, Math.max(box.minZ - eye.z, eye.z - box.maxZ))) * dz > (range = (Double)LidarConfig.VISIBLE_DISTANCE.get() + 1.0) * range) {
            return false;
        }
        Vec3 r = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        Vec3 up = f.z(r).multiply();
        double vertical = Math.tan(Math.toRadians(Math.min(170.0, (double)((Integer)mc.options.fov().lambda$createButton$7()).intValue() * 1.2 + 15.0)) * 0.5);
        double horizontal = vertical * (double)mc.lambda$clearResourcePacksOnError$4().width / Math.max(1.0, (double)mc.lambda$clearResourcePacksOnError$4().height);
        Vec3 center = box.getCenter().multiply(eye);
        double x = box.clip() * 0.5 + 0.06;
        double y = box.getYsize() * 0.5 + 0.06;
        double z = box.getZsize() * 0.5 + 0.06;
        for (Vec3 plane : new Vec3[]{f, f.lambda$static$1(horizontal).reverse(r), f.lambda$static$1(horizontal).multiply(r), f.lambda$static$1(vertical).reverse(up), f.lambda$static$1(vertical).multiply(up)}) {
            if (!(center.lambda$static$0(plane) + Math.abs(plane.x) * x + Math.abs(plane.y) * y + Math.abs(plane.z) * z < 0.0)) continue;
            return false;
        }
        return true;
    }

    public static AABB bounds(PointMemory memory, PointMemory.Mask mask) {
        AABB area = null;
        if (mask == null) {
            return null;
        }
        int slot = mask.slots().nextSetBit(0);
        while (slot >= 0) {
            if (memory.valid(mask, slot)) {
                AABB p = new AABB(memory.x(slot), memory.y(slot), memory.z(slot), memory.x(slot), memory.y(slot), memory.z(slot));
                area = area == null ? p : area.clip(p);
            }
            slot = mask.slots().nextSetBit(slot + 1);
        }
        return area == null ? null : area.inflate(0.08);
    }

    public static void whenUnseen(AABB area, Runnable change) {
        MemoryTransitions.whenUnseen(0, area, change);
    }

    public static void whenUnseen(int source, AABB area, Runnable change) {
        if (!MemoryTransitions.inView(area)) {
            change.run();
        } else {
            WAITING.add(new Pending(source, area, change));
        }
    }

    public static void cancelSource(int source) {
        WAITING.removeIf(p -> p.source == source);
        PointMemory m = LidarClient.INSTANCE.memory();
        MemoryTransitions.cancelFade(m, m.selectWhere((x, y, z, c, s) -> s == source, true));
    }

    public static void cancelMask(PointMemory memory, PointMemory.Mask mask) {
        MemoryTransitions.cancelFade(memory, mask);
    }

    public static void revealUnseen(int source, int firstIndex, boolean together) {
        PointMemory m = LidarClient.INSTANCE.memory();
        PointMemory.Mask mask = m.sourceSince(source, firstIndex);
        m.alpha(mask, 0);
        for (PointMemory.Mask part : together ? List.of(mask) : MemoryTransitions.regions(m, mask)) {
            MemoryTransitions.whenUnseen(source, MemoryTransitions.bounds(m, part), () -> m.restore(part));
        }
    }

    public static void revealUnseen(int source, PointMemory.Mask mask) {
        PointMemory m = LidarClient.INSTANCE.memory();
        m.alpha(mask, 0);
        MemoryTransitions.whenUnseen(source, MemoryTransitions.bounds(m, mask), () -> m.restore(mask));
    }

    private static List<PointMemory.Mask> regions(PointMemory memory, PointMemory.Mask mask) {
        return MemoryTransitions.regions(memory, mask, 4);
    }

    private static List<PointMemory.Mask> regions(PointMemory memory, PointMemory.Mask mask, int size) {
        HashMap<String, BitSet> groups = new HashMap<String, BitSet>();
        if (mask == null) {
            return List.of();
        }
        int slot = mask.slots().nextSetBit(0);
        while (slot >= 0) {
            if (memory.valid(mask, slot)) {
                String cell = (int)Math.floor(memory.x(slot) / (double)size) + ":" + (int)Math.floor(memory.y(slot) / (double)size) + ":" + (int)Math.floor(memory.z(slot) / (double)size);
                groups.computeIfAbsent(cell, k -> new BitSet()).set(slot);
            }
            slot = mask.slots().nextSetBit(slot + 1);
        }
        ArrayList<PointMemory.Mask> list = new ArrayList<PointMemory.Mask>();
        for (BitSet bits : groups.values()) {
            list.add(new PointMemory.Mask(mask.generation(), mask.pages(), bits));
        }
        return list;
    }

    public static void revealSource(int source) {
        MemoryTransitions.revealSource(source, 0);
    }

    public static void revealSource(int source, int firstIndex) {
        PointMemory memory = LidarClient.INSTANCE.memory();
        PointMemory.Mask mask = memory.sourceSince(source, firstIndex);
        for (PointMemory.Mask part : MemoryTransitions.regions(memory, mask)) {
            if (!MemoryTransitions.inView(MemoryTransitions.bounds(memory, part))) continue;
            memory.alpha(part, 0);
            FADES.add(new Fade(memory, part, 0, 255, 45));
        }
    }

    public static void hideSource(int source) {
        PointMemory memory = LidarClient.INSTANCE.memory();
        MemoryTransitions.conceal(memory, memory.selectWhere((x, y, z, c, s) -> s == source, true), false);
    }

    public static void concealFine(PointMemory memory, PointMemory.Mask mask, int source) {
        MemoryTransitions.cancelFade(memory, mask);
        for (PointMemory.Mask part : MemoryTransitions.regions(memory, mask, 2)) {
            MemoryTransitions.whenUnseen(source, MemoryTransitions.bounds(memory, part), () -> memory.alpha(part, 0));
        }
    }

    public static void conceal(PointMemory memory, PointMemory.Mask mask, boolean gradual) {
        MemoryTransitions.conceal(memory, mask, gradual, 0);
    }

    public static void conceal(PointMemory memory, PointMemory.Mask mask, boolean gradual, int source) {
        MemoryTransitions.cancelFade(memory, mask);
        for (PointMemory.Mask part : MemoryTransitions.regions(memory, mask)) {
            AABB area = MemoryTransitions.bounds(memory, part);
            if (gradual && MemoryTransitions.inView(area)) {
                FADES.add(new Fade(memory, part, MemoryTransitions.opacity(memory, part), 0, 40));
                continue;
            }
            MemoryTransitions.whenUnseen(source, area, () -> memory.alpha(part, 0));
        }
    }

    public static void restore(PointMemory memory, PointMemory.Mask mask, boolean gradual) {
        MemoryTransitions.restore(memory, mask, gradual, 0);
    }

    public static void restore(PointMemory memory, PointMemory.Mask mask, boolean gradual, int source) {
        MemoryTransitions.cancelFade(memory, mask);
        for (PointMemory.Mask part : MemoryTransitions.regions(memory, mask)) {
            if (gradual && MemoryTransitions.inView(MemoryTransitions.bounds(memory, part))) {
                FADES.add(new Fade(memory, part, MemoryTransitions.opacity(memory, part), 255, 40));
                continue;
            }
            MemoryTransitions.whenUnseen(source, MemoryTransitions.bounds(memory, part), () -> memory.restore(part));
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        Iterator<Fade> it = FADES.iterator();
        while (it.hasNext()) {
            Fade fade = it.next();
            fade.apply(Math.min(1.0f, (float)(++fade.age) / (float)fade.duration));
            if (fade.age < fade.duration) continue;
            it.remove();
        }
        ArrayList<Pending> ready = new ArrayList<Pending>();
        Iterator<Pending> it2 = WAITING.iterator();
        while (it2.hasNext()) {
            Pending item = it2.next();
            if (MemoryTransitions.inView(item.area)) continue;
            ready.add(item);
            it2.remove();
        }
        ready.forEach(p -> p.action.run());
        for (Runnable task : new ArrayList<Runnable>(COLOR_TICKS)) {
            task.run();
        }
    }

    public static void settle() {
        for (Fade fade : FADES) {
            fade.apply(1.0f);
        }
        FADES.clear();
        ArrayList<Pending> pending = new ArrayList<Pending>(WAITING);
        WAITING.clear();
        pending.forEach(p -> p.action.run());
        for (int i = 0; i < 100 && !COLOR_TICKS.isEmpty(); ++i) {
            for (Runnable task : new ArrayList<Runnable>(COLOR_TICKS)) {
                task.run();
            }
        }
    }

    public static int pending() {
        return WAITING.size() + FADES.size();
    }

    public static void fade(PointMemory memory, PointMemory.Mask mask, int target, int duration) {
        MemoryTransitions.cancelFade(memory, mask);
        for (PointMemory.Mask part : MemoryTransitions.regions(memory, mask)) {
            int first = part.slots().nextSetBit(0);
            int from = first < 0 ? 255 : memory.color(first) & 0xFF;
            FADES.add(new Fade(memory, part, from, target, duration));
        }
    }

    private static void cancelFade(PointMemory m, PointMemory.Mask mask) {
        if (mask == null) {
            return;
        }
        Iterator<Fade> it = FADES.iterator();
        while (it.hasNext()) {
            Fade f = it.next();
            if (f.memory != m || f.mask.generation() != mask.generation() || !f.mask.slots().intersects(mask.slots())) continue;
            BitSet remaining = (BitSet)f.mask.slots().clone();
            remaining.andNot(mask.slots());
            if (remaining.isEmpty()) {
                it.remove();
                continue;
            }
            f.mask = new PointMemory.Mask(f.mask.generation(), f.mask.pages(), remaining);
        }
    }

    private static int opacity(PointMemory memory, PointMemory.Mask mask) {
        int first = mask.slots().nextSetBit(0);
        return first < 0 ? 0 : memory.color(first) & 0xFF;
    }

    public static void colorSource(int source, int target) {
        PointMemory memory = LidarClient.INSTANCE.memory();
        PointMemory.Mask mask = memory.selectWhere((x, y, z, c, s) -> s == source);
        MemoryTransitions.whenUnseen(source, MemoryTransitions.bounds(memory, mask), () -> {
            int slot = mask.slots().nextSetBit(0);
            while (slot >= 0) {
                if (memory.valid(mask, slot)) {
                    memory.color(slot, target & 0xFFFFFF00 | memory.color(slot) & 0xFF);
                }
                slot = mask.slots().nextSetBit(slot + 1);
            }
        });
    }

    private record Pending(int source, AABB area, Runnable action) {
    }

    private static final class Fade {
        final PointMemory memory;
        PointMemory.Mask mask;
        final int to;
        final int duration;
        final int[] slots;
        final byte[] initial;
        int age;

        Fade(PointMemory m, PointMemory.Mask s, int from, int to, int duration) {
            this.memory = m;
            this.mask = s;
            this.to = to;
            this.duration = duration;
            this.slots = s.slots().stream().toArray();
            this.initial = new byte[this.slots.length];
            for (int i = 0; i < this.slots.length; ++i) {
                this.initial[i] = (byte)(m.valid(s, this.slots[i]) ? m.color(this.slots[i]) & 0xFF : 0);
            }
        }

        void apply(float t) {
            float ease = t * t * (3.0f - 2.0f * t);
            for (int i = 0; i < this.slots.length; ++i) {
                int slot = this.slots[i];
                if (!this.mask.slots().get(slot) || !this.memory.valid(this.mask, slot)) continue;
                int from = this.initial[i] & 0xFF;
                this.memory.color(slot, this.memory.color(slot) & 0xFFFFFF00 | Math.round((float)from + (float)(this.to - from) * ease));
            }
        }
    }
}

