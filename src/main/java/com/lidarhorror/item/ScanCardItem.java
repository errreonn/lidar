package com.lidarhorror.item;

import com.lidarhorror.scanner.ScanFeature;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class ScanCardItem extends Item {
   private final ScanFeature feature;

   public ScanCardItem(ScanFeature feature) {
      super(new Properties().stacksTo(1));
      this.feature = feature;
   }

   public ScanFeature feature() {
      return this.feature;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.lidar." + this.feature.id + "_card").withStyle(ChatFormatting.GRAY));
   }
}
