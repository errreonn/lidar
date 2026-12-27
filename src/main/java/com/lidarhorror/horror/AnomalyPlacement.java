package com.lidarhorror.horror;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AnomalyPlacement {
   public static float fitHeight(Level level, Vec3 feet, double desired) {
      if (!level.hasChunkAt(BlockPos.containing(feet))) {
         return 0.0F;
      } else {
         for (double h : new double[]{4.65, 3.4, 2.7, 1.9}) {
            if (!(h > desired + 0.001)) {
               double halfWidth = h >= 2.8 ? 0.56 : 0.3;
               AABB bounds = new AABB(
                  feet.x - halfWidth,
                  feet.y + 0.01,
                  feet.z - halfWidth,
                  feet.x + halfWidth,
                  feet.y + h - 0.01,
                  feet.z + halfWidth
               );
               if (level.noCollision(bounds) && level.getFluidState(BlockPos.containing(feet)).isEmpty()) {
                  return (float)h;
               }
            }
         }

         return 0.0F;
      }
   }

   public static AnomalyPlacement.Spot find(ServerPlayer player, Random random, double min, double max, double centerAngle, double spread, boolean partial) {
      ServerLevel level = player.serverLevel();
      Vec3 facing = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
      if (facing.lengthSqr() < 0.1) {
         facing = new Vec3(0.0, 0.0, 1.0);
      }

      for (int trial = 0; trial < 48; trial++) {
         double angle = Math.toRadians(centerAngle + (random.nextDouble() - 0.5) * spread);
         double distance = min + random.nextDouble() * (max - min);
         double cos = Math.cos(angle);
         double sin = Math.sin(angle);
         double x = player.getX() + (facing.x * cos - facing.z * sin) * distance;
         double z = player.getZ() + (facing.x * sin + facing.z * cos) * distance;
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);

         for (int offset = 2; offset >= -5; offset--) {
            BlockPos floor = new BlockPos(bx, (int)Math.floor(player.getY()) + offset - 1, bz);
            if (level.hasChunkAt(floor)) {
               BlockState state = level.getBlockState(floor);
               VoxelShape shape = state.getCollisionShape(level, floor);
               if (!shape.isEmpty() && state.getFluidState().isEmpty()) {
                  Vec3 feet = new Vec3(bx + 0.5, floor.getY() + shape.bounds().maxY, bz + 0.5);
                  float height = fitHeight(level, feet, 4.65);
                  if (height != 0.0F) {
                     int clear = 0;

                     for (double fraction : new double[]{0.15, 0.5, 0.88}) {
                        if (clearRay(player, feet.add(0.0, height * fraction, 0.0))) {
                           clear++;
                        }
                     }

                     if (clear != 0 && (!partial || clear != 3)) {
                        return new AnomalyPlacement.Spot(feet, height, facingYaw(feet, player.position()));
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   public static AnomalyPlacement.Spot findCeiling(ServerPlayer player, Random random) {
      ServerLevel level = player.serverLevel();

      for (int trial = 0; trial < 64; trial++) {
         double a = Math.toRadians(player.getYRot() + (random.nextDouble() - 0.5) * 150.0);
         double distance = trial < 32 ? 0.4 + random.nextDouble() * 2.0 : 2.5 + random.nextDouble() * 6.5;
         double x = player.getX() - Math.sin(a) * distance;
         double z = player.getZ() + Math.cos(a) * distance;
         Vec3 from = new Vec3(x, player.getY() + 1.0, z);
         if (level.hasChunkAt(BlockPos.containing(from))) {
            BlockHitResult hit = level.clip(new ClipContext(from, from.add(0.0, 9.0, 0.0), Block.COLLIDER, Fluid.NONE, player));
            if (hit.getType() == Type.BLOCK && hit.getDirection() == Direction.DOWN) {
               Vec3 center = new Vec3(x, hit.getLocation().y - 0.8, z);
               Vec3 axis = player.position().subtract(center).multiply(1.0, 0.0, 1.0).normalize();
               if (axis.lengthSqr() < 0.1) {
                  axis = new Vec3(0.0, 0.0, 1.0);
               }

               Vec3 feet = center.subtract(axis.scale(2.325));
               Vec3 end = feet.add(axis.scale(4.65));
               AABB space = new AABB(
                  Math.min(feet.x, end.x) - 0.5,
                  center.y,
                  Math.min(feet.z, end.z) - 0.5,
                  Math.max(feet.x, end.x) + 0.5,
                  hit.getLocation().y - 0.02,
                  Math.max(feet.z, end.z) + 0.5
               );
               if (level.noCollision(space)) {
                  return new AnomalyPlacement.Spot(feet, 0.8F, (float)Math.toDegrees(Math.atan2(-axis.x, axis.z)));
               }
            }
         }
      }

      return null;
   }

   public static boolean clearRay(ServerPlayer player, Vec3 point) {
      BlockHitResult hit = player.level().clip(new ClipContext(player.getEyePosition(), point, Block.COLLIDER, Fluid.NONE, player));
      return hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(point) < 0.02;
   }

   public static boolean inView(ServerPlayer player, Vec3 feet, float height) {
      Vec3 to = feet.add(0.0, height * 0.7, 0.0).subtract(player.getEyePosition()).normalize();
      return player.getLookAngle().dot(to) > 0.45 && clearRay(player, feet.add(0.0, height * 0.7, 0.0));
   }

   public static float facingYaw(Vec3 from, Vec3 to) {
      return (float)Math.toDegrees(Math.atan2(to.x - from.x, -(to.z - from.z)));
   }

   public record Spot(Vec3 feet, float height, float yaw) {
   }
}
