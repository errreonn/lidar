package com.lidarhorror.core;

import com.lidarhorror.ScanPointsPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Три варианта сканирования; точки передаются клиенту пакетно. */
public final class Scans {
    private static final int RAYS = 120;
    private static final int LIMIT = 900;
    private static final double RANGE = 24;
    private static final int LOCAL = 0;
    private static final int FULL = 1;
    private static final int SPHERE = 2;

    private record Point(Vec3 pos, long until) {}

    private static final Map<UUID, ArrayDeque<Point>> POINTS = new HashMap<>();
    private static final Map<UUID, Integer> USES = new HashMap<>();

    public static void scan(ServerPlayer p, int mode) {
        if (mode < LOCAL || mode > SPHERE) return;
        if (mode == FULL && !hasCard(p, "full_scan_card")) {
            p.displayClientMessage(Component.translatable("hud.lidar.card_required",
                    Component.translatable("item.lidar.full_scan_card")), true);
            return;
        }
        if (mode == SPHERE && !hasCard(p, "sphere_scan_card")) {
            p.displayClientMessage(Component.translatable("hud.lidar.card_required",
                    Component.translatable("item.lidar.sphere_scan_card")), true);
            return;
        }

        var points = POINTS.computeIfAbsent(p.getUUID(), id -> new ArrayDeque<>());
        var random = p.getRandom();
        Vec3 eye = p.getEyePosition();
        long until = p.level().getGameTime() + 160;
        for (int i = 0; i < RAYS; i++) {
            Vec3 dir = direction(p, mode);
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

    private static Vec3 direction(ServerPlayer p, int mode) {
        var random = p.getRandom();
        if (mode == LOCAL) {
            return p.getLookAngle().add(
                    (random.nextDouble() - 0.5) * 1.2,
                    (random.nextDouble() - 0.5) * 0.9,
                    (random.nextDouble() - 0.5) * 1.2).normalize();
        }
        double azimuth = random.nextDouble() * Math.PI * 2;
        double vertical = mode == SPHERE ? random.nextDouble() : random.nextDouble() * 2 - 1;
        double horizontal = Math.sqrt(Math.max(0, 1 - vertical * vertical));
        return new Vec3(Math.cos(azimuth) * horizontal, vertical, Math.sin(azimuth) * horizontal);
    }

    private static boolean hasCard(ServerPlayer p, String id) {
        var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("lidar", id));
        return p.getInventory().contains(new ItemStack(item));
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
