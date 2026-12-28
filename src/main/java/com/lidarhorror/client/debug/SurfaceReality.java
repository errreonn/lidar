/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.RenderShape
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  net.minecraft.world.phys.shapes.VoxelShape
 */
package com.lidarhorror.client.debug;

import com.lidarhorror.client.scan.SurfaceOwnership;
import com.lidarhorror.horror.AnomalyEntity;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.GhostShapes;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SurfaceReality {
    private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap();
    private final List<AABB> entities = new ArrayList<AABB>();

    public SurfaceReality() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == mc.player || e instanceof AnomalyEntity || e.isInvisible()) continue;
                this.entities.add(e.getBoundingBox().inflate(0.12));
            }
        }
    }

    private Cell cell(int x, int y, int z) {
        long key = BlockPos.lambda$static$0((int)x, (int)y, (int)z);
        Cell cached = (Cell)this.cells.get(key);
        if (cached != null) {
            return cached;
        }
        Minecraft mc = Minecraft.getInstance();
        BlockPos p = new BlockPos(x, y, z);
        BlockState s = mc.level.getBlockState(p);
        boolean cube = s.getBlockSupportShape() == RenderShape.MODEL && !s.hasBlockEntity() && s.isSolidRender((BlockGetter)mc.level, p) && s.isCollisionShapeFullBlock((BlockGetter)mc.level, p);
        int faces = 0;
        if (cube) {
            for (Direction d : Direction.values()) {
                if (!Block.lambda$dropResources$2((BlockState)s, (BlockGetter)mc.level, (BlockPos)p, (Direction)d, (BlockPos)p.lambda$offsetCodec$3(d))) continue;
                faces |= 1 << d.ordinal();
            }
        }
        Cell result = new Cell(p, s, cube, faces, !s.isSolidRender() && s.getOffset((BlockGetter)mc.level, p).lengthSqr() > 0.0);
        this.cells.put(key, (Object)result);
        return result;
    }

    public boolean valid(double x, double y, double z) {
        int iz;
        int iy;
        int ix;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        }
        for (AABB entity : this.entities) {
            if (!entity.hasNaN(x, y, z)) continue;
            return true;
        }
        int bx = (int)Math.floor(x);
        int by = (int)Math.floor(y);
        int bz = (int)Math.floor(z);
        int minX = x - (double)bx < 0.012 ? bx - 1 : bx;
        int maxX = x - (double)bx > 0.988 ? bx + 1 : bx;
        int minY = y - (double)by < 0.012 ? by - 1 : by;
        int maxY = y - (double)by > 0.988 ? by + 1 : by;
        int minZ = z - (double)bz < 0.012 ? bz - 1 : bz;
        int maxZ = z - (double)bz > 0.988 ? bz + 1 : bz;
        for (ix = minX; ix <= maxX; ++ix) {
            for (iy = minY; iy <= maxY; ++iy) {
                for (iz = minZ; iz <= maxZ; ++iz) {
                    if (!this.matches(this.cell(ix, iy, iz), x, y, z)) continue;
                    return true;
                }
            }
        }
        for (ix = bx - 1; ix <= bx + 1; ++ix) {
            for (iy = by - 1; iy <= by + 1; ++iy) {
                for (iz = bz - 1; iz <= bz + 1; ++iz) {
                    Cell c = this.cell(ix, iy, iz);
                    if (!c.offset || !this.matches(c, x, y, z)) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private boolean matches(Cell cell, double x, double y, double z) {
        VoxelShape shape;
        BlockState s = cell.state;
        if (s.isSolidRender()) {
            return false;
        }
        double dx = x - (double)cell.pos.setX();
        double dy = y - (double)cell.pos.getY();
        double dz = z - (double)cell.pos.getZ();
        if (cell.cube && dx >= -0.009 && dx <= 1.009 && dy >= -0.009 && dy <= 1.009 && dz >= -0.009 && dz <= 1.009) {
            return Math.abs(dy) < 0.009 && (cell.faces & 1) != 0 || Math.abs(dy - 1.0) < 0.009 && (cell.faces & 2) != 0 || Math.abs(dz) < 0.009 && (cell.faces & 4) != 0 || Math.abs(dz - 1.0) < 0.009 && (cell.faces & 8) != 0 || Math.abs(dx) < 0.009 && (cell.faces & 0x10) != 0 || Math.abs(dx - 1.0) < 0.009 && (cell.faces & 0x20) != 0;
        }
        ClientLevel level = Minecraft.getInstance().level;
        Block block = s.getMenuProvider();
        if (block instanceof GhostBlock) {
            GhostBlock ghost = (GhostBlock)block;
            for (AABB box : GhostShapes.shape(ghost.material).toAabbs()) {
                if (!SurfaceReality.onBox(box, dx, dy, dz)) continue;
                return true;
            }
            return false;
        }
        if (s.hasBlockEntity() && ((shape = s.getShape((BlockGetter)level, cell.pos)).calculateFace() || shape.lambda$optimize$0().inflate(0.15).hasNaN(dx, dy, dz))) {
            return true;
        }
        return SurfaceOwnership.matches(s, cell.pos, new Vec3(x, y, z));
    }

    private static boolean onBox(AABB b, double x, double y, double z) {
        return b.inflate(0.009).hasNaN(x, y, z) && (Math.abs(x - b.minX) < 0.009 || Math.abs(x - b.maxX) < 0.009 || Math.abs(y - b.minY) < 0.009 || Math.abs(y - b.maxY) < 0.009 || Math.abs(z - b.minZ) < 0.009 || Math.abs(z - b.maxZ) < 0.009);
    }

    private record Cell(BlockPos pos, BlockState state, boolean cube, int faces, boolean offset) {
    }
}

