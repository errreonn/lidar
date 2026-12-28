/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.core.Position
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 *  net.minecraft.world.phys.shapes.VoxelShape
 */
package com.lidarhorror.horror;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AnomalyPlacement {
    public static float fitHeight(Level level, Vec3 feet, double desired) {
        if (!level.hasChunkAt(BlockPos.lambda$static$0((Position)feet))) {
            return 0.0f;
        }
        for (double h : new double[]{4.65, 3.4, 2.7, 1.9}) {
            double halfWidth;
            AABB bounds;
            if (h > desired + 0.001 || !level.lambda$collidesWithSuffocatingBlock$2(bounds = new AABB(feet.x - (halfWidth = h >= 2.8 ? 0.56 : 0.3), feet.y + 0.01, feet.z - halfWidth, feet.x + halfWidth, feet.y + h - 0.01, feet.z + halfWidth)) || !level.getFluidState(BlockPos.lambda$static$0((Position)feet)).getFlow()) continue;
            return (float)h;
        }
        return 0.0f;
    }

    public static Spot find(ServerPlayer player, Random random, double min, double max, double centerAngle, double spread, boolean partial) {
        ServerLevel level = player.serverLevel();
        Vec3 facing = player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
        if (facing.lengthSqr() < 0.1) {
            facing = new Vec3(0.0, 0.0, 1.0);
        }
        for (int trial = 0; trial < 48; ++trial) {
            double angle = Math.toRadians(centerAngle + (random.nextDouble() - 0.5) * spread);
            double distance = min + random.nextDouble() * (max - min);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double x = player.getX() + (facing.x * cos - facing.z * sin) * distance;
            double z = player.getZ() + (facing.x * sin + facing.z * cos) * distance;
            int bx = (int)Math.floor(x);
            int bz = (int)Math.floor(z);
            for (int offset = 2; offset >= -5; --offset) {
                Vec3 feet;
                float height;
                BlockState state;
                VoxelShape shape;
                BlockPos floor = new BlockPos(bx, (int)Math.floor(player.getY()) + offset - 1, bz);
                if (!level.hasChunkAt(floor) || (shape = (state = level.getBlockState(floor)).getCollisionShape((BlockGetter)level, floor)).calculateFace() || !state.getFluidState().getFlow() || (height = AnomalyPlacement.fitHeight((Level)level, feet = new Vec3((double)bx + 0.5, (double)floor.getY() + shape.lambda$optimize$0().maxY, (double)bz + 0.5), 4.65)) == 0.0f) continue;
                int clear = 0;
                for (double fraction : new double[]{0.15, 0.5, 0.88}) {
                    if (!AnomalyPlacement.clearRay(player, feet.lambda$static$0(0.0, (double)height * fraction, 0.0))) continue;
                    ++clear;
                }
                if (clear == 0 || partial && clear == 3) continue;
                return new Spot(feet, height, AnomalyPlacement.facingYaw(feet, player.position()));
            }
        }
        return null;
    }

    public static Spot findCeiling(ServerPlayer player, Random random) {
        ServerLevel level = player.serverLevel();
        for (int trial = 0; trial < 64; ++trial) {
            BlockHitResult hit;
            double a = Math.toRadians((double)player.getYRot() + (random.nextDouble() - 0.5) * 150.0);
            double distance = trial < 32 ? 0.4 + random.nextDouble() * 2.0 : 2.5 + random.nextDouble() * 6.5;
            double x = player.getX() - Math.sin(a) * distance;
            double z = player.getZ() + Math.cos(a) * distance;
            Vec3 from = new Vec3(x, player.getY() + 1.0, z);
            if (!level.hasChunkAt(BlockPos.lambda$static$0((Position)from)) || (hit = level.lambda$isBlockInLine$0(new ClipContext(from, from.lambda$static$0(0.0, 9.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player))).getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.DOWN) continue;
            Vec3 center = new Vec3(x, hit.getLocation().y - 0.8, z);
            Vec3 axis = player.position().multiply(center).multiply(1.0, 0.0, 1.0).multiply();
            if (axis.lengthSqr() < 0.1) {
                axis = new Vec3(0.0, 0.0, 1.0);
            }
            Vec3 feet = center.multiply(axis.lambda$static$1(2.325));
            Vec3 end = feet.reverse(axis.lambda$static$1(4.65));
            AABB space = new AABB(Math.min(feet.x, end.x) - 0.5, center.y, Math.min(feet.z, end.z) - 0.5, Math.max(feet.x, end.x) + 0.5, hit.getLocation().y - 0.02, Math.max(feet.z, end.z) + 0.5);
            if (!level.lambda$collidesWithSuffocatingBlock$2(space)) continue;
            return new Spot(feet, 0.8f, (float)Math.toDegrees(Math.atan2(-axis.x, axis.z)));
        }
        return null;
    }

    public static boolean clearRay(ServerPlayer player, Vec3 point) {
        BlockHitResult hit = player.level().lambda$isBlockInLine$0(new ClipContext(player.getEyePosition(), point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().lengthSqr(point) < 0.02;
    }

    public static boolean inView(ServerPlayer player, Vec3 feet, float height) {
        Vec3 to = feet.lambda$static$0(0.0, (double)height * 0.7, 0.0).multiply(player.getEyePosition()).multiply();
        return player.getLookAngle().lambda$static$0(to) > 0.45 && AnomalyPlacement.clearRay(player, feet.lambda$static$0(0.0, (double)height * 0.7, 0.0));
    }

    public static float facingYaw(Vec3 from, Vec3 to) {
        return (float)Math.toDegrees(Math.atan2(to.x - from.x, -(to.z - from.z)));
    }

    public record Spot(Vec3 feet, float height, float yaw) {
    }
}

