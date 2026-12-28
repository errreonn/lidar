/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.renderer.block.model.BakedQuad
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.BlockPos$MutableBlockPos
 *  net.minecraft.world.level.BlockAndTintGetter
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.block.RenderShape
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.common.Tags$Blocks
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.client.scan.PerceptionColors;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

public class SurfaceOwnership {
    private static final double TOLERANCE = 0.008;
    private static final Map<Long, List<Vec3>> FLUIDS = new HashMap<Long, List<Vec3>>();
    private static ClientLevel cachedLevel;
    private static long cachedTick;

    public static void reload() {
        FLUIDS.clear();
        cachedLevel = null;
        cachedTick = Long.MIN_VALUE;
    }

    public static boolean matches(BlockState state, BlockPos pos, Vec3 hit) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != cachedLevel || level.getGameTime() != cachedTick) {
            FLUIDS.clear();
            cachedLevel = level;
            cachedTick = level.getGameTime();
        }
        return SurfaceOwnership.candidate((BlockState)state, (BlockPos)pos, (Vec3)hit, (boolean)true).distance <= 0.008;
    }

    public static Match resolve(BlockState original, BlockPos guessed, double x, double y, double z, boolean palette) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != cachedLevel || level.getGameTime() != cachedTick) {
            FLUIDS.clear();
            cachedLevel = level;
            cachedTick = level.getGameTime();
        }
        BlockPos guess = guessed.east();
        Vec3 hit = new Vec3(x, y, z);
        if (original.isCollisionShapeFullBlock((BlockGetter)level, guess) && SurfaceOwnership.onCubeFace(guess, hit)) {
            return new Match(original, guess, false);
        }
        Candidate best = SurfaceOwnership.candidate(original, guess, hit, palette);
        if (best.distance < 2.0E-4) {
            return best.match;
        }
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; ++dy) {
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    probe.cross(guess.setX() + dx, guess.getY() + dy, guess.getZ() + dz);
                    BlockState state = level.getBlockState((BlockPos)probe);
                    if (state.isSolidRender()) continue;
                    Candidate current = SurfaceOwnership.candidate(state, (BlockPos)probe, hit, palette);
                    if (!(current.distance < best.distance)) continue;
                    best = current;
                }
            }
        }
        return best.distance <= 0.008 ? best.match : new Match(original, guess, false);
    }

    private static Candidate candidate(BlockState state, BlockPos position, Vec3 point, boolean palette) {
        ClientLevel level = Minecraft.getInstance().level;
        double distance = Double.POSITIVE_INFINITY;
        boolean fluid = false;
        if (!state.getFluidState().getFlow()) {
            long key = position.lambda$static$0();
            List vertices = FLUIDS.computeIfAbsent(key, ignored -> {
                FluidVertices result = new FluidVertices(position);
                Minecraft.getInstance().getBlockRenderer().onResourceManagerReload(position, (BlockAndTintGetter)level, (VertexConsumer)result, state, state.getFluidState());
                return result.vertices;
            });
            int i = 0;
            while (i + 3 < vertices.size()) {
                distance = Math.min(distance, SurfaceOwnership.triangleDistance(point, (Vec3)vertices.get(i), (Vec3)vertices.get(i + 1), (Vec3)vertices.get(i + 2)));
                distance = Math.min(distance, SurfaceOwnership.triangleDistance(point, (Vec3)vertices.get(i), (Vec3)vertices.get(i + 2), (Vec3)vertices.get(i + 3)));
                i += 4;
            }
            fluid = true;
        }
        if ((palette || state.lambda$getOffset$0(Tags.Blocks.ORES)) && state.getBlockSupportShape() == RenderShape.MODEL) {
            Vec3 offset = state.getOffset((BlockGetter)level, position);
            Vec3 local = point.lambda$static$1((double)position.setX() + offset.x, (double)position.getY() + offset.y, (double)position.getZ() + offset.z);
            for (BakedQuad quad : PerceptionColors.surfaceQuads(state, position)) {
                int[] data = quad.getVertices();
                int stride = data.length / 4;
                Vec3 a = SurfaceOwnership.vertex(data, 0);
                Vec3 b = SurfaceOwnership.vertex(data, stride);
                Vec3 c = SurfaceOwnership.vertex(data, 2 * stride);
                Vec3 d = SurfaceOwnership.vertex(data, 3 * stride);
                double mesh = Math.min(SurfaceOwnership.triangleDistance(local, a, b, c), SurfaceOwnership.triangleDistance(local, a, c, d));
                if (!(mesh < distance)) continue;
                distance = mesh;
                fluid = false;
            }
        }
        return new Candidate(new Match(state, position.east(), fluid), distance);
    }

    private static boolean onCubeFace(BlockPos pos, Vec3 hit) {
        double x = hit.x - (double)pos.setX();
        double y = hit.y - (double)pos.getY();
        double z = hit.z - (double)pos.getZ();
        return x >= -0.008 && x <= 1.008 && y >= -0.008 && y <= 1.008 && z >= -0.008 && z <= 1.008 && (Math.abs(x) < 0.008 || Math.abs(x - 1.0) < 0.008 || Math.abs(y) < 0.008 || Math.abs(y - 1.0) < 0.008 || Math.abs(z) < 0.008 || Math.abs(z - 1.0) < 0.008);
    }

    private static double triangleDistance(Vec3 p, Vec3 a, Vec3 b, Vec3 c) {
        double cross;
        double bb;
        Vec3 ab = b.multiply(a);
        Vec3 ac = c.multiply(a);
        Vec3 ap = p.multiply(a);
        Vec3 normal = ab.z(ac);
        double length = normal.length();
        if (length < 1.0E-10) {
            return Double.POSITIVE_INFINITY;
        }
        double distance = Math.abs(ap.lambda$static$0(normal)) / length;
        if (distance > 0.008) {
            return Double.POSITIVE_INFINITY;
        }
        double aa = ab.lambda$static$0(ab);
        double det = aa * (bb = ac.lambda$static$0(ac)) - (cross = ab.lambda$static$0(ac)) * cross;
        if (det < 1.0E-12) {
            return Double.POSITIVE_INFINITY;
        }
        double u = (bb * ap.lambda$static$0(ab) - cross * ap.lambda$static$0(ac)) / det;
        double v = (aa * ap.lambda$static$0(ac) - cross * ap.lambda$static$0(ab)) / det;
        return u >= -0.004 && v >= -0.004 && u + v <= 1.004 ? distance : Double.POSITIVE_INFINITY;
    }

    private static Vec3 vertex(int[] data, int at) {
        return new Vec3((double)Float.intBitsToFloat(data[at]), (double)Float.intBitsToFloat(data[at + 1]), (double)Float.intBitsToFloat(data[at + 2]));
    }

    static {
        cachedTick = Long.MIN_VALUE;
    }

    private record Candidate(Match match, double distance) {
    }

    public record Match(BlockState state, BlockPos pos, boolean fluid) {
    }

    private static final class FluidVertices
    implements VertexConsumer {
        final List<Vec3> vertices = new ArrayList<Vec3>();
        final int sectionX;
        final int sectionY;
        final int sectionZ;
        double x;
        double y;
        double z;

        FluidVertices(BlockPos pos) {
            this.sectionX = pos.setX() & 0xFFFFFFF0;
            this.sectionY = pos.getY() & 0xFFFFFFF0;
            this.sectionZ = pos.getZ() & 0xFFFFFFF0;
        }

        public VertexConsumer vertex(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        public VertexConsumer vertex(int r, int g, int b, int a) {
            return this;
        }

        public VertexConsumer vertex(float u, float v) {
            return this;
        }

        public VertexConsumer vertex(int u, int v) {
            return this;
        }

        public VertexConsumer defaultColor(int u, int v) {
            return this;
        }

        public VertexConsumer vertex(float x, float y, float z) {
            return this;
        }

        public void endVertex() {
            this.vertices.add(new Vec3(this.x + (double)this.sectionX, this.y + (double)this.sectionY, this.z + (double)this.sectionZ));
        }

        public void defaultColor(int r, int g, int b, int a) {
        }

        public void unsetDefaultColor() {
        }
    }
}

