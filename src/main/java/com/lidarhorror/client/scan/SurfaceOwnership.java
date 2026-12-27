package com.lidarhorror.client.scan;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.Blocks;

public class SurfaceOwnership {
   private static final double TOLERANCE = 0.008;
   private static final Map<Long, List<Vec3>> FLUIDS = new HashMap<>();
   private static ClientLevel cachedLevel;
   private static long cachedTick = Long.MIN_VALUE;

   public static void reload() {
      FLUIDS.clear();
      cachedLevel = null;
      cachedTick = Long.MIN_VALUE;
   }

   public static boolean matches(BlockState state, BlockPos pos, Vec3 hit) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != cachedLevel || level.m_46467_() != cachedTick) {
         FLUIDS.clear();
         cachedLevel = level;
         cachedTick = level.m_46467_();
      }

      return candidate(state, pos, hit, true).distance <= 0.008;
   }

   public static SurfaceOwnership.Match resolve(BlockState original, BlockPos guessed, double x, double y, double z, boolean palette) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != cachedLevel || level.m_46467_() != cachedTick) {
         FLUIDS.clear();
         cachedLevel = level;
         cachedTick = level.m_46467_();
      }

      BlockPos guess = guessed.m_7949_();
      Vec3 hit = new Vec3(x, y, z);
      if (original.m_60838_(level, guess) && onCubeFace(guess, hit)) {
         return new SurfaceOwnership.Match(original, guess, false);
      } else {
         SurfaceOwnership.Candidate best = candidate(original, guess, hit, palette);
         if (best.distance < 2.0E-4) {
            return best.match;
         } else {
            MutableBlockPos probe = new MutableBlockPos();

            for (int dy = -1; dy <= 1; dy++) {
               for (int dx = -1; dx <= 1; dx++) {
                  for (int dz = -1; dz <= 1; dz++) {
                     if (dx != 0 || dy != 0 || dz != 0) {
                        probe.m_122178_(guess.m_123341_() + dx, guess.m_123342_() + dy, guess.m_123343_() + dz);
                        BlockState state = level.m_8055_(probe);
                        if (!state.m_60795_()) {
                           SurfaceOwnership.Candidate current = candidate(state, probe, hit, palette);
                           if (current.distance < best.distance) {
                              best = current;
                           }
                        }
                     }
                  }
               }
            }

            return best.distance <= 0.008 ? best.match : new SurfaceOwnership.Match(original, guess, false);
         }
      }
   }

   private static SurfaceOwnership.Candidate candidate(BlockState state, BlockPos position, Vec3 point, boolean palette) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      double distance = Double.POSITIVE_INFINITY;
      boolean fluid = false;
      if (!state.m_60819_().m_76178_()) {
         long key = position.m_121878_();
         List<Vec3> vertices = FLUIDS.computeIfAbsent(key, ignored -> {
            SurfaceOwnership.FluidVertices result = new SurfaceOwnership.FluidVertices(position);
            Minecraft.m_91087_().m_91289_().m_234363_(position, level, result, state, state.m_60819_());
            return result.vertices;
         });

         for (int i = 0; i + 3 < vertices.size(); i += 4) {
            distance = Math.min(distance, triangleDistance(point, vertices.get(i), vertices.get(i + 1), vertices.get(i + 2)));
            distance = Math.min(distance, triangleDistance(point, vertices.get(i), vertices.get(i + 2), vertices.get(i + 3)));
         }

         fluid = true;
      }

      if ((palette || state.m_204336_(Blocks.ORES)) && state.m_60799_() == RenderShape.MODEL) {
         Vec3 offset = state.m_60824_(level, position);
         Vec3 local = point.m_82492_(position.m_123341_() + offset.f_82479_, position.m_123342_() + offset.f_82480_, position.m_123343_() + offset.f_82481_);

         for (BakedQuad quad : PerceptionColors.surfaceQuads(state, position)) {
            int[] data = quad.m_111303_();
            int stride = data.length / 4;
            Vec3 a = vertex(data, 0);
            Vec3 b = vertex(data, stride);
            Vec3 c = vertex(data, 2 * stride);
            Vec3 d = vertex(data, 3 * stride);
            double mesh = Math.min(triangleDistance(local, a, b, c), triangleDistance(local, a, c, d));
            if (mesh < distance) {
               distance = mesh;
               fluid = false;
            }
         }
      }

      return new SurfaceOwnership.Candidate(new SurfaceOwnership.Match(state, position.m_7949_(), fluid), distance);
   }

   private static boolean onCubeFace(BlockPos pos, Vec3 hit) {
      double x = hit.f_82479_ - pos.m_123341_();
      double y = hit.f_82480_ - pos.m_123342_();
      double z = hit.f_82481_ - pos.m_123343_();
      return x >= -0.008
         && x <= 1.008
         && y >= -0.008
         && y <= 1.008
         && z >= -0.008
         && z <= 1.008
         && (
            Math.abs(x) < 0.008
               || Math.abs(x - 1.0) < 0.008
               || Math.abs(y) < 0.008
               || Math.abs(y - 1.0) < 0.008
               || Math.abs(z) < 0.008
               || Math.abs(z - 1.0) < 0.008
         );
   }

   private static double triangleDistance(Vec3 p, Vec3 a, Vec3 b, Vec3 c) {
      Vec3 ab = b.m_82546_(a);
      Vec3 ac = c.m_82546_(a);
      Vec3 ap = p.m_82546_(a);
      Vec3 normal = ab.m_82537_(ac);
      double length = normal.m_82553_();
      if (length < 1.0E-10) {
         return Double.POSITIVE_INFINITY;
      } else {
         double distance = Math.abs(ap.m_82526_(normal)) / length;
         if (distance > 0.008) {
            return Double.POSITIVE_INFINITY;
         } else {
            double aa = ab.m_82526_(ab);
            double bb = ac.m_82526_(ac);
            double cross = ab.m_82526_(ac);
            double det = aa * bb - cross * cross;
            if (det < 1.0E-12) {
               return Double.POSITIVE_INFINITY;
            } else {
               double u = (bb * ap.m_82526_(ab) - cross * ap.m_82526_(ac)) / det;
               double v = (aa * ap.m_82526_(ac) - cross * ap.m_82526_(ab)) / det;
               return u >= -0.004 && v >= -0.004 && u + v <= 1.004 ? distance : Double.POSITIVE_INFINITY;
            }
         }
      }
   }

   private static Vec3 vertex(int[] data, int at) {
      return new Vec3(Float.intBitsToFloat(data[at]), Float.intBitsToFloat(data[at + 1]), Float.intBitsToFloat(data[at + 2]));
   }

   private record Candidate(SurfaceOwnership.Match match, double distance) {
   }

   private static final class FluidVertices implements VertexConsumer {
      final List<Vec3> vertices = new ArrayList<>();
      final int sectionX;
      final int sectionY;
      final int sectionZ;
      double x;
      double y;
      double z;

      FluidVertices(BlockPos pos) {
         this.sectionX = pos.m_123341_() & -16;
         this.sectionY = pos.m_123342_() & -16;
         this.sectionZ = pos.m_123343_() & -16;
      }

      public VertexConsumer m_5483_(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public VertexConsumer m_6122_(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer m_7421_(float u, float v) {
         return this;
      }

      public VertexConsumer m_7122_(int u, int v) {
         return this;
      }

      public VertexConsumer m_7120_(int u, int v) {
         return this;
      }

      public VertexConsumer m_5601_(float x, float y, float z) {
         return this;
      }

      public void m_5752_() {
         this.vertices.add(new Vec3(this.x + this.sectionX, this.y + this.sectionY, this.z + this.sectionZ));
      }

      public void m_7404_(int r, int g, int b, int a) {
      }

      public void m_141991_() {
      }
   }

   public record Match(BlockState state, BlockPos pos, boolean fluid) {
   }
}
