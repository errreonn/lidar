package com.lidarhorror.world;

import com.lidarhorror.horror.ModAnomalies;
import com.lidarhorror.item.ModItems;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;

public class ModGhostBlocks {
   public static final RegistryObject<GhostBlock> ISLAND = block("silent_island", GhostMaterial.ISLAND, -1.0F);
   public static final RegistryObject<GhostBlock> PLATFORM = block("arrival_stone", GhostMaterial.PLATFORM, -1.0F);
   public static final RegistryObject<GhostBlock> PEDESTAL = block("watching_pedestal", GhostMaterial.PEDESTAL, -1.0F);
   public static final RegistryObject<GhostBlock> EYE = block("ward_eye", GhostMaterial.EYE, 0.8F);
   public static final RegistryObject<GhostBlock> CORE = block("presence_core", GhostMaterial.CORE, -1.0F);
   public static final RegistryObject<GhostBlock> BRITTLE = block("brittle_membrane", GhostMaterial.BRITTLE, 0.3F);
   public static final RegistryObject<GhostBlock> SOLID = block("sealed_membrane", GhostMaterial.SOLID, 8.0F);
   public static final RegistryObject<GhostBlock> GLASS = block("transparent_membrane", GhostMaterial.GLASS, 0.5F);
   public static final RegistryObject<GhostBlock> RED = block("red_membrane", GhostMaterial.RED, 0.25F);
   public static final RegistryObject<GhostBlock> EXIT = block("return_seam", GhostMaterial.EXIT, -1.0F);
   public static final List<RegistryObject<GhostBlock>> ALL = List.of(ISLAND, PLATFORM, PEDESTAL, EYE, CORE, BRITTLE, SOLID, GLASS, RED, EXIT);

   private static RegistryObject<GhostBlock> block(String id, GhostMaterial material, float hardness) {
      RegistryObject<GhostBlock> block = ModAnomalies.BLOCKS.register(id, () -> new GhostBlock(material, hardness));
      ModItems.ITEMS.register(id, () -> new BlockItem((Block)block.get(), new Properties()));
      return block;
   }

   public static void initialize() {
   }
}
