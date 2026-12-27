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
      this(id, inventory, data.readVarInt());
   }

   public ScannerMenu(int id, Inventory inventory, int scannerSlot) {
      super((MenuType)ModMenus.SCANNER.get(), id);
      if (scannerSlot >= 0 && scannerSlot < inventory.getContainerSize()) {
         this.inventory = inventory;
         this.scannerSlot = scannerSlot;
         this.scanner = inventory.getItem(scannerSlot);
         this.cards = ScannerUpgrades.inventory(this.scanner, inventory::setChanged);

         for (int i = 0; i < 15; i++) {
            final int slot = i;
            if (i == 13) {
               // бывший слот удалённого инструмента: номер сохранён, но слот не виден и не принимает предметы
               this.addSlot(new SlotItemHandler(this.cards, i, -9999, -9999) {
                  public boolean mayPlace(ItemStack stack) { return false; }
                  public boolean isActive() { return false; }
               });
               continue;
            }
            int x = i < 12 ? 137 + i % 3 * 26 : 282;
            int y = i < 12 ? 42 + i / 3 * 26 : i == 12 ? 48 : 76;
            this.addSlot(new SlotItemHandler(this.cards, i, x, y) {
               public boolean mayPickup(Player player) {
                  return ScannerUpgrades.canRemove(ScannerMenu.this.cards, slot) && super.mayPickup(player);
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
      this.addSlot(new Slot(this.inventory, index, x, y) {
         public boolean mayPickup(Player player) {
            return this.index != ScannerMenu.this.scannerSlot && super.mayPickup(player);
         }

         public boolean mayPlace(ItemStack stack) {
            return this.index != ScannerMenu.this.scannerSlot && super.mayPlace(stack);
         }
      });
   }

   public boolean stillValid(Player player) {
      return player.level().isClientSide
         ? true
         : player.isAlive() && this.inventory.getItem(this.scannerSlot) == this.scanner && this.scanner.getItem() instanceof ScannerItem;
   }

   public void clicked(int slot, int button, ClickType type, Player player) {
      if (this.stillValid(player)) {
         if (type != ClickType.SWAP || button != this.scannerSlot) {
            if (slot >= 0 && slot < this.slots.size()) {
               Slot target = (Slot)this.slots.get(slot);
               if (target.container == this.inventory && target.getContainerSlot() == this.scannerSlot) {
                  return;
               }
            }

            super.clicked(slot, button, type, player);
         }
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.stillValid(player) && index >= 0 && index < this.slots.size()) {
         Slot slot = (Slot)this.slots.get(index);
         if (slot.hasItem() && slot.mayPickup(player)) {
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index < 15) {
               if (!this.moveItemStackTo(stack, 15, this.slots.size(), true)) {
                  return ItemStack.EMPTY;
               }
            } else {
               if (ScannerUpgrades.slotFor(stack) < 0) {
                  return ItemStack.EMPTY;
               }

               int target = ScannerUpgrades.slotFor(stack);
               if (!this.moveItemStackTo(stack, target, target + 1, false)) {
                  return ItemStack.EMPTY;
               }
            }

            if (stack.isEmpty()) {
               slot.set(ItemStack.EMPTY);
            } else {
               slot.setChanged();
            }

            if (stack.getCount() == original.getCount()) {
               return ItemStack.EMPTY;
            } else {
               slot.onTake(player, stack);
               return original;
            }
         } else {
            return ItemStack.EMPTY;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public UpgradeLevels levels() {
      int[] tiers = new int[4];

      for (int i = 0; i < 12; i++) {
         if (this.cards.getStackInSlot(i).getItem() instanceof UpgradeCardItem card) {
            tiers[i / 3] = Math.max(tiers[i / 3], card.tier());
         }
      }

      return new UpgradeLevels(
         tiers[0],
         tiers[1],
         tiers[2],
         tiers[3],
         !this.cards.getStackInSlot(12).isEmpty(),
         !this.cards.getStackInSlot(13).isEmpty(),
         !this.cards.getStackInSlot(14).isEmpty()
      );
   }

   public boolean locked(int slot) {
      return !ScannerUpgrades.canRemove(this.cards, slot);
   }
}
