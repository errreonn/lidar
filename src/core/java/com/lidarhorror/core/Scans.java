package com.lidarhorror.core;

import com.lidarhorror.ScanPointsPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Сканирование: точки передаются клиенту одним пакетом для отрисовки. */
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
        }
        while (points.size() > LIMIT) points.removeFirst();
        send(p, points);
        HorrorGame.onScan(p, USES.merge(p.getUUID(), 1, Integer::sum));
    }

    static void tick(ServerPlayer p) {
        var points = POINTS.get(p.getUUID());
        if (points == null) return;
        long now = p.level().getGameTime();
        while (!points.isEmpty() && points.peekFirst().until() < now) points.removeFirst();
        if (now % 15 == 0) send(p, points);
    }

    static void clear() {
        POINTS.clear();
        USES.clear();
    }

    private static void send(ServerPlayer p, Iterable<Point> points) {
        var visible = new ArrayList<Vec3>();
        for (Point point : points) visible.add(point.pos());
        if (!visible.isEmpty()) {
            PacketDistributor.sendToPlayer(p, new ScanPointsPayload(List.copyOf(visible)));
        }
    }
}
