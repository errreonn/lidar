package com.lidarhorror.fabric;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class LidarFabric implements ModInitializer {
    public static final String MOD_ID = "lidar";
    public static final List<Item> ITEMS = new ArrayList<>();
    public static final Item SCANNER = register("scanner", 1);
    public static final Item FULL_CARD = register("full_scan_card", 1);

    static {
        for (String id : List.of(
                "memory_card_1", "memory_card_2", "memory_card_3",
                "perception_card_1", "perception_card_2", "perception_card_3",
                "speed_card_1", "speed_card_2", "speed_card_3",
                "size_card_1", "size_card_2", "size_card_3",
                "corrupt_component_1", "corrupt_component_2", "corrupt_component_3")) {
            register(id, 1);
        }
    }

    private static Item register(String path, int maxCount) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = path.equals("scanner")
                ? new ScannerItem(new Item.Properties().setId(key).stacksTo(maxCount))
                : new Item(new Item.Properties().setId(key).stacksTo(maxCount));
        ITEMS.add(item);
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    @Override
    public void onInitialize() {
        ResourceKey<CreativeModeTab> tabKey =
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey,
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.lidar"))
                        .icon(() -> new ItemStack(SCANNER))
                        .displayItems((parameters, output) -> ITEMS.forEach(output::accept))
                        .build());
        GameController.register();
    }
}
