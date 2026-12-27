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
      BlockPos end = BlockPos.m_274446_(destination);
      if (tick - this.plannedAt >= 12L || !end.equals(this.target)) {
         this.route = plan(level, from, destination);
         this.cursor = 0;
         this.target = end;
         this.plannedAt = tick;
      }

      while (
         this.cursor < this.route.size()
            && horizontalDistance(from, this.route.get(this.cursor).feet) < 0.055
            && Math.abs(from.f_82480_ - this.route.get(this.cursor).feet.f_82480_) < 0.35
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
      BlockPos origin = BlockPos.m_274446_(start);
      BlockPos goal = BlockPos.m_274446_(destination);
      PriorityQueue<TunnelNavigation.Node> open = new PriorityQueue<>(Comparator.comparingDouble(TunnelNavigation.Node::score));
      HashMap<Long, Double> costs = new HashMap<>();
      HashMap<Long, TunnelNavigation.Waypoint> geometry = new HashMap<>();
      TunnelNavigation.Node first = new TunnelNavigation.Node(
         origin,
         new TunnelNavigation.Waypoint(new Vec3(origin.m_123341_() + 0.5, start.f_82480_, origin.m_123343_() + 0.5), 4.65F),
         0.0,
         heuristic(start, destination),
         null
      );
      open.add(first);
      costs.put(origin.m_121878_(), 0.0);
      TunnelNavigation.Node best = first;
      int expanded = 0;

      while (!open.isEmpty() && expanded++ < 192) {
         TunnelNavigation.Node current = open.remove();
         if (!(current.cost > costs.getOrDefault(current.cell.m_121878_(), Double.POSITIVE_INFINITY))) {
            if (heuristic(current.point.feet, destination) < heuristic(best.point.feet, destination)) {
               best = current;
            }

            if (horizontalDistance(current.point.feet, destination) < 0.6 && Math.abs(current.point.feet.f_82480_ - destination.f_82480_) < 1.1) {
               best = current;
               break;
            }

            for (int[] direction : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
               int x = current.cell.m_123341_() + direction[0];
               int z = current.cell.m_123343_() + direction[1];
               if (Math.abs(x - origin.m_123341_()) <= 26 && Math.abs(z - origin.m_123343_()) <= 26) {
                  BlockPos key = new BlockPos(x, current.cell.m_123342_(), z);
                  TunnelNavigation.Waypoint next;
                  if (geometry.containsKey(key.m_121878_())) {
                     next = geometry.get(key.m_121878_());
                  } else {
                     next = floor(level, key, current.point.feet.f_82480_);
                     geometry.put(key.m_121878_(), next);
                  }

                  if (next != null) {
                     BlockPos cell = BlockPos.m_274446_(next.feet.m_82520_(0.0, 0.01, 0.0));
                     double cost = current.cost + 1.0 + Math.abs(next.feet.f_82480_ - current.point.feet.f_82480_) * 0.6;
                     if (!(cost >= costs.getOrDefault(cell.m_121878_(), Double.POSITIVE_INFINITY))) {
                        costs.put(cell.m_121878_(), cost);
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
         Vec3 firstDirection = path.get(1).feet.m_82546_(path.get(0).feet).m_82542_(1.0, 0.0, 1.0).m_82541_();
         Vec3 toCentre = path.get(0).feet.m_82546_(start).m_82542_(1.0, 0.0, 1.0);
         double across = Math.abs(firstDirection.f_82479_ * toCentre.f_82481_ - firstDirection.f_82481_ * toCentre.f_82479_);
         if (toCentre.m_82526_(firstDirection) < 0.0 && across < 0.025) {
            path.remove(0);
         }
      }

      return path;
   }

   private static TunnelNavigation.Waypoint floor(ServerLevel level, BlockPos requested, double previousY) {
      for (int offset : new int[]{0, 1, -1, -2}) {
         BlockPos support = requested.m_7918_(0, offset - 1, 0);
         if (level.m_46805_(support)) {
            BlockState state = level.m_8055_(support);
            VoxelShape shape = state.m_60812_(level, support);
            if (!shape.m_83281_() && state.m_60819_().m_76178_()) {
               Vec3 feet = new Vec3(support.m_123341_() + 0.5, support.m_123342_() + shape.m_83215_().f_82292_, support.m_123343_() + 0.5);
               if (!(feet.f_82480_ > previousY + 1.01) && !(feet.f_82480_ < previousY - 2.01)) {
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
      return Math.abs(a.f_82479_ - b.f_82479_) + Math.abs(a.f_82481_ - b.f_82481_) + Math.abs(a.f_82480_ - b.f_82480_) * 0.6;
   }

   private static double horizontalDistance(Vec3 a, Vec3 b) {
      return Math.hypot(a.f_82479_ - b.f_82479_, a.f_82481_ - b.f_82481_);
   }

   private record Node(BlockPos cell, TunnelNavigation.Waypoint point, double cost, double score, TunnelNavigation.Node parent) {
   }

   public record Waypoint(Vec3 feet, float height) {
   }
}
