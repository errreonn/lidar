package com.lidarhorror.world;

import java.util.EnumMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GhostShapes {
   private static final EnumMap<GhostMaterial, VoxelShape> SHAPES = new EnumMap<>(GhostMaterial.class);

   private static VoxelShape boxes(double[][] boxes) {
      VoxelShape result = Shapes.empty();

      for (double[] b : boxes) {
         result = Shapes.or(result, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
      }

      return result.optimize();
   }

   public static VoxelShape shape(GhostMaterial material) {
      return SHAPES.get(material);
   }

   public static boolean cube(GhostMaterial material) {
      return material == GhostMaterial.ISLAND || material == GhostMaterial.PLATFORM || material == GhostMaterial.RED;
   }

   static {
      for (GhostMaterial material : GhostMaterial.values()) {
         SHAPES.put(material, Shapes.block());
      }

      SHAPES.put(
         GhostMaterial.PEDESTAL,
         boxes(
            new double[][]{
               {0.0, 0.0, 0.0, 16.0, 2.0, 16.0},
               {1.0, 14.0, 1.0, 15.0, 16.0, 15.0},
               {5.0, 2.0, 5.0, 11.0, 14.0, 11.0},
               {1.0, 2.0, 1.0, 4.0, 11.0, 4.0},
               {12.0, 5.0, 1.0, 15.0, 14.0, 4.0},
               {1.0, 5.0, 12.0, 4.0, 14.0, 15.0},
               {12.0, 2.0, 12.0, 15.0, 11.0, 15.0},
               {3.0, 6.0, 3.0, 13.0, 9.0, 13.0}
            }
         )
      );
      VoxelShape eye = Shapes.empty();

      for (int row = 0; row < 8; row++) {
         double ny = (row + 0.5 - 4.0) / 4.0;
         double r = Math.sqrt(Math.max(0.0, 1.0 - ny * ny));
         eye = Shapes.or(eye, Block.box(8.0 - 8.0 * r, row * 2, 8.0 - 6.0 * r, 8.0 + 8.0 * r, row * 2 + 2, 8.0 + 6.0 * r));
      }

      eye = Shapes.or(eye, new VoxelShape[]{Block.box(5.0, 5.0, 0.0, 11.0, 11.0, 4.0), Block.box(0.0, 7.0, 5.0, 16.0, 9.0, 11.0)});
      SHAPES.put(GhostMaterial.EYE, eye.optimize());
      SHAPES.put(
         GhostMaterial.CORE,
         boxes(
            new double[][]{
               {5.0, 0.0, 5.0, 11.0, 16.0, 11.0},
               {0.0, 5.0, 5.0, 16.0, 11.0, 11.0},
               {5.0, 5.0, 0.0, 11.0, 11.0, 16.0},
               {3.0, 3.0, 3.0, 13.0, 13.0, 13.0},
               {0.0, 0.0, 0.0, 3.0, 8.0, 3.0},
               {13.0, 8.0, 13.0, 16.0, 16.0, 16.0},
               {1.0, 12.0, 11.0, 5.0, 16.0, 15.0},
               {11.0, 0.0, 1.0, 15.0, 4.0, 5.0}
            }
         )
      );
      SHAPES.put(
         GhostMaterial.BRITTLE,
         boxes(
            new double[][]{
               {0.0, 0.0, 1.0, 4.0, 16.0, 5.0},
               {6.0, 0.0, 7.0, 9.0, 13.0, 11.0},
               {12.0, 2.0, 11.0, 16.0, 16.0, 15.0},
               {0.0, 4.0, 3.0, 16.0, 7.0, 13.0},
               {2.0, 11.0, 0.0, 14.0, 14.0, 16.0}
            }
         )
      );
      SHAPES.put(
         GhostMaterial.SOLID,
         boxes(
            new double[][]{
               {0.0, 0.0, 0.0, 5.0, 16.0, 5.0},
               {11.0, 0.0, 11.0, 16.0, 16.0, 16.0},
               {0.0, 6.0, 0.0, 16.0, 11.0, 16.0},
               {3.0, 0.0, 3.0, 13.0, 4.0, 13.0},
               {3.0, 12.0, 3.0, 13.0, 16.0, 13.0},
               {5.0, 3.0, 5.0, 11.0, 13.0, 11.0}
            }
         )
      );
      SHAPES.put(
         GhostMaterial.GLASS,
         boxes(
            new double[][]{
               {0.0, 0.0, 6.0, 3.0, 16.0, 10.0}, {13.0, 0.0, 6.0, 16.0, 16.0, 10.0}, {0.0, 13.0, 6.0, 16.0, 16.0, 10.0}, {2.0, 1.0, 7.0, 14.0, 13.0, 9.0}
            }
         )
      );
      SHAPES.put(
         GhostMaterial.EXIT,
         boxes(
            new double[][]{
               {0.0, 0.0, 5.0, 3.0, 16.0, 11.0},
               {13.0, 0.0, 5.0, 16.0, 16.0, 11.0},
               {0.0, 13.0, 5.0, 16.0, 16.0, 11.0},
               {5.0, 4.0, 6.0, 11.0, 12.0, 10.0},
               {3.0, 0.0, 6.0, 13.0, 2.0, 10.0}
            }
         )
      );
   }
}
