package com.lidarhorror.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class CorruptComponentItem extends Item {
   private final int tier;

   public CorruptComponentItem(int tier) {
      super(new Properties());
      this.tier = tier;
   }

   public Component getName(ItemStack stack) {
      return Component.translatable(this.getDescriptionId()).withStyle(ChatFormatting.OBFUSCATED);
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      lines.add(Component.translatable("tooltip.lidar.component_tier", new Object[]{this.tier}).withStyle(ChatFormatting.DARK_GRAY));
   }
}
