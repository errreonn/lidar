package com.lidarhorror.item;

import com.lidarhorror.scanner.UpgradeType;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class UpgradeCardItem extends Item {
   private final UpgradeType type;
   private final int tier;

   public UpgradeCardItem(UpgradeType type, int tier) {
      super(new Properties().stacksTo(1));
      this.type = type;
      this.tier = tier;
   }

   public UpgradeType type() {
      return this.type;
   }

   public int tier() {
      return this.tier;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.lidar." + this.type.id + "_" + this.tier).withStyle(ChatFormatting.GRAY));
   }
}
