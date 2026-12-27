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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SurfaceReality {
   private final Long2ObjectOpenHashMap<SurfaceReality.Cell> cells = new Long2ObjectOpenHashMap();
   private final List<AABB> entities = new ArrayList<>();

   public SurfaceReality() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e != mc.player && !(e instanceof AnomalyEntity) && !e.isInvisible()) {
               this.entities.add(e.getBoundingBox().inflate(0.12));
            }
         }
      }
   }

   private SurfaceReality.Cell cell(int x, int y, int z) {
      long key = BlockPos.asLong(x, y, z);
      SurfaceReality.Cell cached = (SurfaceReality.Cell)this.cells.get(key);
      if (cached != null) {
         return cached;
      } else {
         Minecraft mc = Minecraft.getInstance();
         BlockPos p = new BlockPos(x, y, z);
         BlockState s = mc.level.getBlockState(p);
         boolean cube = s.getRenderShape() == RenderShape.MODEL && !s.hasBlockEntity() && s.isSolidRender(mc.level, p) && s.isCollisionShapeFullBlock(mc.level, p);
         int faces = 0;
         if (cube) {
            for (Direction d : Direction.values()) {
               if (Block.shouldRenderFace(s, mc.level, p, d, p.relative(d))) {
                  faces |= 1 << d.ordinal();
               }
            }
         }

         SurfaceReality.Cell result = new SurfaceReality.Cell(p, s, cube, faces, !s.isAir() && s.getOffset(mc.level, p).lengthSqr() > 0.0);
         this.cells.put(key, result);
         return result;
      }
   }

   public boolean valid(double x, double y, double z) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return false;
      } else {
         for (AABB entity : this.entities) {
            if (entity.contains(x, y, z)) {
               return true;
            }
         }

         int bx = (int)Math.floor(x);
         int by = (int)Math.floor(y);
         int bz = (int)Math.floor(z);
         int minX = x - bx < 0.012 ? bx - 1 : bx;
         int maxX = x - bx > 0.988 ? bx + 1 : bx;
         int minY = y - by < 0.012 ? by - 1 : by;
         int maxY = y - by > 0.988 ? by + 1 : by;
         int minZ = z - bz < 0.012 ? bz - 1 : bz;
         int maxZ = z - bz > 0.988 ? bz + 1 : bz;

         for (int ix = minX; ix <= maxX; ix++) {
            for (int iy = minY; iy <= maxY; iy++) {
               for (int iz = minZ; iz <= maxZ; iz++) {
                  if (this.matches(this.cell(ix, iy, iz), x, y, z)) {
                     return true;
                  }
               }
            }
         }

         for (int ix = bx - 1; ix <= bx + 1; ix++) {
            for (int iy = by - 1; iy <= by + 1; iy++) {
               for (int izx = bz - 1; izx <= bz + 1; izx++) {
                  SurfaceReality.Cell c = this.cell(ix, iy, izx);
                  if (c.offset && this.matches(c, x, y, z)) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private boolean matches(SurfaceReality.Cell cell, double x, double y, double z) {
      BlockState s = cell.state;
      if (s.isAir()) {
         return false;
      } else {
         double dx = x - cell.pos.getX();
         double dy = y - cell.pos.getY();
         double dz = z - cell.pos.getZ();
         if (cell.cube && dx >= -0.009 && dx <= 1.009 && dy >= -0.009 && dy <= 1.009 && dz >= -0.009 && dz <= 1.009) {
            return Math.abs(dy) < 0.009 && (cell.faces & 1) != 0
               || Math.abs(dy - 1.0) < 0.009 && (cell.faces & 2) != 0
               || Math.abs(dz) < 0.009 && (cell.faces & 4) != 0
               || Math.abs(dz - 1.0) < 0.009 && (cell.faces & 8) != 0
               || Math.abs(dx) < 0.009 && (cell.faces & 16) != 0
               || Math.abs(dx - 1.0) < 0.009 && (cell.faces & 32) != 0;
         } else {
            ClientLevel level = Minecraft.getInstance().level;
            if (s.getBlock() instanceof GhostBlock ghost) {
               for (AABB box : GhostShapes.shape(ghost.material).toAabbs()) {
                  if (onBox(box, dx, dy, dz)) {
                     return true;
                  }
               }

               return false;
            } else {
               if (s.hasBlockEntity()) {
                  VoxelShape shape = s.getShape(level, cell.pos);
                  if (shape.isEmpty() || shape.bounds().inflate(0.15).contains(dx, dy, dz)) {
                     return true;
                  }
               }

               return SurfaceOwnership.matches(s, cell.pos, new Vec3(x, y, z));
            }
         }
      }
   }

   private static boolean onBox(AABB b, double x, double y, double z) {
      return b.inflate(0.009).contains(x, y, z)
         && (
            Math.abs(x - b.minX) < 0.009
               || Math.abs(x - b.maxX) < 0.009
               || Math.abs(y - b.minY) < 0.009
               || Math.abs(y - b.maxY) < 0.009
               || Math.abs(z - b.minZ) < 0.009
               || Math.abs(z - b.maxZ) < 0.009
         );
   }

   private record Cell(BlockPos pos, BlockState state, boolean cube, int faces, boolean offset) {
   }
}
