package com.lidarhorror;

import com.lidarhorror.scanner.UpgradeType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative ray sampling for held, powered scanners. */
public final class ScannerRuntime {
    private ScannerRuntime() { }

    public static void requestScan(ServerPlayer player) {
        if (!isScannerReady(player)) return;
        long now = player.level().getGameTime();
        ItemStack scanner = heldScanner(player);
        int speed = ScannerStorage.upgradeLevel(scanner, player.registryAccess(), UpgradeType.SPEED);
        int minimumInterval = Math.max(1, 4 - speed);
        long previous = LAST_REQUEST.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
        if (now - previous < minimumInterval) return;
        LAST_REQUEST.put(player.getUUID(), now);
        ScannerBattery.markScanning(player);
        sendFrame(player);
    }

    private static final java.util.Map<java.util.UUID, Long> LAST_REQUEST = new java.util.HashMap<>();
    private static final java.util.Map<java.util.UUID, Long> LAST_PRESENCE_CUE = new java.util.HashMap<>();

    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_REQUEST.remove(event.getEntity().getUUID());
        LAST_PRESENCE_CUE.remove(event.getEntity().getUUID());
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

    private static void sendFrame(ServerPlayer player) {
        ItemStack scanner = heldScanner(player);
        if (scanner.isEmpty()) return;
        int[] upgrades = ScannerStorage.upgradeLevels(scanner, player.registryAccess());
        int size = upgrades[UpgradeType.SIZE.ordinal()];
        int perception = upgrades[UpgradeType.PERCEPTION.ordinal()];
        int memory = upgrades[UpgradeType.MEMORY.ordinal()];
        int pattern = LidarCommands.scanPattern(player);
        int baseDimension = pattern == 0 ? 3 : pattern == 1 ? 5 : 7;
        int dimension = baseDimension + size * 2;
        int capacity = Math.min(96, Math.min(dimension * dimension, baseDimension * baseDimension + memory * 16));
        double range = Math.min(96.0, 48.0 + perception * 16.0);
        double halfCone = Math.toRadians((pattern == 0 ? 2.0 : pattern == 1 ? 10.0 : 20.0) + size * 5.0);
        double sweepOffset = pattern == 2
            ? Math.sin((player.level().getGameTime() % 80L) * Math.PI / 40.0) * Math.tan(halfCone) * 0.6
            : 0.0;
        Vec3 origin = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        if (right.lengthSqr() < 1.0e-5) right = new Vec3(1.0, 0.0, 0.0);
        Vec3 up = right.cross(forward).normalize();
        int mode = LidarCommands.scanMode(player);
        int middle = dimension / 2;
        int totalRays = dimension * dimension;
        List<LidarNetwork.ReturnPoint> points = new ArrayList<>(capacity);
        for (int sample = 0; sample < capacity; sample++) {
            int linear = capacity == 1 ? totalRays / 2 : sample * (totalRays - 1) / (capacity - 1);
            int row = linear / dimension;
            int column = linear % dimension;
            double horizontal = (dimension == 1 ? 0.0 : (column - middle) * Math.tan(halfCone) / middle) + sweepOffset;
            double vertical = dimension == 1 ? 0.0 : (middle - row) * Math.tan(halfCone) / middle;
            Vec3 direction = forward.add(right.scale(horizontal)).add(up.scale(vertical)).normalize();
            Vec3 end = origin.add(direction.scale(range));
            BlockHitResult blockHit = player.level().clip(new ClipContext(origin, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            double blockDistance = blockHit.getType() == HitResult.Type.BLOCK
                ? Math.sqrt(blockHit.getLocation().distanceToSqr(origin)) : range;
            Entity bestEntity = null;
            double entityDistance = blockDistance;
            Vec3 entityPoint = null;
            if (mode != 0) {
                AABB search = player.getBoundingBox().expandTowards(direction.scale(range)).inflate(0.5);
                for (Entity entity : player.level().getEntities(player, search,
                    candidate -> candidate.isAlive() && candidate.isPickable())) {
                    var intersection = entity.getBoundingBox().inflate(0.15).clip(origin, end);
                    if (intersection.isEmpty()) continue;
                    double distance = Math.sqrt(intersection.get().distanceToSqr(origin));
                    if (distance < entityDistance) {
                        entityDistance = distance;
                        bestEntity = entity;
                        entityPoint = intersection.get();
                    }
                }
            }
            if (bestEntity != null) {
                points.add(point(column, row, entityDistance, 1, entityPoint, origin,
                    bestEntity.getName().getString()));
            } else if (mode != 1 && blockHit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = blockHit.getBlockPos();
                points.add(point(column, row, blockDistance, 0, blockHit.getLocation(), origin,
                    player.level().getBlockState(pos).getBlock().getName().getString()));
            }
        }
        int nearestEntityDistance = Integer.MAX_VALUE;
        for (LidarNetwork.ReturnPoint point : points) {
            if (point.kind() == 1) nearestEntityDistance = Math.min(nearestEntityDistance, point.distance());
        }
        if (nearestEntityDistance != Integer.MAX_VALUE) {
            long lastCue = LAST_PRESENCE_CUE.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
            if (player.level().getGameTime() - lastCue >= 200L) {
                LAST_PRESENCE_CUE.put(player.getUUID(), player.level().getGameTime());
                int proximity = nearestEntityDistance <= 60 ? 3 : nearestEntityDistance <= 120 ? 2 : 1;
                LidarNetwork.sendPresenceAlert(player, proximity);
            }
        }
        LidarNetwork.sendFrame(player, dimension, (int) Math.round(range * 10.0),
            origin.x, origin.y, origin.z, points);
    }

    private static LidarNetwork.ReturnPoint point(int column, int row, double distance, int kind,
                                                  Vec3 location, Vec3 origin, String label) {
        return new LidarNetwork.ReturnPoint(column, row, (int) Math.round(distance * 10.0), kind,
            (int) Math.round((location.x - origin.x) * 10.0),
            (int) Math.round((location.y - origin.y) * 10.0),
            (int) Math.round((location.z - origin.z) * 10.0),
            label.length() <= 64 ? label : label.substring(0, 64));
    }
}
