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

   public Component m_7626_(ItemStack stack) {
      return Component.m_237115_(this.m_5524_()).m_130940_(ChatFormatting.OBFUSCATED);
   }

   public void m_7373_(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      lines.add(Component.m_237110_("tooltip.lidar.component_tier", new Object[]{this.tier}).m_130940_(ChatFormatting.DARK_GRAY));
   }
}
