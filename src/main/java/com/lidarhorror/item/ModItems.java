package com.lidarhorror.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("lidar");
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "lidar");
    private static final List<DeferredItem<? extends Item>> ALL = new ArrayList<>();
    public static final DeferredItem<ScannerItem> SCANNER =
            ITEMS.registerItem("scanner", p -> new ScannerItem(p.stacksTo(1)));

    static {
        ALL.add(SCANNER);
        tip("memory_card_1", "tooltip.lidar.memory_1");
        tip("memory_card_2", "tooltip.lidar.memory_2");
        tip("memory_card_3", "tooltip.lidar.memory_3");
        tip("perception_card_1", "tooltip.lidar.perception_1");
        tip("perception_card_2", "tooltip.lidar.perception_2");
        tip("perception_card_3", "tooltip.lidar.perception_3");
        tip("speed_card_1", "tooltip.lidar.speed_1");
        tip("speed_card_2", "tooltip.lidar.speed_2");
        tip("speed_card_3", "tooltip.lidar.speed_3");
        tip("size_card_1", "tooltip.lidar.size_1");
        tip("size_card_2", "tooltip.lidar.size_2");
        tip("size_card_3", "tooltip.lidar.size_3");
        tip("full_scan_card", "tooltip.lidar.full_scan_card");
        tip("sphere_scan_card", "tooltip.lidar.sphere_scan_card");
        for (int i = 1; i <= 3; i++) {
            int tier = i;
            ALL.add(ITEMS.registerItem("corrupt_component_" + tier, p -> new ComponentItem(p, tier)));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.lidar"))
                .icon(() -> ALL.get(0).get().getDefaultInstance())
                .displayItems((parameters, output) -> ALL.forEach(item -> output.accept(item.get())))
                .build());
    }

    private static void tip(String id, String key) {
        ALL.add(ITEMS.registerItem(id, p -> new TipItem(p.stacksTo(1), key)));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
