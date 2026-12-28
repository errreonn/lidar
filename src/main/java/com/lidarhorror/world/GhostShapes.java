/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.phys.shapes.Shapes
 *  net.minecraft.world.phys.shapes.VoxelShape
 */
package com.lidarhorror.world;

import com.lidarhorror.world.GhostMaterial;
import java.util.EnumMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GhostShapes {
    private static final EnumMap<GhostMaterial, VoxelShape> SHAPES = new EnumMap(GhostMaterial.class);

    private static VoxelShape boxes(double[][] boxes) {
        VoxelShape result = Shapes.lambda$joinIsNotEmpty$1();
        for (double[] b : boxes) {
            result = Shapes.lambda$joinIsNotEmpty$1((VoxelShape)result, (VoxelShape)Block.lambda$dropResources$2((double)b[0], (double)b[1], (double)b[2], (double)b[3], (double)b[4], (double)b[5]));
        }
        return result.optimize();
    }

    public static VoxelShape shape(GhostMaterial material) {
        return SHAPES.get((Object)material);
    }

    public static boolean cube(GhostMaterial material) {
        return material == GhostMaterial.ISLAND || material == GhostMaterial.PLATFORM || material == GhostMaterial.RED;
    }

    static {
        for (GhostMaterial material : GhostMaterial.values()) {
            SHAPES.put(material, Shapes.faceShapeOccludes());
        }
        SHAPES.put(GhostMaterial.PEDESTAL, GhostShapes.boxes(new double[][]{{0.0, 0.0, 0.0, 16.0, 2.0, 16.0}, {1.0, 14.0, 1.0, 15.0, 16.0, 15.0}, {5.0, 2.0, 5.0, 11.0, 14.0, 11.0}, {1.0, 2.0, 1.0, 4.0, 11.0, 4.0}, {12.0, 5.0, 1.0, 15.0, 14.0, 4.0}, {1.0, 5.0, 12.0, 4.0, 14.0, 15.0}, {12.0, 2.0, 12.0, 15.0, 11.0, 15.0}, {3.0, 6.0, 3.0, 13.0, 9.0, 13.0}}));
        VoxelShape eye = Shapes.lambda$joinIsNotEmpty$1();
        for (int row = 0; row < 8; ++row) {
            double ny = ((double)row + 0.5 - 4.0) / 4.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - ny * ny));
            eye = Shapes.lambda$joinIsNotEmpty$1((VoxelShape)eye, (VoxelShape)Block.lambda$dropResources$2((double)(8.0 - 8.0 * r), (double)(row * 2), (double)(8.0 - 6.0 * r), (double)(8.0 + 8.0 * r), (double)(row * 2 + 2), (double)(8.0 + 6.0 * r)));
        }
        eye = Shapes.lambda$joinIsNotEmpty$1((VoxelShape)eye, (VoxelShape[])new VoxelShape[]{Block.lambda$dropResources$2((double)5.0, (double)5.0, (double)0.0, (double)11.0, (double)11.0, (double)4.0), Block.lambda$dropResources$2((double)0.0, (double)7.0, (double)5.0, (double)16.0, (double)9.0, (double)11.0)});
        SHAPES.put(GhostMaterial.EYE, eye.optimize());
        SHAPES.put(GhostMaterial.CORE, GhostShapes.boxes(new double[][]{{5.0, 0.0, 5.0, 11.0, 16.0, 11.0}, {0.0, 5.0, 5.0, 16.0, 11.0, 11.0}, {5.0, 5.0, 0.0, 11.0, 11.0, 16.0}, {3.0, 3.0, 3.0, 13.0, 13.0, 13.0}, {0.0, 0.0, 0.0, 3.0, 8.0, 3.0}, {13.0, 8.0, 13.0, 16.0, 16.0, 16.0}, {1.0, 12.0, 11.0, 5.0, 16.0, 15.0}, {11.0, 0.0, 1.0, 15.0, 4.0, 5.0}}));
        SHAPES.put(GhostMaterial.BRITTLE, GhostShapes.boxes(new double[][]{{0.0, 0.0, 1.0, 4.0, 16.0, 5.0}, {6.0, 0.0, 7.0, 9.0, 13.0, 11.0}, {12.0, 2.0, 11.0, 16.0, 16.0, 15.0}, {0.0, 4.0, 3.0, 16.0, 7.0, 13.0}, {2.0, 11.0, 0.0, 14.0, 14.0, 16.0}}));
        SHAPES.put(GhostMaterial.SOLID, GhostShapes.boxes(new double[][]{{0.0, 0.0, 0.0, 5.0, 16.0, 5.0}, {11.0, 0.0, 11.0, 16.0, 16.0, 16.0}, {0.0, 6.0, 0.0, 16.0, 11.0, 16.0}, {3.0, 0.0, 3.0, 13.0, 4.0, 13.0}, {3.0, 12.0, 3.0, 13.0, 16.0, 13.0}, {5.0, 3.0, 5.0, 11.0, 13.0, 11.0}}));
        SHAPES.put(GhostMaterial.GLASS, GhostShapes.boxes(new double[][]{{0.0, 0.0, 6.0, 3.0, 16.0, 10.0}, {13.0, 0.0, 6.0, 16.0, 16.0, 10.0}, {0.0, 13.0, 6.0, 16.0, 16.0, 10.0}, {2.0, 1.0, 7.0, 14.0, 13.0, 9.0}}));
        SHAPES.put(GhostMaterial.EXIT, GhostShapes.boxes(new double[][]{{0.0, 0.0, 5.0, 3.0, 16.0, 11.0}, {13.0, 0.0, 5.0, 16.0, 16.0, 11.0}, {0.0, 13.0, 5.0, 16.0, 16.0, 11.0}, {5.0, 4.0, 6.0, 11.0, 12.0, 10.0}, {3.0, 0.0, 6.0, 13.0, 2.0, 10.0}}));
    }
}

