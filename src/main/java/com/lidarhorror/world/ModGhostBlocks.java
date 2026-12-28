/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.item.BlockItem
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.level.block.Block
 *  net.minecraftforge.registries.RegistryObject
 */
package com.lidarhorror.world;

import com.lidarhorror.horror.ModAnomalies;
import com.lidarhorror.item.ModItems;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.GhostMaterial;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;

public class ModGhostBlocks {
    public static final RegistryObject<GhostBlock> ISLAND = ModGhostBlocks.block("silent_island", GhostMaterial.ISLAND, -1.0f);
    public static final RegistryObject<GhostBlock> PLATFORM = ModGhostBlocks.block("arrival_stone", GhostMaterial.PLATFORM, -1.0f);
    public static final RegistryObject<GhostBlock> PEDESTAL = ModGhostBlocks.block("watching_pedestal", GhostMaterial.PEDESTAL, -1.0f);
    public static final RegistryObject<GhostBlock> EYE = ModGhostBlocks.block("ward_eye", GhostMaterial.EYE, 0.8f);
    public static final RegistryObject<GhostBlock> CORE = ModGhostBlocks.block("presence_core", GhostMaterial.CORE, -1.0f);
    public static final RegistryObject<GhostBlock> BRITTLE = ModGhostBlocks.block("brittle_membrane", GhostMaterial.BRITTLE, 0.3f);
    public static final RegistryObject<GhostBlock> SOLID = ModGhostBlocks.block("sealed_membrane", GhostMaterial.SOLID, 8.0f);
    public static final RegistryObject<GhostBlock> GLASS = ModGhostBlocks.block("transparent_membrane", GhostMaterial.GLASS, 0.5f);
    public static final RegistryObject<GhostBlock> RED = ModGhostBlocks.block("red_membrane", GhostMaterial.RED, 0.25f);
    public static final RegistryObject<GhostBlock> EXIT = ModGhostBlocks.block("return_seam", GhostMaterial.EXIT, -1.0f);
    public static final List<RegistryObject<GhostBlock>> ALL = List.of(ISLAND, PLATFORM, PEDESTAL, EYE, CORE, BRITTLE, SOLID, GLASS, RED, EXIT);

    private static RegistryObject<GhostBlock> block(String id, GhostMaterial material, float hardness) {
        RegistryObject block = ModAnomalies.BLOCKS.register(id, () -> new GhostBlock(material, hardness));
        ModItems.ITEMS.register(id, () -> new BlockItem((Block)block.get(), new Item.Properties()));
        return block;
    }

    public static void initialize() {
    }
}

