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
      if (!level.m_46805_(BlockPos.m_274446_(feet))) {
         return 0.0F;
      } else {
         for (double h : new double[]{4.65, 3.4, 2.7, 1.9}) {
            if (!(h > desired + 0.001)) {
               double halfWidth = h >= 2.8 ? 0.56 : 0.3;
               AABB bounds = new AABB(
                  feet.f_82479_ - halfWidth,
                  feet.f_82480_ + 0.01,
                  feet.f_82481_ - halfWidth,
                  feet.f_82479_ + halfWidth,
                  feet.f_82480_ + h - 0.01,
                  feet.f_82481_ + halfWidth
               );
               if (level.m_45772_(bounds) && level.m_6425_(BlockPos.m_274446_(feet)).m_76178_()) {
                  return (float)h;
               }
            }
         }

         return 0.0F;
      }
   }

   public static AnomalyPlacement.Spot find(ServerPlayer player, Random random, double min, double max, double centerAngle, double spread, boolean partial) {
      ServerLevel level = player.m_284548_();
      Vec3 facing = player.m_20154_().m_82542_(1.0, 0.0, 1.0).m_82541_();
      if (facing.m_82556_() < 0.1) {
         facing = new Vec3(0.0, 0.0, 1.0);
      }

      for (int trial = 0; trial < 48; trial++) {
         double angle = Math.toRadians(centerAngle + (random.nextDouble() - 0.5) * spread);
         double distance = min + random.nextDouble() * (max - min);
         double cos = Math.cos(angle);
         double sin = Math.sin(angle);
         double x = player.m_20185_() + (facing.f_82479_ * cos - facing.f_82481_ * sin) * distance;
         double z = player.m_20189_() + (facing.f_82479_ * sin + facing.f_82481_ * cos) * distance;
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);

         for (int offset = 2; offset >= -5; offset--) {
            BlockPos floor = new BlockPos(bx, (int)Math.floor(player.m_20186_()) + offset - 1, bz);
            if (level.m_46805_(floor)) {
               BlockState state = level.m_8055_(floor);
               VoxelShape shape = state.m_60812_(level, floor);
               if (!shape.m_83281_() && state.m_60819_().m_76178_()) {
                  Vec3 feet = new Vec3(bx + 0.5, floor.m_123342_() + shape.m_83215_().f_82292_, bz + 0.5);
                  float height = fitHeight(level, feet, 4.65);
                  if (height != 0.0F) {
                     int clear = 0;

                     for (double fraction : new double[]{0.15, 0.5, 0.88}) {
                        if (clearRay(player, feet.m_82520_(0.0, height * fraction, 0.0))) {
                           clear++;
                        }
                     }

                     if (clear != 0 && (!partial || clear != 3)) {
                        return new AnomalyPlacement.Spot(feet, height, facingYaw(feet, player.m_20182_()));
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   public static AnomalyPlacement.Spot findCeiling(ServerPlayer player, Random random) {
      ServerLevel level = player.m_284548_();

      for (int trial = 0; trial < 64; trial++) {
         double a = Math.toRadians(player.m_146908_() + (random.nextDouble() - 0.5) * 150.0);
         double distance = trial < 32 ? 0.4 + random.nextDouble() * 2.0 : 2.5 + random.nextDouble() * 6.5;
         double x = player.m_20185_() - Math.sin(a) * distance;
         double z = player.m_20189_() + Math.cos(a) * distance;
         Vec3 from = new Vec3(x, player.m_20186_() + 1.0, z);
         if (level.m_46805_(BlockPos.m_274446_(from))) {
            BlockHitResult hit = level.m_45547_(new ClipContext(from, from.m_82520_(0.0, 9.0, 0.0), Block.COLLIDER, Fluid.NONE, player));
            if (hit.m_6662_() == Type.BLOCK && hit.m_82434_() == Direction.DOWN) {
               Vec3 center = new Vec3(x, hit.m_82450_().f_82480_ - 0.8, z);
               Vec3 axis = player.m_20182_().m_82546_(center).m_82542_(1.0, 0.0, 1.0).m_82541_();
               if (axis.m_82556_() < 0.1) {
                  axis = new Vec3(0.0, 0.0, 1.0);
               }

               Vec3 feet = center.m_82546_(axis.m_82490_(2.325));
               Vec3 end = feet.m_82549_(axis.m_82490_(4.65));
               AABB space = new AABB(
                  Math.min(feet.f_82479_, end.f_82479_) - 0.5,
                  center.f_82480_,
                  Math.min(feet.f_82481_, end.f_82481_) - 0.5,
                  Math.max(feet.f_82479_, end.f_82479_) + 0.5,
                  hit.m_82450_().f_82480_ - 0.02,
                  Math.max(feet.f_82481_, end.f_82481_) + 0.5
               );
               if (level.m_45772_(space)) {
                  return new AnomalyPlacement.Spot(feet, 0.8F, (float)Math.toDegrees(Math.atan2(-axis.f_82479_, axis.f_82481_)));
               }
            }
         }
      }

      return null;
   }

   public static boolean clearRay(ServerPlayer player, Vec3 point) {
      BlockHitResult hit = player.m_9236_().m_45547_(new ClipContext(player.m_146892_(), point, Block.COLLIDER, Fluid.NONE, player));
      return hit.m_6662_() == Type.MISS || hit.m_82450_().m_82557_(point) < 0.02;
   }

   public static boolean inView(ServerPlayer player, Vec3 feet, float height) {
      Vec3 to = feet.m_82520_(0.0, height * 0.7, 0.0).m_82546_(player.m_146892_()).m_82541_();
      return player.m_20154_().m_82526_(to) > 0.45 && clearRay(player, feet.m_82520_(0.0, height * 0.7, 0.0));
   }

   public static float facingYaw(Vec3 from, Vec3 to) {
      return (float)Math.toDegrees(Math.atan2(to.f_82479_ - from.f_82479_, -(to.f_82481_ - from.f_82481_)));
   }

   public record Spot(Vec3 feet, float height, float yaw) {
   }
}
