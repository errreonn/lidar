package com.lidarhorror.item;

import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.UpgradeType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "lidar");
   public static final RegistryObject<Item> SCANNER = ITEMS.register("scanner", ScannerItem::new);
   public static final List<RegistryObject<CorruptComponentItem>> COMPONENTS = IntStream.rangeClosed(1, 3)
      .mapToObj(tierx -> ITEMS.register("corrupt_component_" + tierx, () -> new CorruptComponentItem(tierx)))
      .toList();
   public static final List<RegistryObject<Item>> CARDS = new ArrayList<>();
   public static final List<RegistryObject<ScanCardItem>> SCAN_CARDS;
   public static final DeferredRegister<CreativeModeTab> TABS;
   public static final RegistryObject<CreativeModeTab> TAB;

   public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
         displayItems(event);
      }
   }

   private static void displayItems(Output output) {
      output.accept((ItemLike)SCANNER.get());
      CARDS.forEach(card -> output.accept((ItemLike)card.get()));
      SCAN_CARDS.forEach(card -> output.accept((ItemLike)card.get()));
      COMPONENTS.forEach(component -> output.accept((ItemLike)component.get()));
   }

   static {
      for (UpgradeType type : UpgradeType.values()) {
         for (int tier = 1; tier <= 3; tier++) {
            int level = tier;
            CARDS.add(ITEMS.register(type.id + "_card_" + tier, () -> new UpgradeCardItem(type, level)));
         }
      }

      SCAN_CARDS = Arrays.stream(ScanFeature.values()).map(feature -> ITEMS.register(feature.id + "_card", () -> new ScanCardItem(feature))).toList();
      TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "lidar");
      TAB = TABS.register(
         "main",
         () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.lidar"))
            .icon(() -> ((Item)SCANNER.get()).getDefaultInstance())
            .displayItems((parameters, output) -> displayItems(output))
            .build()
      );
   }
}
