/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  net.minecraft.world.phys.shapes.VoxelShape
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.AnomalyPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EchoPlacement {
    public static AnomalyPlacement.Spot find(Level level, Vec3 recorded) {
        BlockPos support;
        BlockPos cell = BlockPos.lambda$static$0((Position)recorded.lambda$static$0(0.0, 0.02, 0.0));
        if (!level.hasChunkAt(cell)) {
            return null;
        }
        for (int down = 0; down <= 8 && (support = cell.south(down)).getY() >= level.getMinBuildHeight(); ++down) {
            float height;
            BlockState state = level.getBlockState(support);
            if (!state.getFluidState().getFlow()) continue;
            VoxelShape shape = state.getCollisionShape((BlockGetter)level, support);
            double top = Double.NEGATIVE_INFINITY;
            for (AABB box : shape.toAabbs()) {
                if (!(box.minX <= 0.5) || !(box.maxX >= 0.5) || !(box.minZ <= 0.5) || !(box.maxZ >= 0.5)) continue;
                top = Math.max(top, box.maxY);
            }
            if (!Double.isFinite(top)) continue;
            Vec3 feet = new Vec3((double)cell.setX() + 0.5, (double)support.getY() + top, (double)cell.getZ() + 0.5);
            if (feet.y > recorded.y + 0.15 || !((height = AnomalyPlacement.fitHeight(level, feet, 4.65f)) > 0.0f)) continue;
            return new AnomalyPlacement.Spot(feet, height, 0.0f);
        }
        return null;
    }
}

