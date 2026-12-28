package com.lidarhorror.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(LidarForge.MOD_ID)
public final class LidarForge {
    public static final String MOD_ID = "lidar";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<Item> SCANNER = ITEMS.register("scanner",
            () -> new ScannerItem(new Item.Properties().setId(ITEMS.key("scanner")).stacksTo(1)));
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

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.lidar"))
                .icon(() -> new ItemStack(SCANNER.get()))
                .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                .build());
    }

    public LidarForge(FMLJavaModLoadingContext context) {
        BusGroup modBus = context.getModBusGroup();
        ITEMS.register(modBus);
        TABS.register(modBus);
        RegisterCommandsEvent.BUS.addListener(GameController::registerCommands);
    }

    private static RegistryObject<Item> item(String id) {
        return ITEMS.register(id,
                () -> new Item(new Item.Properties().setId(ITEMS.key(id)).stacksTo(1)));
    }
}
