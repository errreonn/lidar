package com.lidarhorror.menu;

import com.lidarhorror.BatteryItem;
import com.lidarhorror.FullScanCardItem;
import com.lidarhorror.LidarHorror;
import com.lidarhorror.ScannerStorage;
import com.lidarhorror.UpgradeCardItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public final class ScannerMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final int scannerSlot;
    private final ItemStack scanner;
    private final ItemStackHandler storage;

    public ScannerMenu(int id, Inventory inventory) {
        super(ModMenus.SCANNER.get(), id);
        this.inventory = inventory;
        this.scannerSlot = findScannerSlot(inventory);
        this.scanner = inventory.getItem(scannerSlot);
        this.storage = ScannerStorage.create(scanner, inventory.player.level().registryAccess());

        addSlot(new SlotItemHandler(storage, ScannerStorage.BATTERY_SLOT, 255, 48) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(LidarHorror.BATTERY.get());
            }
        });
        for (int card = 0; card < ScannerStorage.CARD_SLOTS; card++) {
            final int storageSlot = card + 1;
            int cardX = card < 9 ? 137 + (card % 3) * 26 : 137;
            int cardY = card < 9 ? 42 + (card / 3) * 26 : 120;
            addSlot(new SlotItemHandler(storage, storageSlot, cardX, cardY) {
                @Override
                public boolean mayPickup(Player player) {
                    if (storageSlot == ScannerStorage.FULL_SCAN_SLOT) return super.mayPickup(player);
                    int rowEnd = ((storageSlot - 1) / 3 + 1) * 3 + 1;
                    for (int next = storageSlot + 1; next < rowEnd; next++) {
                        if (!storage.getStackInSlot(next).isEmpty()) return false;
                    }
                    return super.mayPickup(player);
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return storage.isItemValid(storageSlot, stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addPlayerSlot(9 + row * 9 + column, 79 + column * 18, 162 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            addPlayerSlot(column, 79 + column * 18, 220);
        }
    }

    private void addPlayerSlot(int inventoryIndex, int x, int y) {
        addSlot(new Slot(inventory, inventoryIndex, x, y, inventoryIndex < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return inventoryIndex != scannerSlot && super.mayPlace(stack);
            }

            @Override
            public boolean mayPickup(Player player) {
                return inventoryIndex != scannerSlot && super.mayPickup(player);
            }
        });
    }

    private static int findScannerSlot(Inventory inventory) {
        int selected = inventory.getSelectedSlot();
        if (inventory.getItem(selected).is(LidarHorror.SCANNER.get())) return selected;
        if (inventory.getItem(Inventory.SLOT_OFFHAND).is(LidarHorror.SCANNER.get())) return Inventory.SLOT_OFFHAND;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(LidarHorror.SCANNER.get())) return slot;
        }
        throw new IllegalStateException("Scanner menu opened without a scanner in inventory");
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && inventory.getItem(scannerSlot) == scanner && scanner.is(LidarHorror.SCANNER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = source.getItem().copy();
        ItemStack moving = source.getItem();
        if (index < ScannerStorage.SLOT_COUNT) {
            if (!moveItemStackTo(moving, ScannerStorage.SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int target = moving.is(LidarHorror.BATTERY.get()) ? ScannerStorage.BATTERY_SLOT
                : moving.getItem() instanceof UpgradeCardItem card ? card.slot() + 1
                : moving.getItem() instanceof FullScanCardItem card ? card.slot() + 1 : -1;
            if (target < 0 || !moveItemStackTo(moving, target, target + 1, false)) return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, moving);
        return original;
    }

    public int batteryCharge() {
        ItemStack battery = storage.getStackInSlot(ScannerStorage.BATTERY_SLOT);
        return battery.is(LidarHorror.BATTERY.get()) ? BatteryItem.charge(battery) : 0;
    }

    public ItemStack battery() {
        return storage.getStackInSlot(ScannerStorage.BATTERY_SLOT);
    }

    public static Component title() {
        return Component.translatable("menu.lidar.scanner");
    }
}
