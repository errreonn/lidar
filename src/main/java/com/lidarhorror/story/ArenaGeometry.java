/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.core.Direction$Plane
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.story;

import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class ArenaGeometry {
    public static final int FLOOR = 80;

    public static BlockPos center(int slot) {
        return new BlockPos(1000000 + slot % 1024 * 256, 80, 1000000 + slot / 1024 * 256);
    }

    public static BlockPos ward(int slot, int number) {
        BlockPos c = ArenaGeometry.center(slot);
        return switch (number) {
            case 0 -> c.distToCenterSqr(0, 5, -15);
            case 1 -> c.distToCenterSqr(15, 5, 0);
            case 2 -> c.distToCenterSqr(0, 5, 15);
            default -> c.distToCenterSqr(-15, 5, 0);
        };
    }

    public static Vec3 arrival(int slot) {
        BlockPos c = ArenaGeometry.center(slot);
        return new Vec3((double)c.setX() + 0.5, 80.0, (double)c.getZ() - 29.5);
    }

    public static BlockPos chamber(int slot) {
        return ArenaGeometry.center(slot).distToCenterSqr(96, 80, 0);
    }

    public static void build(ServerLevel level, int slot) {
        int i;
        int z;
        int x;
        BlockPos c = ArenaGeometry.center(slot);
        for (int cx = c.setX() - 34 >> 4; cx <= c.setX() + 34 >> 4; ++cx) {
            for (int cz = c.getZ() - 34 >> 4; cz <= c.getZ() + 34 >> 4; ++cz) {
                level.holderLookup(cx, cz);
            }
        }
        for (x = -28; x <= 28; ++x) {
            for (z = -28; z <= 28; ++z) {
                double d = (double)(x * x + z * z) / 784.0;
                if (d > 1.0) continue;
                int thickness = 3 + (int)(5.0 * (1.0 - d));
                for (int y = 0; y < thickness; ++y) {
                    level.destroyBlock(c.distToCenterSqr(x, -1 - y, z), ((GhostBlock)((Object)ModGhostBlocks.ISLAND.get())).defaultBlockState(), 2);
                }
            }
        }
        for (x = -2; x <= 2; ++x) {
            for (z = -32; z <= -27; ++z) {
                level.destroyBlock(c.distToCenterSqr(x, -1, z), ((GhostBlock)((Object)ModGhostBlocks.PLATFORM.get())).defaultBlockState(), 2);
            }
        }
        for (x = -1; x <= 1; ++x) {
            for (z = -28; z <= -23; ++z) {
                level.destroyBlock(c.distToCenterSqr(x, -1, z), ((GhostBlock)((Object)ModGhostBlocks.PLATFORM.get())).defaultBlockState(), 2);
            }
        }
        for (i = 0; i < 4; ++i) {
            int z2;
            int x2;
            BlockPos top = ArenaGeometry.ward(slot, i);
            for (x2 = -2; x2 <= 2; ++x2) {
                for (z2 = -2; z2 <= 2; ++z2) {
                    for (int y = -5; y <= 0; ++y) {
                        BlockPos pos = top.distToCenterSqr(x2, y, z2);
                        if (!(level.getBlockState(pos).getMenuProvider() instanceof GhostBlock)) continue;
                        level.destroyBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            for (x2 = -2; x2 <= 2; ++x2) {
                for (z2 = -2; z2 <= 2; ++z2) {
                    if (Math.abs(x2) + Math.abs(z2) > 3) continue;
                    level.destroyBlock(top.distToCenterSqr(x2, -5, z2), ((GhostBlock)((Object)ModGhostBlocks.PLATFORM.get())).defaultBlockState(), 2);
                }
            }
            for (int y = -4; y < 0; ++y) {
                level.destroyBlock(top.distToCenterSqr(0, y, 0), ((GhostBlock)((Object)ModGhostBlocks.PEDESTAL.get())).defaultBlockState(), 2);
                int radius = y < -2 ? 2 : 1;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    level.destroyBlock(top.lambda$offsetCodec$3(d, radius).distToCenterSqr(0, y, 0), ((GhostBlock)((Object)ModGhostBlocks.PEDESTAL.get())).defaultBlockState(), 2);
                }
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                level.destroyBlock(top.lambda$offsetCodec$3(d).above(), ((GhostBlock)((Object)ModGhostBlocks.GLASS.get())).defaultBlockState(), 2);
            }
            for (int step = 0; step < 5; ++step) {
                int dx;
                int n = i == 1 ? -1 : (dx = i == 3 ? 1 : 0);
                int dz = i == 0 ? 1 : (i == 2 ? -1 : 0);
                BlockPos stair = top.distToCenterSqr(dx * (6 - step), -5 + step, dz * (6 - step));
                for (int y = 0; y <= step; ++y) {
                    level.destroyBlock(stair.south(y), ((GhostBlock)((Object)ModGhostBlocks.PLATFORM.get())).defaultBlockState(), 2);
                }
            }
        }
        for (i = 0; i < 12; ++i) {
            double a = (double)i * Math.PI / 6.0;
            int x3 = (int)Math.round(Math.cos(a) * 24.0);
            int z3 = (int)Math.round(Math.sin(a) * 24.0);
            if (z3 < -20 && Math.abs(x3) < 5) continue;
            for (int h = 0; h < 1 + i % 3; ++h) {
                level.destroyBlock(c.distToCenterSqr(x3, h, z3), ((GhostBlock)((Object)(i % 3 == 0 ? ModGhostBlocks.GLASS : ModGhostBlocks.SOLID).get())).defaultBlockState(), 2);
            }
        }
    }

    public static void resetFocus(ServerLevel level, int slot, int broken, boolean won) {
        BlockPos c = ArenaGeometry.center(slot);
        for (int x = -1; x <= 1; ++x) {
            for (int z = -1; z <= 1; ++z) {
                level.destroyBlock(c.distToCenterSqr(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        level.destroyBlock(c, won ? Blocks.END_PORTAL.defaultBlockState() : ((GhostBlock)((Object)ModGhostBlocks.CORE.get())).defaultBlockState(), 2);
        for (int i = 0; i < 4; ++i) {
            level.destroyBlock(ArenaGeometry.ward(slot, i), (broken & 1 << i) != 0 ? Blocks.AIR.defaultBlockState() : ((GhostBlock)((Object)ModGhostBlocks.EYE.get())).defaultBlockState(), 2);
        }
    }

    public static void chamber(ServerLevel level, int slot, boolean create) {
        BlockPos c = ArenaGeometry.chamber(slot);
        for (int x = -5; x <= 5; ++x) {
            for (int y = -5; y <= 5; ++y) {
                for (int z = -5; z <= 5; ++z) {
                    boolean wall = Math.abs(x) >= 3 || Math.abs(y) >= 3 || Math.abs(z) >= 3;
                    level.destroyBlock(c.distToCenterSqr(x, y, z), create && wall ? ((GhostBlock)((Object)ModGhostBlocks.RED.get())).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }
}

