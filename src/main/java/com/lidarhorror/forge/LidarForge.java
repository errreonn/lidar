package com.lidarhorror.forge;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.item.Item;

@Mod(LidarForge.MOD_ID)
public final class LidarForge {
    public static final String MOD_ID = "lidar";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Item> SCANNER = item("scanner");
    public static final RegistryObject<Item> FULL_CARD = item("full_scan_card");
    public static final RegistryObject<Item> MEMORY_1 = item("memory_card_1");
    public static final RegistryObject<Item> MEMORY_2 = item("memory_card_2");
    public static final RegistryObject<Item> MEMORY_3 = item("memory_card_3");
    public static final RegistryObject<Item> PERCEPTION_1 = item("perception_card_1");
    public static final RegistryObject<Item> PERCEPTION_2 = item("perception_card_2");
    public static final RegistryObject<Item> PERCEPTION_3 = item("perception_card_3");
    public static final RegistryObject<Item> SPEED_1 = item("speed_card_1");
    public static final RegistryObject<Item> SPEED_2 = item("speed_card_2");
    public static final RegistryObject<Item> SPEED_3 = item("speed_card_3");
    public static final RegistryObject<Item> SIZE_1 = item("size_card_1");
    public static final RegistryObject<Item> SIZE_2 = item("size_card_2");
    public static final RegistryObject<Item> SIZE_3 = item("size_card_3");
    public static final RegistryObject<Item> CORRUPT_1 = item("corrupt_component_1");
    public static final RegistryObject<Item> CORRUPT_2 = item("corrupt_component_2");
    public static final RegistryObject<Item> CORRUPT_3 = item("corrupt_component_3");

    public LidarForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
    }

    private static RegistryObject<Item> item(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }
}
