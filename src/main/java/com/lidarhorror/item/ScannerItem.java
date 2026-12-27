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
      super(new Properties().stacksTo(1));
   }

   public EquipmentSlot getEquipmentSlot(ItemStack stack) {
      return EquipmentSlot.HEAD;
   }

   public boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) {
      return slot == EquipmentSlot.HEAD;
   }

   public static boolean carriedBy(Player player) {
      for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
         if (player.getInventory().getItem(slot).getItem() instanceof ScannerItem) {
            return true;
         }
      }

      return false;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      if (player.isShiftKeyDown() && player instanceof ServerPlayer serverPlayer) {
         int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
         NetworkHooks.openScreen(
            serverPlayer,
            new SimpleMenuProvider((id, inventory, owner) -> new ScannerMenu(id, inventory, slot), Component.translatable("menu.lidar.scanner")),
            data -> data.writeVarInt(slot)
         );
      }

      return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.lidar.scanner_upgrades").withStyle(ChatFormatting.AQUA));
      UpgradeLevels upgrades = ScannerUpgrades.read(stack);
      MutableComponent modes = Component.empty();
      if (upgrades.fullScan()) {
         modes.append(Component.translatable("scan_feature.lidar.full_scan"));
      }

      if (upgrades.debugger()) {
         if (!modes.getString().isEmpty()) {
            modes.append(" · ");
         }

         modes.append("Debugger");
      }

      if (upgrades.sphereScan()) {
         if (!modes.getString().isEmpty()) {
            modes.append(" · ");
         }

         modes.append("360°");
      }

      if (!modes.getString().isEmpty()) {
         tooltip.add(modes.withStyle(ChatFormatting.AQUA));
      }

      tooltip.add(
         Component.translatable(
               "tooltip.lidar.installed",
               new Object[]{upgrades.memoryKiB(), upgrades.speedMultiplier(), Component.translatable(upgrades.perceptionTranslationKey()), upgrades.size()}
            )
            .withStyle(ChatFormatting.DARK_GRAY)
      );
   }
}
