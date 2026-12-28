/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.item.CreativeModeTab
 *  net.minecraft.world.item.CreativeModeTab$Output
 *  net.minecraft.world.item.CreativeModeTabs
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.level.ItemLike
 *  net.minecraftforge.event.BuildCreativeModeTabContentsEvent
 *  net.minecraftforge.registries.DeferredRegister
 *  net.minecraftforge.registries.ForgeRegistries
 *  net.minecraftforge.registries.IForgeRegistry
 *  net.minecraftforge.registries.RegistryObject
 */
package com.lidarhorror.item;

import com.lidarhorror.item.CorruptComponentItem;
import com.lidarhorror.item.ScanCardItem;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.UpgradeCardItem;
import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.UpgradeType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"lidar");
    public static final RegistryObject<Item> SCANNER = ITEMS.register("scanner", ScannerItem::new);
    public static final List<RegistryObject<CorruptComponentItem>> COMPONENTS = IntStream.rangeClosed(1, 3).mapToObj(tier -> ITEMS.register("corrupt_component_" + tier, () -> new CorruptComponentItem(tier))).toList();
    public static final List<RegistryObject<Item>> CARDS = new ArrayList<RegistryObject<Item>>();
    public static final List<RegistryObject<ScanCardItem>> SCAN_CARDS;
    public static final DeferredRegister<CreativeModeTab> TABS;
    public static final RegistryObject<CreativeModeTab> TAB;

    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            ModItems.displayItems((CreativeModeTab.Output)event);
        }
    }

    private static void displayItems(CreativeModeTab.Output output) {
        output.lambda$acceptAll$0((ItemLike)SCANNER.get());
        CARDS.forEach(card -> output.lambda$acceptAll$0((ItemLike)card.get()));
        SCAN_CARDS.forEach(card -> output.lambda$acceptAll$0((ItemLike)card.get()));
        COMPONENTS.forEach(component -> output.lambda$acceptAll$0((ItemLike)component.get()));
    }

    static {
        for (UpgradeType type : UpgradeType.values()) {
            for (int tier2 = 1; tier2 <= 3; ++tier2) {
                int level = tier2;
                CARDS.add((RegistryObject<Item>)ITEMS.register(type.id + "_card_" + tier2, () -> new UpgradeCardItem(type, level)));
            }
        }
        SCAN_CARDS = Arrays.stream(ScanFeature.values()).map(feature -> ITEMS.register(feature.id + "_card", () -> new ScanCardItem((ScanFeature)((Object)feature)))).toList();
        TABS = DeferredRegister.create((ResourceKey)Registries.CREATIVE_MODE_TAB, (String)"lidar");
        TAB = TABS.register("main", () -> CreativeModeTab.builder().lambda$static$0((Component)Component.translatable((String)"itemGroup.lidar")).lambda$static$0(() -> ((Item)SCANNER.get()).getDefaultInstance()).lambda$static$0((parameters, output) -> ModItems.displayItems(output)).build());
    }
}

