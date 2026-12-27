package com.lidarhorror.item;

import com.lidarhorror.scanner.UpgradeLevels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

public class ScannerUpgrades {
   public static final int CHAIN_SLOTS = 12;
   public static final int SLOTS = 15;
   private static final String KEY = "LidarCards";

   public static boolean hasSweep(Player player) {
      for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
         ItemStack stack = player.getInventory().getItem(slot);
         if (stack.getItem() instanceof ScannerItem) {
            UpgradeLevels modes = read(stack);
            if (modes.fullScan() || modes.sphereScan()) {
               return true;
            }
         }
      }

      return false;
   }

   public static UpgradeLevels read(ItemStack scanner) {
      CompoundTag tag = scanner.getTagElement("LidarCards");
      if (tag == null) {
         return UpgradeLevels.NONE;
      } else {
         boolean[] installed = new boolean[15];

         for (Tag entry : tag.getList("Items", 10)) {
            CompoundTag itemTag = (CompoundTag)entry;
            int slot = itemTag.getInt("Slot");
            if (slot >= 0 && slot < 15) {
               ItemStack card = ItemStack.of(itemTag);
               if (slotFor(card) == slot) {
                  installed[slot] = true;
               }
            }
         }

         int[] tiers = new int[4];

         for (int family = 0; family < 4; family++) {
            for (int tier = 0; tier < 3 && installed[family * 3 + tier]; tier++) {
               tiers[family]++;
            }
         }

         return new UpgradeLevels(tiers[0], tiers[1], tiers[2], tiers[3], installed[12], installed[13], installed[14]);
      }
   }

   public static int slotFor(ItemStack stack) {
      if (stack.getItem() instanceof UpgradeCardItem card) {
         return card.type().ordinal() * 3 + card.tier() - 1;
      } else {
         return stack.getItem() instanceof ScanCardItem card ? card.feature().slot() : -1;
      }
   }

   public static ItemStackHandler inventory(final ItemStack scanner, final Runnable changed) {
      ItemStackHandler handler = new ItemStackHandler(15) {
         public boolean isItemValid(int slot, ItemStack stack) {
            return ScannerUpgrades.slotFor(stack) == slot && (slot >= 12 || slot % 3 == 0 || !this.getStackInSlot(slot - 1).isEmpty());
         }

         public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return !ScannerUpgrades.canRemove(this, slot) ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
         }

         public int getSlotLimit(int slot) {
            return 1;
         }

         protected void onContentsChanged(int slot) {
            scanner.getOrCreateTag().put("LidarCards", this.serializeNBT());
            changed.run();
         }
      };
      CompoundTag saved = scanner.getTagElement("LidarCards");
      if (saved != null) {
         ItemStack[] loaded = new ItemStack[15];

         for (Tag entry : saved.getList("Items", 10)) {
            CompoundTag itemTag = (CompoundTag)entry;
            int slot = itemTag.getInt("Slot");
            ItemStack card = ItemStack.of(itemTag);
            if (slot >= 0 && slot < 15) {
               loaded[slot] = card;
            }
         }

         for (int slot = 0; slot < 15; slot++) {
            ItemStack card = loaded[slot];
            if (card != null && handler.isItemValid(slot, card)) {
               card.setCount(1);
               handler.setStackInSlot(slot, card);
            }
         }
      }

      return handler;
   }

   public static boolean canRemove(ItemStackHandler cards, int slot) {
      if (slot >= 0 && slot < 15) {
         if (slot >= 12) {
            return true;
         } else {
            int end = (slot / 3 + 1) * 3;

            for (int next = slot + 1; next < end; next++) {
               if (!cards.getStackInSlot(next).isEmpty()) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }
}
