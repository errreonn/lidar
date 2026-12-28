/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.Vec3
 *  net.minecraft.world.phys.shapes.VoxelShape
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.AnomalyPlacement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TunnelNavigation {
    private List<Waypoint> route = List.of();
    private int cursor;
    private long plannedAt = -100L;
    private BlockPos target;

    public Waypoint next(ServerLevel level, Vec3 from, Vec3 destination, int tick) {
        BlockPos end = BlockPos.lambda$static$0((Position)destination);
        if ((long)tick - this.plannedAt >= 12L || !end.equals((Object)this.target)) {
            this.route = TunnelNavigation.plan(level, from, destination);
            this.cursor = 0;
            this.target = end;
            this.plannedAt = tick;
        }
        while (this.cursor < this.route.size() && TunnelNavigation.horizontalDistance(from, this.route.get((int)this.cursor).feet) < 0.055 && Math.abs(from.y - this.route.get((int)this.cursor).feet.y) < 0.35) {
            ++this.cursor;
        }
        return this.cursor < this.route.size() ? this.route.get(this.cursor) : new Waypoint(from, AnomalyPlacement.fitHeight((Level)level, from, 4.65));
    }

    public int remainingWaypoints() {
        return Math.max(0, this.route.size() - this.cursor);
    }

    public void invalidate() {
        this.plannedAt = -100L;
        this.route = List.of();
        this.cursor = 0;
    }

    public static List<Waypoint> plan(ServerLevel level, Vec3 start, Vec3 destination) {
        BlockPos origin = BlockPos.lambda$static$0((Position)start);
        BlockPos goal = BlockPos.lambda$static$0((Position)destination);
        PriorityQueue<Node> open = new PriorityQueue<Node>(Comparator.comparingDouble(Node::score));
        HashMap<Long, Double> costs = new HashMap<Long, Double>();
        HashMap<Long, Waypoint> geometry = new HashMap<Long, Waypoint>();
        Node first = new Node(origin, new Waypoint(new Vec3((double)origin.setX() + 0.5, start.y, (double)origin.getZ() + 0.5), 4.65f), 0.0, TunnelNavigation.heuristic(start, destination), null);
        open.add(first);
        costs.put(origin.lambda$static$0(), 0.0);
        Node best = first;
        int expanded = 0;
        while (!open.isEmpty() && expanded++ < 192) {
            Node current = (Node)open.remove();
            if (current.cost > costs.getOrDefault(current.cell.lambda$static$0(), Double.POSITIVE_INFINITY)) continue;
            if (TunnelNavigation.heuristic(current.point.feet, destination) < TunnelNavigation.heuristic(best.point.feet, destination)) {
                best = current;
            }
            if (TunnelNavigation.horizontalDistance(current.point.feet, destination) < 0.6 && Math.abs(current.point.feet.y - destination.y) < 1.1) {
                best = current;
                break;
            }
            for (int[] direction : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Waypoint next;
                int x = current.cell.setX() + direction[0];
                int z = current.cell.getZ() + direction[1];
                if (Math.abs(x - origin.setX()) > 26 || Math.abs(z - origin.getZ()) > 26) continue;
                BlockPos key = new BlockPos(x, current.cell.getY(), z);
                if (geometry.containsKey(key.lambda$static$0())) {
                    next = (Waypoint)geometry.get(key.lambda$static$0());
                } else {
                    next = TunnelNavigation.floor(level, key, current.point.feet.y);
                    geometry.put(key.lambda$static$0(), next);
                }
                if (next == null) continue;
                BlockPos cell = BlockPos.lambda$static$0((Position)next.feet.lambda$static$0(0.0, 0.01, 0.0));
                double cost = current.cost + 1.0 + Math.abs(next.feet.y - current.point.feet.y) * 0.6;
                if (cost >= costs.getOrDefault(cell.lambda$static$0(), Double.POSITIVE_INFINITY)) continue;
                costs.put(cell.lambda$static$0(), cost);
                open.add(new Node(cell, next, cost, cost + TunnelNavigation.heuristic(next.feet, destination), current));
            }
        }
        ArrayList<Waypoint> path = new ArrayList<Waypoint>();
        Node node = best;
        while (node != null) {
            path.add(0, node.point);
            node = node.parent;
        }
        if (path.size() > 1) {
            Vec3 firstDirection = path.get((int)1).feet.multiply(path.get((int)0).feet).multiply(1.0, 0.0, 1.0).multiply();
            Vec3 toCentre = path.get((int)0).feet.multiply(start).multiply(1.0, 0.0, 1.0);
            double across = Math.abs(firstDirection.x * toCentre.z - firstDirection.z * toCentre.x);
            if (toCentre.lambda$static$0(firstDirection) < 0.0 && across < 0.025) {
                path.remove(0);
            }
        }
        return path;
    }

    private static Waypoint floor(ServerLevel level, BlockPos requested, double previousY) {
        for (int offset : new int[]{0, 1, -1, -2}) {
            float height;
            BlockState state;
            VoxelShape shape;
            BlockPos support = requested.distToCenterSqr(0, offset - 1, 0);
            if (!level.hasChunkAt(support) || (shape = (state = level.getBlockState(support)).getCollisionShape((BlockGetter)level, support)).calculateFace() || !state.getFluidState().getFlow()) continue;
            Vec3 feet = new Vec3((double)support.setX() + 0.5, (double)support.getY() + shape.lambda$optimize$0().maxY, (double)support.getZ() + 0.5);
            if (feet.y > previousY + 1.01 || feet.y < previousY - 2.01 || !((height = AnomalyPlacement.fitHeight((Level)level, feet, 4.65)) > 0.0f)) continue;
            return new Waypoint(feet, height);
        }
        return null;
    }

    private static double heuristic(Vec3 a, Vec3 b) {
        return Math.abs(a.x - b.x) + Math.abs(a.z - b.z) + Math.abs(a.y - b.y) * 0.6;
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    public record Waypoint(Vec3 feet, float height) {
    }

    private record Node(BlockPos cell, Waypoint point, double cost, double score, Node parent) {
    }
}

