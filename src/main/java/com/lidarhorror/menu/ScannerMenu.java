package com.lidarhorror.menu;

import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.item.UpgradeCardItem;
import com.lidarhorror.scanner.UpgradeLevels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class ScannerMenu extends AbstractContainerMenu {
   private final Inventory inventory;
   private final int scannerSlot;
   private final ItemStack scanner;
   private final ItemStackHandler cards;

   public ScannerMenu(int id, Inventory inventory, FriendlyByteBuf data) {
      this(id, inventory, data.m_130242_());
   }

   public ScannerMenu(int id, Inventory inventory, int scannerSlot) {
      super((MenuType)ModMenus.SCANNER.get(), id);
      if (scannerSlot >= 0 && scannerSlot < inventory.m_6643_()) {
         this.inventory = inventory;
         this.scannerSlot = scannerSlot;
         this.scanner = inventory.m_8020_(scannerSlot);
         this.cards = ScannerUpgrades.inventory(this.scanner, inventory::m_6596_);

         for (final int i = 0; i < 15; i++) {
            int x = i < 12 ? 137 + i % 3 * 26 : 282;
            int y = i < 12 ? 42 + i / 3 * 26 : 48 + (i - 12) * 28;
            this.m_38897_(new SlotItemHandler(this.cards, i, x, y) {
               public boolean m_8010_(Player player) {
                  return ScannerUpgrades.canRemove(ScannerMenu.this.cards, i) && super.m_8010_(player);
               }
            });
         }

         for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
               this.addPlayerSlot(col + row * 9 + 9, 79 + col * 18, 162 + row * 18);
            }
         }

         for (int col = 0; col < 9; col++) {
            this.addPlayerSlot(col, 79 + col * 18, 220);
         }
      } else {
         throw new IllegalArgumentException("Invalid scanner slot");
      }
   }

   private void addPlayerSlot(int index, int x, int y) {
      this.m_38897_(new Slot(this.inventory, index, x, y) {
         public boolean m_8010_(Player player) {
            return this.f_40219_ != ScannerMenu.this.scannerSlot && super.m_8010_(player);
         }

         public boolean m_5857_(ItemStack stack) {
            return this.f_40219_ != ScannerMenu.this.scannerSlot && super.m_5857_(stack);
         }
      });
   }

   public boolean m_6875_(Player player) {
      return player.m_9236_().f_46443_
         ? true
         : player.m_6084_() && this.inventory.m_8020_(this.scannerSlot) == this.scanner && this.scanner.m_41720_() instanceof ScannerItem;
   }

   public void m_150399_(int slot, int button, ClickType type, Player player) {
      if (this.m_6875_(player)) {
         if (type != ClickType.SWAP || button != this.scannerSlot) {
            if (slot >= 0 && slot < this.f_38839_.size()) {
               Slot target = (Slot)this.f_38839_.get(slot);
               if (target.f_40218_ == this.inventory && target.m_150661_() == this.scannerSlot) {
                  return;
               }
            }

            super.m_150399_(slot, button, type, player);
         }
      }
   }

   public ItemStack m_7648_(Player player, int index) {
      if (this.m_6875_(player) && index >= 0 && index < this.f_38839_.size()) {
         Slot slot = (Slot)this.f_38839_.get(index);
         if (slot.m_6657_() && slot.m_8010_(player)) {
            ItemStack stack = slot.m_7993_();
            ItemStack original = stack.m_41777_();
            if (index < 15) {
               if (!this.m_38903_(stack, 15, this.f_38839_.size(), true)) {
                  return ItemStack.f_41583_;
               }
            } else {
               if (ScannerUpgrades.slotFor(stack) < 0) {
                  return ItemStack.f_41583_;
               }

               int target = ScannerUpgrades.slotFor(stack);
               if (!this.m_38903_(stack, target, target + 1, false)) {
                  return ItemStack.f_41583_;
               }
            }

            if (stack.m_41619_()) {
               slot.m_5852_(ItemStack.f_41583_);
            } else {
               slot.m_6654_();
            }

            if (stack.m_41613_() == original.m_41613_()) {
               return ItemStack.f_41583_;
            } else {
               slot.m_142406_(player, stack);
               return original;
            }
         } else {
            return ItemStack.f_41583_;
         }
      } else {
         return ItemStack.f_41583_;
      }
   }

   public UpgradeLevels levels() {
      int[] tiers = new int[4];

      for (int i = 0; i < 12; i++) {
         if (this.cards.getStackInSlot(i).m_41720_() instanceof UpgradeCardItem card) {
            tiers[i / 3] = Math.max(tiers[i / 3], card.tier());
         }
      }

      return new UpgradeLevels(
         tiers[0],
         tiers[1],
         tiers[2],
         tiers[3],
         !this.cards.getStackInSlot(12).m_41619_(),
         !this.cards.getStackInSlot(13).m_41619_(),
         !this.cards.getStackInSlot(14).m_41619_()
      );
   }

   public boolean locked(int slot) {
      return !ScannerUpgrades.canRemove(this.cards, slot);
   }
}
