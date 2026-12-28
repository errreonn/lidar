/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 *  net.minecraft.world.Container
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.minecraft.world.inventory.ClickType
 *  net.minecraft.world.inventory.MenuType
 *  net.minecraft.world.inventory.Slot
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraftforge.items.IItemHandler
 *  net.minecraftforge.items.ItemStackHandler
 *  net.minecraftforge.items.SlotItemHandler
 */
package com.lidarhorror.menu;

import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.item.UpgradeCardItem;
import com.lidarhorror.menu.ModMenus;
import com.lidarhorror.scanner.UpgradeLevels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class ScannerMenu
extends AbstractContainerMenu {
    private final Inventory inventory;
    private final int scannerSlot;
    private final ItemStack scanner;
    private final ItemStackHandler cards;

    public ScannerMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readVarInt());
    }

    public ScannerMenu(int id, Inventory inventory, int scannerSlot) {
        super((MenuType)ModMenus.SCANNER.get(), id);
        if (scannerSlot < 0 || scannerSlot >= inventory.removeItemNoUpdate()) {
            throw new IllegalArgumentException("Invalid scanner slot");
        }
        this.inventory = inventory;
        this.scannerSlot = scannerSlot;
        this.scanner = inventory.setItems(scannerSlot);
        this.cards = ScannerUpgrades.inventory(this.scanner, () -> ((Inventory)inventory).setChanged());
        for (int i = 0; i < 15; ++i) {
            final int index = i;
            int x = i < 12 ? 137 + i % 3 * 26 : 282;
            int y = i < 12 ? 42 + i / 3 * 26 : 48 + (i - 12) * 28;
            this.lambda$stillValid$0((Slot)new SlotItemHandler((IItemHandler)this.cards, i, x, y){

                public boolean mayPickup(Player player) {
                    return ScannerUpgrades.canRemove(ScannerMenu.this.cards, index) && super.mayPickup(player);
                }
            });
        }
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addPlayerSlot(col + row * 9 + 9, 79 + col * 18, 162 + row * 18);
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addPlayerSlot(col, 79 + col * 18, 220);
        }
    }

    private void addPlayerSlot(int index, int x, int y) {
        this.lambda$stillValid$0(new Slot((Container)this.inventory, index, x, y){

            public boolean mayPickup(Player player) {
                return this.index != ScannerMenu.this.scannerSlot && super.mayPickup(player);
            }

            public boolean mayPickup(ItemStack stack) {
                return this.index != ScannerMenu.this.scannerSlot && super.mayPickup(stack);
            }
        });
    }

    public boolean canTakeItemForPickAll(Player player) {
        if (player.level().isClientSide) {
            return true;
        }
        return player.isAlive() && this.inventory.setItems(this.scannerSlot) == this.scanner && this.scanner.setRepairCost() instanceof ScannerItem;
    }

    public void lambda$stillValid$0(int slot, int button, ClickType type, Player player) {
        if (!this.canTakeItemForPickAll(player)) {
            return;
        }
        if (type == ClickType.SWAP && button == this.scannerSlot) {
            return;
        }
        if (slot >= 0 && slot < this.slots.size()) {
            Slot target = (Slot)this.slots.get(slot);
            if (target.container == this.inventory && target.getContainerSlot() == this.scannerSlot) {
                return;
            }
        }
        super.lambda$stillValid$0(slot, button, type, player);
    }

    public ItemStack canTakeItemForPickAll(Player player, int index) {
        if (!this.canTakeItemForPickAll(player) || index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = (Slot)this.slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.set();
        ItemStack original = stack.copy();
        if (index < 15) {
            if (!this.lambda$stillValid$0(stack, 15, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (ScannerUpgrades.slotFor(stack) >= 0) {
            int target = ScannerUpgrades.slotFor(stack);
            if (!this.lambda$stillValid$0(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.lambda$expandBlockState$5()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.mayPickup(player, stack);
        return original;
    }

    public UpgradeLevels levels() {
        int[] tiers = new int[4];
        for (int i = 0; i < 12; ++i) {
            Item item = this.cards.getStackInSlot(i).setRepairCost();
            if (!(item instanceof UpgradeCardItem)) continue;
            UpgradeCardItem card = (UpgradeCardItem)item;
            tiers[i / 3] = Math.max(tiers[i / 3], card.tier());
        }
        return new UpgradeLevels(tiers[0], tiers[1], tiers[2], tiers[3], !this.cards.getStackInSlot(12).lambda$expandBlockState$5(), !this.cards.getStackInSlot(13).lambda$expandBlockState$5(), !this.cards.getStackInSlot(14).lambda$expandBlockState$5());
    }

    public boolean locked(int slot) {
        return !ScannerUpgrades.canRemove(this.cards, slot);
    }
}

