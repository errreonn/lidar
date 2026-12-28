package com.lidarhorror.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class MapBuilder {
    private MapBuilder() {}

    static void build(ServerLevel level, BlockPos origin) {
        room(level, origin, 7, 5, Blocks.SMOOTH_STONE);
        chest(level, origin.offset(0, 1, -5), LidarForge.SCANNER.get());

        BlockPos mine = origin.offset(50, 0, 0);
        room(level, mine, 4, 4, Blocks.COBBLED_DEEPSLATE);
        chest(level, mine.offset(0, 1, -3), LidarForge.MEMORY_1.get());

        BlockPos house = origin.offset(0, 0, 50);
        room(level, house, 5, 4, Blocks.DARK_OAK_PLANKS);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setBlock(house.offset(x, 1, z), Blocks.WATER.defaultBlockState(), 3);
            }
        }
        chest(level, house.offset(0, 2, -4), LidarForge.PERCEPTION_1.get());

        BlockPos village = origin.offset(-50, 0, 0);
        for (int i = -1; i <= 1; i++) room(level, village.offset(0, 0, i * 12), 3, 4, Blocks.SPRUCE_PLANKS);
        chest(level, village.offset(0, 1, 10), LidarForge.SPEED_1.get());
    }

    private static void room(ServerLevel level, BlockPos center, int radius, int height, Block wall) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = 0; y <= height; y++) {
                    boolean shell = y == 0 || y == height || Math.abs(x) == radius || Math.abs(z) == radius;
                    boolean door = z == radius && Math.abs(x) <= 1 && y >= 1 && y <= 2;
                    level.setBlock(center.offset(x, y, z),
                            shell && !door ? wall.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void chest(ServerLevel level, BlockPos pos, Item item) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) chest.setItem(13, new ItemStack(item));
    }
}
