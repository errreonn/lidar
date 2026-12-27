package com.lidarhorror.item;

import com.lidarhorror.menu.ScannerMenu;
import com.lidarhorror.scanner.UpgradeLevels;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class ScannerItem extends Item {
   public ScannerItem() {
      super(new Properties().m_41487_(1));
   }

   public EquipmentSlot getEquipmentSlot(ItemStack stack) {
      return EquipmentSlot.HEAD;
   }

   public boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) {
      return slot == EquipmentSlot.HEAD;
   }

   public static boolean carriedBy(Player player) {
      for (int slot = 0; slot < player.m_150109_().m_6643_(); slot++) {
         if (player.m_150109_().m_8020_(slot).m_41720_() instanceof ScannerItem) {
            return true;
         }
      }

      return false;
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      if (player.m_6144_() && player instanceof ServerPlayer serverPlayer) {
         int slot = hand == InteractionHand.MAIN_HAND ? player.m_150109_().f_35977_ : 40;
         NetworkHooks.openScreen(
            serverPlayer,
            new SimpleMenuProvider((id, inventory, owner) -> new ScannerMenu(id, inventory, slot), Component.m_237115_("menu.lidar.scanner")),
            data -> data.m_130130_(slot)
         );
      }

      return InteractionResultHolder.m_19092_(player.m_21120_(hand), level.f_46443_);
   }

   public void m_7373_(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.m_237115_("tooltip.lidar.scanner_upgrades").m_130940_(ChatFormatting.AQUA));
      UpgradeLevels upgrades = ScannerUpgrades.read(stack);
      MutableComponent modes = Component.m_237119_();
      if (upgrades.fullScan()) {
         modes.m_7220_(Component.m_237115_("scan_feature.lidar.full_scan"));
      }

      if (upgrades.debugger()) {
         if (!modes.getString().isEmpty()) {
            modes.m_130946_(" · ");
         }

         modes.m_130946_("Debugger");
      }

      if (upgrades.sphereScan()) {
         if (!modes.getString().isEmpty()) {
            modes.m_130946_(" · ");
         }

         modes.m_130946_("360°");
      }

      if (!modes.getString().isEmpty()) {
         tooltip.add(modes.m_130940_(ChatFormatting.AQUA));
      }

      tooltip.add(
         Component.m_237110_(
               "tooltip.lidar.installed",
               new Object[]{upgrades.memoryKiB(), upgrades.speedMultiplier(), Component.m_237115_(upgrades.perceptionTranslationKey()), upgrades.size()}
            )
            .m_130940_(ChatFormatting.DARK_GRAY)
      );
   }
}
