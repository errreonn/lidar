package com.lidarhorror.horror;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TunnelNavigation {
   private List<TunnelNavigation.Waypoint> route = List.of();
   private int cursor;
   private long plannedAt = -100L;
   private BlockPos target;

   public TunnelNavigation.Waypoint next(ServerLevel level, Vec3 from, Vec3 destination, int tick) {
      BlockPos end = BlockPos.containing(destination);
      if (tick - this.plannedAt >= 12L || !end.equals(this.target)) {
         this.route = plan(level, from, destination);
         this.cursor = 0;
         this.target = end;
         this.plannedAt = tick;
      }

      while (
         this.cursor < this.route.size()
            && horizontalDistance(from, this.route.get(this.cursor).feet) < 0.055
            && Math.abs(from.y - this.route.get(this.cursor).feet.y) < 0.35
      ) {
         this.cursor++;
      }

      return this.cursor < this.route.size() ? this.route.get(this.cursor) : new TunnelNavigation.Waypoint(from, AnomalyPlacement.fitHeight(level, from, 4.65));
   }

   public int remainingWaypoints() {
      return Math.max(0, this.route.size() - this.cursor);
   }

   public void invalidate() {
      this.plannedAt = -100L;
      this.route = List.of();
      this.cursor = 0;
   }

   public static List<TunnelNavigation.Waypoint> plan(ServerLevel level, Vec3 start, Vec3 destination) {
      BlockPos origin = BlockPos.containing(start);
      BlockPos goal = BlockPos.containing(destination);
      PriorityQueue<TunnelNavigation.Node> open = new PriorityQueue<>(Comparator.comparingDouble(TunnelNavigation.Node::score));
      HashMap<Long, Double> costs = new HashMap<>();
      HashMap<Long, TunnelNavigation.Waypoint> geometry = new HashMap<>();
      TunnelNavigation.Node first = new TunnelNavigation.Node(
         origin,
         new TunnelNavigation.Waypoint(new Vec3(origin.getX() + 0.5, start.y, origin.getZ() + 0.5), 4.65F),
         0.0,
         heuristic(start, destination),
         null
      );
      open.add(first);
      costs.put(origin.asLong(), 0.0);
      TunnelNavigation.Node best = first;
      int expanded = 0;

      while (!open.isEmpty() && expanded++ < 192) {
         TunnelNavigation.Node current = open.remove();
         if (!(current.cost > costs.getOrDefault(current.cell.asLong(), Double.POSITIVE_INFINITY))) {
            if (heuristic(current.point.feet, destination) < heuristic(best.point.feet, destination)) {
               best = current;
            }

            if (horizontalDistance(current.point.feet, destination) < 0.6 && Math.abs(current.point.feet.y - destination.y) < 1.1) {
               best = current;
               break;
            }

            for (int[] direction : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
               int x = current.cell.getX() + direction[0];
               int z = current.cell.getZ() + direction[1];
               if (Math.abs(x - origin.getX()) <= 26 && Math.abs(z - origin.getZ()) <= 26) {
                  BlockPos key = new BlockPos(x, current.cell.getY(), z);
                  TunnelNavigation.Waypoint next;
                  if (geometry.containsKey(key.asLong())) {
                     next = geometry.get(key.asLong());
                  } else {
                     next = floor(level, key, current.point.feet.y);
                     geometry.put(key.asLong(), next);
                  }

                  if (next != null) {
                     BlockPos cell = BlockPos.containing(next.feet.add(0.0, 0.01, 0.0));
                     double cost = current.cost + 1.0 + Math.abs(next.feet.y - current.point.feet.y) * 0.6;
                     if (!(cost >= costs.getOrDefault(cell.asLong(), Double.POSITIVE_INFINITY))) {
                        costs.put(cell.asLong(), cost);
                        open.add(new TunnelNavigation.Node(cell, next, cost, cost + heuristic(next.feet, destination), current));
                     }
                  }
               }
            }
         }
      }

      ArrayList<TunnelNavigation.Waypoint> path = new ArrayList<>();

      for (TunnelNavigation.Node node = best; node != null; node = node.parent) {
         path.add(0, node.point);
      }

      if (path.size() > 1) {
         Vec3 firstDirection = path.get(1).feet.subtract(path.get(0).feet).multiply(1.0, 0.0, 1.0).normalize();
         Vec3 toCentre = path.get(0).feet.subtract(start).multiply(1.0, 0.0, 1.0);
         double across = Math.abs(firstDirection.x * toCentre.z - firstDirection.z * toCentre.x);
         if (toCentre.dot(firstDirection) < 0.0 && across < 0.025) {
            path.remove(0);
         }
      }

      return path;
   }

   private static TunnelNavigation.Waypoint floor(ServerLevel level, BlockPos requested, double previousY) {
      for (int offset : new int[]{0, 1, -1, -2}) {
         BlockPos support = requested.offset(0, offset - 1, 0);
         if (level.hasChunkAt(support)) {
            BlockState state = level.getBlockState(support);
            VoxelShape shape = state.getCollisionShape(level, support);
            if (!shape.isEmpty() && state.getFluidState().isEmpty()) {
               Vec3 feet = new Vec3(support.getX() + 0.5, support.getY() + shape.bounds().maxY, support.getZ() + 0.5);
               if (!(feet.y > previousY + 1.01) && !(feet.y < previousY - 2.01)) {
                  float height = AnomalyPlacement.fitHeight(level, feet, 4.65);
                  if (height > 0.0F) {
                     return new TunnelNavigation.Waypoint(feet, height);
                  }
               }
            }
         }
      }

      return null;
   }

   private static double heuristic(Vec3 a, Vec3 b) {
      return Math.abs(a.x - b.x) + Math.abs(a.z - b.z) + Math.abs(a.y - b.y) * 0.6;
   }

   private static double horizontalDistance(Vec3 a, Vec3 b) {
      return Math.hypot(a.x - b.x, a.z - b.z);
   }

   private record Node(BlockPos cell, TunnelNavigation.Waypoint point, double cost, double score, TunnelNavigation.Node parent) {
   }

   public record Waypoint(Vec3 feet, float height) {
   }
}
