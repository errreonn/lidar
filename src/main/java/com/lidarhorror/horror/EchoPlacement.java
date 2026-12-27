package com.lidarhorror.horror;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EchoPlacement {
   public static AnomalyPlacement.Spot find(Level level, Vec3 recorded) {
      BlockPos cell = BlockPos.containing(recorded.add(0.0, 0.02, 0.0));
      if (!level.hasChunkAt(cell)) {
         return null;
      } else {
         for (int down = 0; down <= 8; down++) {
            BlockPos support = cell.below(down);
            if (support.getY() < level.getMinBuildHeight()) {
               break;
            }

            BlockState state = level.getBlockState(support);
            if (state.getFluidState().isEmpty()) {
               VoxelShape shape = state.getCollisionShape(level, support);
               double top = Double.NEGATIVE_INFINITY;

               for (AABB box : shape.toAabbs()) {
                  if (box.minX <= 0.5 && box.maxX >= 0.5 && box.minZ <= 0.5 && box.maxZ >= 0.5) {
                     top = Math.max(top, box.maxY);
                  }
               }

               if (Double.isFinite(top)) {
                  Vec3 feet = new Vec3(cell.getX() + 0.5, support.getY() + top, cell.getZ() + 0.5);
                  if (!(feet.y > recorded.y + 0.15)) {
                     float height = AnomalyPlacement.fitHeight(level, feet, 4.65F);
                     if (height > 0.0F) {
                        return new AnomalyPlacement.Spot(feet, height, 0.0F);
                     }
                  }
               }
            }
         }

         return null;
      }
   }
}
