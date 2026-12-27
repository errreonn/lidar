package com.lidarhorror.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Черновая карта: лаборатория и три локации с картами в сундуках. */
final class MapBuilder {
    static void build(ServerLevel level, BlockPos origin) {
        // Лаборатория со сканером.
        room(level, origin, 7, 5, Blocks.SMOOTH_STONE);
        chest(level, origin.offset(0, 1, -5), "scanner", "scanner");
        // Шахта.
        BlockPos mine = origin.offset(50, 0, 0);
        room(level, mine, 4, 4, Blocks.COBBLED_DEEPSLATE);
        for (int z = -3; z <= 3; z += 3) {
            level.setBlock(mine.offset(-2, 1, z), Blocks.OAK_FENCE.defaultBlockState(), 3);
            level.setBlock(mine.offset(2, 1, z), Blocks.OAK_FENCE.defaultBlockState(), 3);
        }
        chest(level, mine.offset(0, 1, -3), "memory_card_1");
        // Затопленный дом.
        BlockPos house = origin.offset(0, 0, 50);
        room(level, house, 5, 4, Blocks.DARK_OAK_PLANKS);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setBlock(house.offset(x, 1, z), Blocks.WATER.defaultBlockState(), 3);
            }
        }
        chest(level, house.offset(0, 2, -4), "perception_card_1");
        // Деревня без жителей.
        BlockPos village = origin.offset(-50, 0, 0);
        for (int i = -1; i <= 1; i++) {
            room(level, village.offset(0, 0, i * 12), 3, 4, Blocks.SPRUCE_PLANKS);
        }
        chest(level, village.offset(0, 1, 10), "speed_card_1");
    }

    /** Коробка с дверным проёмом на южной стороне. */
    private static void room(ServerLevel level, BlockPos c, int r, int height, Block wall) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int y = 0; y <= height; y++) {
                    boolean shell = y == 0 || y == height || Math.abs(x) == r || Math.abs(z) == r;
                    boolean door = z == r && Math.abs(x) <= 1 && y >= 1 && y <= 2;
                    Block block = shell && !door ? wall : Blocks.AIR;
                    level.setBlock(c.offset(x, y, z), block.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void chest(ServerLevel level, BlockPos pos, String... items) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            for (int i = 0; i < items.length; i++) {
                var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("lidar", items[i]));
                chest.setItem(13 + i, new ItemStack(item));
            }
        }
    }
}
