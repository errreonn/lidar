package com.lidarhorror.core;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Сканирование: лучи из глаз, точки видит только сканирующий. */
public final class Scans {
    private static final int RAYS = 120;
    private static final int LIMIT = 900;
    private static final double RANGE = 24;

    private record Point(Vec3 pos, long until) {}

    private static final Map<UUID, ArrayDeque<Point>> POINTS = new HashMap<>();
    private static final Map<UUID, Integer> USES = new HashMap<>();

    public static void scan(ServerPlayer p) {
        var points = POINTS.computeIfAbsent(p.getUUID(), id -> new ArrayDeque<>());
        var random = p.getRandom();
        Vec3 eye = p.getEyePosition();
        long until = p.level().getGameTime() + 160;
        for (int i = 0; i < RAYS; i++) {
            Vec3 dir = p.getLookAngle().add(
                    (random.nextDouble() - 0.5) * 1.2,
                    (random.nextDouble() - 0.5) * 0.9,
                    (random.nextDouble() - 0.5) * 1.2).normalize();
            var hit = p.level().clip(new ClipContext(eye, eye.add(dir.scale(RANGE)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, p));
            if (hit.getType() == HitResult.Type.MISS) continue;
            Vec3 pos = hit.getLocation().subtract(dir.scale(0.05));
            points.addLast(new Point(pos, until));
            send(p, pos);
        }
        while (points.size() > LIMIT) points.removeFirst();
        // Плата за зрение и испорченный скан.
        HorrorGame.onScan(p, USES.merge(p.getUUID(), 1, Integer::sum));
    }

    static void tick(ServerPlayer p) {
        var points = POINTS.get(p.getUUID());
        if (points == null) return;
        long now = p.level().getGameTime();
        while (!points.isEmpty() && points.peekFirst().until() < now) points.removeFirst();
        // Частицы живут недолго, поэтому повторяем их.
        if (now % 15 == 0) points.forEach(point -> send(p, point.pos()));
    }

    static void clear() {
        POINTS.clear();
        USES.clear();
    }

    private static void send(ServerPlayer p, Vec3 pos) {
        p.level().sendParticles(p, new DustParticleOptions(0x66FFCC, 0.35F), true, true,
                pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
    }
}
