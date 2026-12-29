package com.lidarhorror;

import com.lidarhorror.scanner.UpgradeType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

/** Server-side port of the original scanner's point cadence and scan profiles. */
public final class ScannerRuntime {
    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();
    private static final Map<UUID, Long> SAMPLE_SEQUENCE = new HashMap<>();
    private static final Map<UUID, Integer> FULL_SCAN_SEQUENCE = new HashMap<>();
    private static final Map<UUID, Long> LAST_FULL_SCAN = new HashMap<>();
    private static final Map<UUID, Long> LAST_PRESENCE_CUE = new HashMap<>();

    private ScannerRuntime() { }

    public static void requestScan(ServerPlayer player, boolean fullScan) {
        if (!isScannerReady(player)) return;
        ItemStack scanner = heldScanner(player);
        if (fullScan && !ScannerStorage.fullScanInstalled(scanner, player.registryAccess())) return;
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        int speed = ScannerStorage.upgradeLevel(scanner, player.registryAccess(), UpgradeType.SPEED);
        int interval = 1;
        long previous = LAST_REQUEST.getOrDefault(id, now - interval);
        long elapsedTicks = Math.max(1, Math.min(20, now - previous));
        if (now - previous < interval) return;
        LAST_REQUEST.put(id, now);
        if (fullScan && now - LAST_FULL_SCAN.getOrDefault(id, Long.MIN_VALUE / 2) > 2L) {
            FULL_SCAN_SEQUENCE.remove(id);
        }
        if (fullScan) LAST_FULL_SCAN.put(id, now);
        ScannerBattery.markScanning(player);
        sendFrame(player, scanner, fullScan, elapsedTicks);
    }

    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST_REQUEST.remove(id);
        SAMPLE_SEQUENCE.remove(id);
        FULL_SCAN_SEQUENCE.remove(id);
        LAST_FULL_SCAN.remove(id);
        LAST_PRESENCE_CUE.remove(id);
    }

    private static boolean isScannerReady(ServerPlayer player) {
        ItemStack scanner = heldScanner(player);
        return !scanner.isEmpty() && LidarCommands.isModeEnabled(player)
            && ScannerStorage.batteryCharge(scanner, player.registryAccess()) > 0;
    }

    private static ItemStack heldScanner(ServerPlayer player) {
        if (player.getMainHandItem().is(LidarHorror.SCANNER.get())) return player.getMainHandItem();
        if (player.getOffhandItem().is(LidarHorror.SCANNER.get())) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static void sendFrame(ServerPlayer player, ItemStack scanner, boolean fullScan, long elapsedTicks) {
        int[] upgrades = ScannerStorage.upgradeLevels(scanner, player.registryAccess());
        int speed = upgrades[UpgradeType.SPEED.ordinal()];
        int fullIndex = fullScan ? FULL_SCAN_SEQUENCE.getOrDefault(player.getUUID(), 0) : 0;
        double samplesPerSecond = fullScan ? 37500.0 : 1250.0 * (speed + 1.0);
        int sampleCount = fullScan
            ? fullIndex == 13 ? 37500 - 2679 * 13 : 2679
            : (int) Math.round(samplesPerSecond * elapsedTicks / 20.0);
        sampleCount = Math.max(1, Math.min(7500, sampleCount));
        double range = 25.0;
        double coneDegrees = fullScan ? 95.0 : 10.0;
        double coneRadius = Math.tan(Math.toRadians(Math.min(115.0, coneDegrees) / 2.0));

        Vec3 origin = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        if (right.lengthSqr() < 1.0e-5) right = new Vec3(1.0, 0.0, 0.0);
        Vec3 up = right.cross(forward).normalize();
        int mode = LidarCommands.scanMode(player);
        AABB entitySearch = player.getBoundingBox().inflate(range);
        List<Entity> candidates = mode == 0 ? List.of()
            : player.level().getEntities(player, entitySearch, entity -> entity.isAlive() && entity.isPickable());
        List<LidarNetwork.ReturnPoint> points = new ArrayList<>(sampleCount);
        long sequence = SAMPLE_SEQUENCE.getOrDefault(player.getUUID(), 0L);

        for (int sample = 0; sample < sampleCount; sample++) {
            double a = unitHash((int) sequence++);
            double b = unitHash((int) sequence++);
            double horizontal;
            double vertical;
            if (fullScan) {
                int sweepCursor = fullIndex * 2679;
                double step = 0.6 * sampleCount / 37500.0;
                double heightNow = 0.2 + 0.6 * (sweepCursor + sampleCount) / 37500.0;
                double bottom = heightNow * 0.985;
                double top = (heightNow + step) * 1.015;
                double textureV = bottom + b * (top - bottom);
                horizontal = (2.0 * a - 1.0) * coneRadius;
                vertical = (1.0 - 2.0 * textureV) * coneRadius;
            } else {
                double radius = Math.sqrt(a) * coneRadius;
                double angle = b * Math.PI * 2.0;
                horizontal = radius * Math.cos(angle);
                vertical = radius * Math.sin(angle);
            }
            Vec3 direction = forward.add(right.scale(horizontal)).add(up.scale(vertical)).normalize();
            Vec3 end = origin.add(direction.scale(range));
            BlockHitResult blockHit = player.level().clip(new ClipContext(origin, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
            double blockDistance = blockHit.getType() == HitResult.Type.BLOCK
                ? Math.sqrt(blockHit.getLocation().distanceToSqr(origin)) : range;
            Entity bestEntity = null;
            double entityDistance = blockDistance;
            Vec3 entityPoint = null;
            for (Entity entity : candidates) {
                var intersection = entity.getBoundingBox().inflate(0.15).clip(origin, end);
                if (intersection.isEmpty()) continue;
                double distance = Math.sqrt(intersection.get().distanceToSqr(origin));
                if (distance < entityDistance) {
                    entityDistance = distance;
                    bestEntity = entity;
                    entityPoint = intersection.get();
                }
            }
            if (bestEntity != null) {
                boolean hostile = bestEntity instanceof Enemy
                    || bestEntity instanceof Mob mob && mob.getTarget() == player;
                String category = bestEntity instanceof Mob ? hostile ? "dangerous" : "peaceful" : "entity";
                points.add(point(sample, entityDistance, 1, entityPoint, origin, category, bestEntity.getId()));
            } else if (mode != 1 && blockHit.getType() == HitResult.Type.BLOCK) {
                var blockState = player.level().getBlockState(blockHit.getBlockPos());
                String category = blockState.is(Tags.Blocks.ORES) ? "ore"
                    : blockState.getFluidState().is(FluidTags.WATER) ? "water"
                    : blockState.getFluidState().is(FluidTags.LAVA) ? "lava" : "other";
                Vec3 surfacePoint = blockHit.getLocation().add(direction.scale(0.006));
                points.add(point(sample, blockDistance, 0, surfacePoint, origin, category));
            }
        }
        SAMPLE_SEQUENCE.put(player.getUUID(), sequence);
        if (fullScan) {
            if (fullIndex >= 13) {
                FULL_SCAN_SEQUENCE.remove(player.getUUID());
                LAST_FULL_SCAN.remove(player.getUUID());
            }
            else FULL_SCAN_SEQUENCE.put(player.getUUID(), fullIndex + 1);
        }

        int nearestEntityDistance = Integer.MAX_VALUE;
        for (LidarNetwork.ReturnPoint point : points) {
            if (point.kind() == 1) nearestEntityDistance = Math.min(nearestEntityDistance, point.distance());
        }
        if (nearestEntityDistance != Integer.MAX_VALUE) {
            long lastCue = LAST_PRESENCE_CUE.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
            if (player.level().getGameTime() - lastCue >= 200L) {
                LAST_PRESENCE_CUE.put(player.getUUID(), player.level().getGameTime());
                int proximity = nearestEntityDistance <= 600 ? 3 : nearestEntityDistance <= 1200 ? 2 : 1;
                LidarNetwork.sendPresenceAlert(player, proximity);
            }
        }
        LidarNetwork.sendFrame(player, 1, (int) Math.round(range * 100.0),
            origin.x, origin.y, origin.z, points);
    }

    private static double unitHash(int value) {
        int x = value - 1640531527;
        x = (x ^ x >>> 16) * 569420461;
        x = (x ^ x >>> 15) * 1935289751;
        return (double) ((long) (x ^ x >>> 15) & 0xFFFFFFFFL) / 4294967296.0;
    }

    private static LidarNetwork.ReturnPoint point(int sample, double distance, int kind,
                                                  Vec3 location, Vec3 origin) {
        return point(sample, distance, kind, location, origin, kind == 1 ? "entity" : "other");
    }

    private static LidarNetwork.ReturnPoint point(int sample, double distance, int kind,
                                                  Vec3 location, Vec3 origin, String label) {
        return point(sample, distance, kind, location, origin, label, -1);
    }

    private static LidarNetwork.ReturnPoint point(int sample, double distance, int kind,
                                                  Vec3 location, Vec3 origin, String label, int entityId) {
        return new LidarNetwork.ReturnPoint(sample & 255, (sample >>> 8) & 255,
            (int) Math.round(distance * 100.0), kind, entityId,
            (int) Math.round((location.x - origin.x) * 100.0),
            (int) Math.round((location.y - origin.y) * 100.0),
            (int) Math.round((location.z - origin.z) * 100.0), label);
    }
}
