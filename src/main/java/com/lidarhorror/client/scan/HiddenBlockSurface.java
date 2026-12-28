/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.BlockPos$MutableBlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.core.Position
 *  net.minecraft.core.Vec3i
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.chunk.LevelChunk
 *  net.minecraft.world.level.chunk.LevelChunkSection
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.GhostShapes;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HiddenBlockSurface {
    private ClientLevel world;
    private BlockPos center;
    private long refreshed = Long.MIN_VALUE;
    private Mesh mesh = new Mesh(Vec3.ZERO, Map.of());

    public Mesh prepare(ClientLevel level, Vec3 eye, double range) {
        BlockPos at = BlockPos.lambda$static$0((Position)eye);
        if (level == this.world && this.center != null && this.center.distSqr((Vec3i)at) < 9.0 && level.getGameTime() - this.refreshed < 3L) {
            return this.mesh;
        }
        this.world = level;
        this.center = at;
        this.refreshed = level.getGameTime();
        int radius = (int)Math.ceil(range) + 2;
        int minY = Math.max(level.getMinBuildHeight(), at.getY() - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, at.getY() + radius);
        HashMap<Integer, Vertices> groups = new HashMap<Integer, Vertices>();
        Vec3 origin = new Vec3((double)at.setX(), (double)at.getY(), (double)at.getZ());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = at.setX() - radius >> 4; cx <= at.setX() + radius >> 4; ++cx) {
            for (int cz = at.getZ() - radius >> 4; cz <= at.getZ() + radius >> 4; ++cz) {
                LevelChunk chunk = level.getStarBrightness().updateChunkForced(cx, cz, false);
                if (chunk == null) continue;
                for (int sy = minY >> 4; sy <= maxY >> 4; ++sy) {
                    LevelChunkSection section = chunk.setLightCorrect(level.getSectionIndexFromSectionY(sy));
                    if (section.getNoiseBiome() || !section.getStates().pack(state -> state.getMenuProvider() instanceof GhostBlock)) continue;
                    for (int y = Math.max(minY, sy << 4); y <= Math.min(maxY, (sy << 4) + 15); ++y) {
                        for (int x = 0; x < 16; ++x) {
                            for (int z = 0; z < 16; ++z) {
                                BlockState state2 = section.fillBiomesFromNoise(x, y & 0xF, z);
                                Block block = state2.getMenuProvider();
                                if (!(block instanceof GhostBlock)) continue;
                                GhostBlock ghost = (GhostBlock)block;
                                int wx = (cx << 4) + x;
                                int wz = (cz << 4) + z;
                                if (Math.abs(wx - at.setX()) > radius || Math.abs(wz - at.getZ()) > radius) continue;
                                pos.cross(wx, y, wz);
                                Vertices vertices = groups.computeIfAbsent(ghost.scanCode(state2), ignored -> new Vertices());
                                if (!GhostShapes.cube(ghost.material)) {
                                    for (AABB box : GhostShapes.shape(ghost.material).toAabbs()) {
                                        for (Direction face : Direction.values()) {
                                            vertices.boxFace(wx - at.setX(), y - at.getY(), wz - at.getZ(), face, box);
                                        }
                                    }
                                    continue;
                                }
                                for (Direction face : Direction.values()) {
                                    BlockState neighbor = level.getBlockState(pos.lambda$offsetCodec$3(face));
                                    Block block2 = neighbor.getMenuProvider();
                                    if (block2 instanceof GhostBlock) {
                                        GhostBlock other = (GhostBlock)block2;
                                        if (GhostShapes.cube(other.material) && !other.transparent() && !ghost.transparent()) continue;
                                    }
                                    if (!(neighbor.getMenuProvider() instanceof GhostBlock) && neighbor.isSolidRender((BlockGetter)level, pos.lambda$offsetCodec$3(face))) continue;
                                    vertices.face(wx - at.setX(), y - at.getY(), wz - at.getZ(), face);
                                }
                            }
                        }
                    }
                }
            }
        }
        HashMap data = new HashMap();
        groups.forEach((id, v) -> {
            if (v.size > 0) {
                data.put(id, Arrays.copyOf(v.data, v.size));
            }
        });
        this.mesh = new Mesh(origin, Map.copyOf(data));
        return this.mesh;
    }

    public void clear() {
        this.world = null;
        this.center = null;
        this.mesh = new Mesh(Vec3.ZERO, Map.of());
    }

    public record Mesh(Vec3 origin, Map<Integer, float[]> materials) {
    }

    private static final class Vertices {
        float[] data = new float[4096];
        int size;

        private Vertices() {
        }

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
            float[][] fArrayArray;
            switch (d) {
                default: {
                    throw new IncompatibleClassChangeError();
                }
                case DOWN: {
                    float[][] fArrayArray2 = new float[4][];
                    fArrayArray2[0] = new float[]{0.0f, 0.0f, 0.0f};
                    fArrayArray2[1] = new float[]{1.0f, 0.0f, 0.0f};
                    fArrayArray2[2] = new float[]{1.0f, 0.0f, 1.0f};
                    fArrayArray = fArrayArray2;
                    fArrayArray2[3] = new float[]{0.0f, 0.0f, 1.0f};
                    break;
                }
                case UP: {
                    float[][] fArrayArray3 = new float[4][];
                    fArrayArray3[0] = new float[]{0.0f, 1.0f, 0.0f};
                    fArrayArray3[1] = new float[]{0.0f, 1.0f, 1.0f};
                    fArrayArray3[2] = new float[]{1.0f, 1.0f, 1.0f};
                    fArrayArray = fArrayArray3;
                    fArrayArray3[3] = new float[]{1.0f, 1.0f, 0.0f};
                    break;
                }
                case NORTH: {
                    float[][] fArrayArray4 = new float[4][];
                    fArrayArray4[0] = new float[]{0.0f, 0.0f, 0.0f};
                    fArrayArray4[1] = new float[]{0.0f, 1.0f, 0.0f};
                    fArrayArray4[2] = new float[]{1.0f, 1.0f, 0.0f};
                    fArrayArray = fArrayArray4;
                    fArrayArray4[3] = new float[]{1.0f, 0.0f, 0.0f};
                    break;
                }
                case SOUTH: {
                    float[][] fArrayArray5 = new float[4][];
                    fArrayArray5[0] = new float[]{0.0f, 0.0f, 1.0f};
                    fArrayArray5[1] = new float[]{1.0f, 0.0f, 1.0f};
                    fArrayArray5[2] = new float[]{1.0f, 1.0f, 1.0f};
                    fArrayArray = fArrayArray5;
                    fArrayArray5[3] = new float[]{0.0f, 1.0f, 1.0f};
                    break;
                }
                case WEST: {
                    float[][] fArrayArray6 = new float[4][];
                    fArrayArray6[0] = new float[]{0.0f, 0.0f, 0.0f};
                    fArrayArray6[1] = new float[]{0.0f, 0.0f, 1.0f};
                    fArrayArray6[2] = new float[]{0.0f, 1.0f, 1.0f};
                    fArrayArray = fArrayArray6;
                    fArrayArray6[3] = new float[]{0.0f, 1.0f, 0.0f};
                    break;
                }
                case EAST: {
                    float[][] fArrayArray7 = new float[4][];
                    fArrayArray7[0] = new float[]{1.0f, 0.0f, 0.0f};
                    fArrayArray7[1] = new float[]{1.0f, 1.0f, 0.0f};
                    fArrayArray7[2] = new float[]{1.0f, 1.0f, 1.0f};
                    fArrayArray = fArrayArray7;
                    fArrayArray7[3] = new float[]{1.0f, 0.0f, 1.0f};
                }
            }
            float[][] p = fArrayArray;
            for (int i : new int[]{0, 1, 2, 0, 2, 3}) {
                this.add((float)((double)x + box.minX + (double)p[i][0] * box.clip()), (float)((double)y + box.minY + (double)p[i][1] * box.getYsize()), (float)((double)z + box.minZ + (double)p[i][2] * box.getZsize()));
            }
        }
    }
}

