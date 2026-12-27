package com.lidarhorror.story;

import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class ArenaGeometry {
   public static final int FLOOR = 80;

   public static BlockPos center(int slot) {
      return new BlockPos(1000000 + slot % 1024 * 256, 80, 1000000 + slot / 1024 * 256);
   }

   public static BlockPos ward(int slot, int number) {
      BlockPos c = center(slot);

      return switch (number) {
         case 0 -> c.m_7918_(0, 5, -15);
         case 1 -> c.m_7918_(15, 5, 0);
         case 2 -> c.m_7918_(0, 5, 15);
         default -> c.m_7918_(-15, 5, 0);
      };
   }

   public static Vec3 arrival(int slot) {
      BlockPos c = center(slot);
      return new Vec3(c.m_123341_() + 0.5, 80.0, c.m_123343_() - 29.5);
   }

   public static BlockPos chamber(int slot) {
      return center(slot).m_7918_(96, 80, 0);
   }

   public static void build(ServerLevel level, int slot) {
      BlockPos c = center(slot);

      for (int cx = c.m_123341_() - 34 >> 4; cx <= c.m_123341_() + 34 >> 4; cx++) {
         for (int cz = c.m_123343_() - 34 >> 4; cz <= c.m_123343_() + 34 >> 4; cz++) {
            level.m_6325_(cx, cz);
         }
      }

      for (int x = -28; x <= 28; x++) {
         for (int z = -28; z <= 28; z++) {
            double d = (x * x + z * z) / 784.0;
            if (!(d > 1.0)) {
               int thickness = 3 + (int)(5.0 * (1.0 - d));

               for (int y = 0; y < thickness; y++) {
                  level.m_7731_(c.m_7918_(x, -1 - y, z), ((GhostBlock)ModGhostBlocks.ISLAND.get()).m_49966_(), 2);
               }
            }
         }
      }

      for (int x = -2; x <= 2; x++) {
         for (int zx = -32; zx <= -27; zx++) {
            level.m_7731_(c.m_7918_(x, -1, zx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).m_49966_(), 2);
         }
      }

      for (int x = -1; x <= 1; x++) {
         for (int zx = -28; zx <= -23; zx++) {
            level.m_7731_(c.m_7918_(x, -1, zx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).m_49966_(), 2);
         }
      }

      for (int i = 0; i < 4; i++) {
         BlockPos top = ward(slot, i);

         for (int x = -2; x <= 2; x++) {
            for (int zx = -2; zx <= 2; zx++) {
               for (int y = -5; y <= 0; y++) {
                  BlockPos pos = top.m_7918_(x, y, zx);
                  if (level.m_8055_(pos).m_60734_() instanceof GhostBlock) {
                     level.m_7731_(pos, Blocks.f_50016_.m_49966_(), 2);
                  }
               }
            }
         }

         for (int x = -2; x <= 2; x++) {
            for (int zx = -2; zx <= 2; zx++) {
               if (Math.abs(x) + Math.abs(zx) <= 3) {
                  level.m_7731_(top.m_7918_(x, -5, zx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).m_49966_(), 2);
               }
            }
         }

         for (int yx = -4; yx < 0; yx++) {
            level.m_7731_(top.m_7918_(0, yx, 0), ((GhostBlock)ModGhostBlocks.PEDESTAL.get()).m_49966_(), 2);
            int radius = yx < -2 ? 2 : 1;

            for (Direction d : Plane.HORIZONTAL) {
               level.m_7731_(top.m_5484_(d, radius).m_7918_(0, yx, 0), ((GhostBlock)ModGhostBlocks.PEDESTAL.get()).m_49966_(), 2);
            }
         }

         for (Direction d : Plane.HORIZONTAL) {
            level.m_7731_(top.m_121945_(d).m_7494_(), ((GhostBlock)ModGhostBlocks.GLASS.get()).m_49966_(), 2);
         }

         for (int step = 0; step < 5; step++) {
            int dx = i == 1 ? -1 : (i == 3 ? 1 : 0);
            int dz = i == 0 ? 1 : (i == 2 ? -1 : 0);
            BlockPos stair = top.m_7918_(dx * (6 - step), -5 + step, dz * (6 - step));

            for (int yx = 0; yx <= step; yx++) {
               level.m_7731_(stair.m_6625_(yx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).m_49966_(), 2);
            }
         }
      }

      for (int i = 0; i < 12; i++) {
         double a = i * Math.PI / 6.0;
         int x = (int)Math.round(Math.cos(a) * 24.0);
         int zxx = (int)Math.round(Math.sin(a) * 24.0);
         if (zxx >= -20 || Math.abs(x) >= 5) {
            for (int h = 0; h < 1 + i % 3; h++) {
               level.m_7731_(c.m_7918_(x, h, zxx), ((GhostBlock)(i % 3 == 0 ? ModGhostBlocks.GLASS : ModGhostBlocks.SOLID).get()).m_49966_(), 2);
            }
         }
      }
   }

   public static void resetFocus(ServerLevel level, int slot, int broken, boolean won) {
      BlockPos c = center(slot);

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            level.m_7731_(c.m_7918_(x, 0, z), Blocks.f_50016_.m_49966_(), 2);
         }
      }

      level.m_7731_(c, won ? Blocks.f_50257_.m_49966_() : ((GhostBlock)ModGhostBlocks.CORE.get()).m_49966_(), 2);

      for (int i = 0; i < 4; i++) {
         level.m_7731_(ward(slot, i), (broken & 1 << i) != 0 ? Blocks.f_50016_.m_49966_() : ((GhostBlock)ModGhostBlocks.EYE.get()).m_49966_(), 2);
      }
   }

   public static void chamber(ServerLevel level, int slot, boolean create) {
      BlockPos c = chamber(slot);

      for (int x = -5; x <= 5; x++) {
         for (int y = -5; y <= 5; y++) {
            for (int z = -5; z <= 5; z++) {
               boolean wall = Math.abs(x) >= 3 || Math.abs(y) >= 3 || Math.abs(z) >= 3;
               level.m_7731_(c.m_7918_(x, y, z), create && wall ? ((GhostBlock)ModGhostBlocks.RED.get()).m_49966_() : Blocks.f_50016_.m_49966_(), 2);
            }
         }
      }
   }
}
