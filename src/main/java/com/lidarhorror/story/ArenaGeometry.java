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
         case 0 -> c.offset(0, 5, -15);
         case 1 -> c.offset(15, 5, 0);
         case 2 -> c.offset(0, 5, 15);
         default -> c.offset(-15, 5, 0);
      };
   }

   public static Vec3 arrival(int slot) {
      BlockPos c = center(slot);
      return new Vec3(c.getX() + 0.5, 80.0, c.getZ() - 29.5);
   }

   public static BlockPos chamber(int slot) {
      return center(slot).offset(96, 80, 0);
   }

   public static void build(ServerLevel level, int slot) {
      BlockPos c = center(slot);

      for (int cx = c.getX() - 34 >> 4; cx <= c.getX() + 34 >> 4; cx++) {
         for (int cz = c.getZ() - 34 >> 4; cz <= c.getZ() + 34 >> 4; cz++) {
            level.getChunk(cx, cz);
         }
      }

      for (int x = -28; x <= 28; x++) {
         for (int z = -28; z <= 28; z++) {
            double d = (x * x + z * z) / 784.0;
            if (!(d > 1.0)) {
               int thickness = 3 + (int)(5.0 * (1.0 - d));

               for (int y = 0; y < thickness; y++) {
                  level.setBlock(c.offset(x, -1 - y, z), ((GhostBlock)ModGhostBlocks.ISLAND.get()).defaultBlockState(), 2);
               }
            }
         }
      }

      for (int x = -2; x <= 2; x++) {
         for (int zx = -32; zx <= -27; zx++) {
            level.setBlock(c.offset(x, -1, zx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).defaultBlockState(), 2);
         }
      }

      for (int x = -1; x <= 1; x++) {
         for (int zx = -28; zx <= -23; zx++) {
            level.setBlock(c.offset(x, -1, zx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).defaultBlockState(), 2);
         }
      }

      for (int i = 0; i < 4; i++) {
         BlockPos top = ward(slot, i);

         for (int x = -2; x <= 2; x++) {
            for (int zx = -2; zx <= 2; zx++) {
               for (int y = -5; y <= 0; y++) {
                  BlockPos pos = top.offset(x, y, zx);
                  if (level.getBlockState(pos).getBlock() instanceof GhostBlock) {
                     level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }
         }

         for (int x = -2; x <= 2; x++) {
            for (int zx = -2; zx <= 2; zx++) {
               if (Math.abs(x) + Math.abs(zx) <= 3) {
                  level.setBlock(top.offset(x, -5, zx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).defaultBlockState(), 2);
               }
            }
         }

         for (int yx = -4; yx < 0; yx++) {
            level.setBlock(top.offset(0, yx, 0), ((GhostBlock)ModGhostBlocks.PEDESTAL.get()).defaultBlockState(), 2);
            int radius = yx < -2 ? 2 : 1;

            for (Direction d : Plane.HORIZONTAL) {
               level.setBlock(top.relative(d, radius).offset(0, yx, 0), ((GhostBlock)ModGhostBlocks.PEDESTAL.get()).defaultBlockState(), 2);
            }
         }

         for (Direction d : Plane.HORIZONTAL) {
            level.setBlock(top.relative(d).above(), ((GhostBlock)ModGhostBlocks.GLASS.get()).defaultBlockState(), 2);
         }

         for (int step = 0; step < 5; step++) {
            int dx = i == 1 ? -1 : (i == 3 ? 1 : 0);
            int dz = i == 0 ? 1 : (i == 2 ? -1 : 0);
            BlockPos stair = top.offset(dx * (6 - step), -5 + step, dz * (6 - step));

            for (int yx = 0; yx <= step; yx++) {
               level.setBlock(stair.below(yx), ((GhostBlock)ModGhostBlocks.PLATFORM.get()).defaultBlockState(), 2);
            }
         }
      }

      for (int i = 0; i < 12; i++) {
         double a = i * Math.PI / 6.0;
         int x = (int)Math.round(Math.cos(a) * 24.0);
         int zxx = (int)Math.round(Math.sin(a) * 24.0);
         if (zxx >= -20 || Math.abs(x) >= 5) {
            for (int h = 0; h < 1 + i % 3; h++) {
               level.setBlock(c.offset(x, h, zxx), ((GhostBlock)(i % 3 == 0 ? ModGhostBlocks.GLASS : ModGhostBlocks.SOLID).get()).defaultBlockState(), 2);
            }
         }
      }
   }

   public static void resetFocus(ServerLevel level, int slot, int broken, boolean won) {
      BlockPos c = center(slot);

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            level.setBlock(c.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
         }
      }

      level.setBlock(c, won ? Blocks.END_PORTAL.defaultBlockState() : ((GhostBlock)ModGhostBlocks.CORE.get()).defaultBlockState(), 2);

      for (int i = 0; i < 4; i++) {
         level.setBlock(ward(slot, i), (broken & 1 << i) != 0 ? Blocks.AIR.defaultBlockState() : ((GhostBlock)ModGhostBlocks.EYE.get()).defaultBlockState(), 2);
      }
   }

   public static void chamber(ServerLevel level, int slot, boolean create) {
      BlockPos c = chamber(slot);

      for (int x = -5; x <= 5; x++) {
         for (int y = -5; y <= 5; y++) {
            for (int z = -5; z <= 5; z++) {
               boolean wall = Math.abs(x) >= 3 || Math.abs(y) >= 3 || Math.abs(z) >= 3;
               level.setBlock(c.offset(x, y, z), create && wall ? ((GhostBlock)ModGhostBlocks.RED.get()).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }
}
