package com.lidarhorror.horror;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EchoPlacement {
   public static AnomalyPlacement.Spot find(Level level, Vec3 recorded) {
      BlockPos cell = BlockPos.m_274446_(recorded.m_82520_(0.0, 0.02, 0.0));
      if (!level.m_46805_(cell)) {
         return null;
      } else {
         for (int down = 0; down <= 8; down++) {
            BlockPos support = cell.m_6625_(down);
            if (support.m_123342_() < level.m_141937_()) {
               break;
            }

            BlockState state = level.m_8055_(support);
            if (state.m_60819_().m_76178_()) {
               VoxelShape shape = state.m_60812_(level, support);
               double top = Double.NEGATIVE_INFINITY;

               for (AABB box : shape.m_83299_()) {
                  if (box.f_82288_ <= 0.5 && box.f_82291_ >= 0.5 && box.f_82290_ <= 0.5 && box.f_82293_ >= 0.5) {
                     top = Math.max(top, box.f_82292_);
                  }
               }

               if (Double.isFinite(top)) {
                  Vec3 feet = new Vec3(cell.m_123341_() + 0.5, support.m_123342_() + top, cell.m_123343_() + 0.5);
                  if (!(feet.f_82480_ > recorded.f_82480_ + 0.15)) {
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
