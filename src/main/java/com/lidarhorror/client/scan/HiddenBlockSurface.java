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
   private HiddenBlockSurface.Mesh mesh = new HiddenBlockSurface.Mesh(Vec3.f_82478_, Map.of());

   public HiddenBlockSurface.Mesh prepare(ClientLevel level, Vec3 eye, double range) {
      BlockPos at = BlockPos.m_274446_(eye);
      if (level == this.world && this.center != null && this.center.m_123331_(at) < 9.0 && level.m_46467_() - this.refreshed < 3L) {
         return this.mesh;
      } else {
         this.world = level;
         this.center = at;
         this.refreshed = level.m_46467_();
         int radius = (int)Math.ceil(range) + 2;
         int minY = Math.max(level.m_141937_(), at.m_123342_() - radius);
         int maxY = Math.min(level.m_151558_() - 1, at.m_123342_() + radius);
         HashMap<Integer, HiddenBlockSurface.Vertices> groups = new HashMap<>();
         Vec3 origin = new Vec3(at.m_123341_(), at.m_123342_(), at.m_123343_());
         MutableBlockPos pos = new MutableBlockPos();

         for (int cx = at.m_123341_() - radius >> 4; cx <= at.m_123341_() + radius >> 4; cx++) {
            for (int cz = at.m_123343_() - radius >> 4; cz <= at.m_123343_() + radius >> 4; cz++) {
               LevelChunk chunk = level.m_7726_().m_62227_(cx, cz, false);
               if (chunk != null) {
                  for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                     LevelChunkSection section = chunk.m_183278_(level.m_151566_(sy));
                     if (!section.m_188008_() && section.m_63019_().m_63109_(statex -> statex.m_60734_() instanceof GhostBlock)) {
                        for (int y = Math.max(minY, sy << 4); y <= Math.min(maxY, (sy << 4) + 15); y++) {
                           for (int x = 0; x < 16; x++) {
                              for (int z = 0; z < 16; z++) {
                                 BlockState state = section.m_62982_(x, y & 15, z);
                                 if (state.m_60734_() instanceof GhostBlock ghost) {
                                    int wx = (cx << 4) + x;
                                    int wz = (cz << 4) + z;
                                    if (Math.abs(wx - at.m_123341_()) <= radius && Math.abs(wz - at.m_123343_()) <= radius) {
                                       pos.m_122178_(wx, y, wz);
                                       HiddenBlockSurface.Vertices vertices = groups.computeIfAbsent(
                                          ghost.scanCode(state), ignored -> new HiddenBlockSurface.Vertices()
                                       );
                                       if (!GhostShapes.cube(ghost.material)) {
                                          for (AABB box : GhostShapes.shape(ghost.material).m_83299_()) {
                                             for (Direction face : Direction.values()) {
                                                vertices.boxFace(wx - at.m_123341_(), y - at.m_123342_(), wz - at.m_123343_(), face, box);
                                             }
                                          }
                                       } else {
                                          for (Direction face : Direction.values()) {
                                             BlockState neighbor = level.m_8055_(pos.m_121945_(face));
                                             if (!(
                                                   neighbor.m_60734_() instanceof GhostBlock other
                                                      && GhostShapes.cube(other.material)
                                                      && !other.transparent()
                                                      && !ghost.transparent()
                                                )
                                                && (neighbor.m_60734_() instanceof GhostBlock || !neighbor.m_60804_(level, pos.m_121945_(face)))) {
                                                vertices.face(wx - at.m_123341_(), y - at.m_123342_(), wz - at.m_123343_(), face);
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
      this.mesh = new HiddenBlockSurface.Mesh(Vec3.f_82478_, Map.of());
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
               (float)(x + box.f_82288_ + p[i][0] * box.m_82362_()),
               (float)(y + box.f_82289_ + p[i][1] * box.m_82376_()),
               (float)(z + box.f_82290_ + p[i][2] * box.m_82385_())
            );
         }
      }
   }
}
