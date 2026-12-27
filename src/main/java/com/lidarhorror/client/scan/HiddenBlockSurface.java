package com.lidarhorror.client.scan;

import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.GhostShapes;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HiddenBlockSurface {
   private ClientLevel world;
   private BlockPos center;
   private long refreshed = Long.MIN_VALUE;
   private HiddenBlockSurface.Mesh mesh = new HiddenBlockSurface.Mesh(Vec3.ZERO, Map.of());

   public HiddenBlockSurface.Mesh prepare(ClientLevel level, Vec3 eye, double range) {
      BlockPos at = BlockPos.containing(eye);
      if (level == this.world && this.center != null && this.center.distSqr(at) < 9.0 && level.getGameTime() - this.refreshed < 3L) {
         return this.mesh;
      } else {
         this.world = level;
         this.center = at;
         this.refreshed = level.getGameTime();
         int radius = (int)Math.ceil(range) + 2;
         int minY = Math.max(level.getMinBuildHeight(), at.getY() - radius);
         int maxY = Math.min(level.getMaxBuildHeight() - 1, at.getY() + radius);
         HashMap<Integer, HiddenBlockSurface.Vertices> groups = new HashMap<>();
         Vec3 origin = new Vec3(at.getX(), at.getY(), at.getZ());
         MutableBlockPos pos = new MutableBlockPos();

         for (int cx = at.getX() - radius >> 4; cx <= at.getX() + radius >> 4; cx++) {
            for (int cz = at.getZ() - radius >> 4; cz <= at.getZ() + radius >> 4; cz++) {
               LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
               if (chunk != null) {
                  for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                     LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
                     if (!section.hasOnlyAir() && section.getStates().maybeHas(statex -> statex.getBlock() instanceof GhostBlock)) {
                        for (int y = Math.max(minY, sy << 4); y <= Math.min(maxY, (sy << 4) + 15); y++) {
                           for (int x = 0; x < 16; x++) {
                              for (int z = 0; z < 16; z++) {
                                 BlockState state = section.getBlockState(x, y & 15, z);
                                 if (state.getBlock() instanceof GhostBlock ghost) {
                                    int wx = (cx << 4) + x;
                                    int wz = (cz << 4) + z;
                                    if (Math.abs(wx - at.getX()) <= radius && Math.abs(wz - at.getZ()) <= radius) {
                                       pos.set(wx, y, wz);
                                       HiddenBlockSurface.Vertices vertices = groups.computeIfAbsent(
                                          ghost.scanCode(state), ignored -> new HiddenBlockSurface.Vertices()
                                       );
                                       if (!GhostShapes.cube(ghost.material)) {
                                          for (AABB box : GhostShapes.shape(ghost.material).toAabbs()) {
                                             for (Direction face : Direction.values()) {
                                                vertices.boxFace(wx - at.getX(), y - at.getY(), wz - at.getZ(), face, box);
                                             }
                                          }
                                       } else {
                                          for (Direction face : Direction.values()) {
                                             BlockState neighbor = level.getBlockState(pos.relative(face));
                                             if (!(
                                                   neighbor.getBlock() instanceof GhostBlock other
                                                      && GhostShapes.cube(other.material)
                                                      && !other.transparent()
                                                      && !ghost.transparent()
                                                )
                                                && (neighbor.getBlock() instanceof GhostBlock || !neighbor.isSolidRender(level, pos.relative(face)))) {
                                                vertices.face(wx - at.getX(), y - at.getY(), wz - at.getZ(), face);
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         HashMap<Integer, float[]> data = new HashMap<>();
         groups.forEach((id, v) -> {
            if (v.size > 0) {
               data.put(id, Arrays.copyOf(v.data, v.size));
            }
         });
         return this.mesh = new HiddenBlockSurface.Mesh(origin, Map.copyOf(data));
      }
   }

   public void clear() {
      this.world = null;
      this.center = null;
      this.mesh = new HiddenBlockSurface.Mesh(Vec3.ZERO, Map.of());
   }

   public record Mesh(Vec3 origin, Map<Integer, float[]> materials) {
   }

   private static final class Vertices {
      float[] data = new float[4096];
      int size;

      void add(float x, float y, float z) {
         if (this.size + 3 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         this.data[this.size++] = x;
         this.data[this.size++] = y;
         this.data[this.size++] = z;
      }

      void face(float x, float y, float z, Direction d) {
         this.boxFace(x, y, z, d, new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0));
      }

      void boxFace(float x, float y, float z, Direction d, AABB box) {
         float[][] p = switch (d) {
            case DOWN -> new float[][]{{0.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 1.0F}, {0.0F, 0.0F, 1.0F}};
            case UP -> new float[][]{{0.0F, 1.0F, 0.0F}, {0.0F, 1.0F, 1.0F}, {1.0F, 1.0F, 1.0F}, {1.0F, 1.0F, 0.0F}};
            case NORTH -> new float[][]{{0.0F, 0.0F, 0.0F}, {0.0F, 1.0F, 0.0F}, {1.0F, 1.0F, 0.0F}, {1.0F, 0.0F, 0.0F}};
            case SOUTH -> new float[][]{{0.0F, 0.0F, 1.0F}, {1.0F, 0.0F, 1.0F}, {1.0F, 1.0F, 1.0F}, {0.0F, 1.0F, 1.0F}};
            case WEST -> new float[][]{{0.0F, 0.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 1.0F, 1.0F}, {0.0F, 1.0F, 0.0F}};
            case EAST -> new float[][]{{1.0F, 0.0F, 0.0F}, {1.0F, 1.0F, 0.0F}, {1.0F, 1.0F, 1.0F}, {1.0F, 0.0F, 1.0F}};
            default -> throw new IncompatibleClassChangeError();
         };

         for (int i : new int[]{0, 1, 2, 0, 2, 3}) {
            this.add(
               (float)(x + box.minX + p[i][0] * box.getXsize()),
               (float)(y + box.minY + p[i][1] * box.getYsize()),
               (float)(z + box.minZ + p[i][2] * box.getZsize())
            );
         }
      }
   }
}
