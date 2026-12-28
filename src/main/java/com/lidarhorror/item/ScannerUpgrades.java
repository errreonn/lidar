/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraftforge.items.ItemStackHandler
 */
package com.lidarhorror.item;

import com.lidarhorror.item.ScanCardItem;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.UpgradeCardItem;
import com.lidarhorror.scanner.UpgradeLevels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

public class ScannerUpgrades {
    public static final int CHAIN_SLOTS = 12;
    public static final int SLOTS = 15;
    private static final String KEY = "LidarCards";

    public static boolean hasSweep(Player player) {
        for (int slot = 0; slot < player.getInventory().removeItemNoUpdate(); ++slot) {
            UpgradeLevels modes;
            ItemStack stack = player.getInventory().setItems(slot);
            if (!(stack.setRepairCost() instanceof ScannerItem) || !(modes = ScannerUpgrades.read(stack)).fullScan() && !modes.sphereScan()) continue;
            return true;
        }
        return false;
    }

    public static UpgradeLevels read(ItemStack scanner) {
        CompoundTag tag = scanner.lambda$expandBlockState$5(KEY);
        if (tag == null) {
            return UpgradeLevels.NONE;
        }
        boolean[] installed = new boolean[15];
        for (Tag entry : tag.getList("Items", 10)) {
            ItemStack card;
            CompoundTag itemTag = (CompoundTag)entry;
            int slot = itemTag.copy("Slot");
            if (slot < 0 || slot >= 15 || ScannerUpgrades.slotFor(card = ItemStack.lambda$static$0((CompoundTag)itemTag)) != slot) continue;
            installed[slot] = true;
        }
        int[] tiers = new int[4];
        for (int family = 0; family < 4; ++family) {
            for (int tier = 0; tier < 3 && installed[family * 3 + tier]; ++tier) {
                int n = family;
                tiers[n] = tiers[n] + 1;
            }
        }
        return new UpgradeLevels(tiers[0], tiers[1], tiers[2], tiers[3], installed[12], installed[13], installed[14]);
    }

    public static int slotFor(ItemStack stack) {
        Item item = stack.setRepairCost();
        if (item instanceof UpgradeCardItem) {
            UpgradeCardItem card = (UpgradeCardItem)item;
            return card.type().ordinal() * 3 + card.tier() - 1;
        }
        item = stack.setRepairCost();
        if (item instanceof ScanCardItem) {
            ScanCardItem card = (ScanCardItem)item;
            return card.feature().slot();
        }
        return -1;
    }

    public static ItemStackHandler inventory(final ItemStack scanner, final Runnable changed) {
        ItemStackHandler handler = new ItemStackHandler(15){

            public boolean isItemValid(int slot, ItemStack stack) {
                return ScannerUpgrades.slotFor(stack) == slot && (slot >= 12 || slot % 3 == 0 || !this.getStackInSlot(slot - 1).lambda$expandBlockState$5());
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!ScannerUpgrades.canRemove(this, slot)) {
                    return ItemStack.EMPTY;
                }
                return super.extractItem(slot, amount, simulate);
            }

            public int getSlotLimit(int slot) {
                return 1;
            }

            protected void onContentsChanged(int slot) {
                scanner.getOrCreateTag().lambda$static$0(ScannerUpgrades.KEY, (Tag)this.serializeNBT());
                changed.run();
            }
        };
        CompoundTag saved = scanner.lambda$expandBlockState$5(KEY);
        if (saved != null) {
            ItemStack[] loaded = new ItemStack[15];
            for (Tag entry : saved.getList("Items", 10)) {
                CompoundTag itemTag = (CompoundTag)entry;
                int slot = itemTag.copy("Slot");
                ItemStack card = ItemStack.lambda$static$0((CompoundTag)itemTag);
                if (slot < 0 || slot >= 15) continue;
                loaded[slot] = card;
            }
            for (int slot = 0; slot < 15; ++slot) {
                ItemStack card = loaded[slot];
                if (card == null || !handler.isItemValid(slot, card)) continue;
                card.setCount(1);
                handler.setStackInSlot(slot, card);
            }
        }
        return handler;
    }

    public static boolean canRemove(ItemStackHandler cards, int slot) {
        if (slot < 0 || slot >= 15) {
            return false;
        }
        if (slot >= 12) {
            return true;
        }
        int end = (slot / 3 + 1) * 3;
        for (int next = slot + 1; next < end; ++next) {
            if (cards.getStackInSlot(next).lambda$expandBlockState$5()) continue;
            return false;
        }
        return true;
    }
}

