package com.lidarhorror;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraftforge.items.ItemStackHandler;
import com.lidarhorror.scanner.UpgradeType;

public final class ScannerStorage {
    public static final int BATTERY_SLOT = 0;
    public static final int CARD_SLOTS = 10;
    public static final int SLOT_COUNT = CARD_SLOTS + 1;
    public static final int FULL_SCAN_SLOT = 10;
    private static final String DATA_KEY = "LidarStorage";

    private ScannerStorage() { }

    public static int batteryCharge(ItemStack scanner, RegistryAccess registries) {
        ItemStack battery = create(scanner, registries).getStackInSlot(BATTERY_SLOT);
        return battery.is(LidarHorror.BATTERY.get()) ? BatteryItem.charge(battery) : 0;
    }

    public static int upgradeLevel(ItemStack scanner, RegistryAccess registries, UpgradeType type) {
        return upgradeLevels(scanner, registries)[type.ordinal()];
    }

    public static int[] upgradeLevels(ItemStack scanner, RegistryAccess registries) {
        ItemStackHandler handler = create(scanner, registries);
        int[] levels = new int[UpgradeType.values().length];
        for (UpgradeType type : UpgradeType.values()) {
            for (int tier = 1; tier <= 3; tier++) {
                ItemStack card = handler.getStackInSlot(1 + type.ordinal() * 3 + tier - 1);
                if (!(card.getItem() instanceof UpgradeCardItem installed) || installed.type() != type || installed.tier() != tier) break;
                levels[type.ordinal()] = tier;
            }
        }
        return levels;
    }

    public static boolean fullScanInstalled(ItemStack scanner, RegistryAccess registries) {
        return create(scanner, registries).getStackInSlot(FULL_SCAN_SLOT).is(LidarHorror.FULL_SCAN_CARD.get());
    }

    public static ItemStackHandler create(ItemStack scanner, RegistryAccess registries) {
        ItemStackHandler handler = new ItemStackHandler(SLOT_COUNT) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                if (slot == BATTERY_SLOT) return stack.is(LidarHorror.BATTERY.get());
                if (slot == FULL_SCAN_SLOT) return stack.is(LidarHorror.FULL_SCAN_CARD.get());
                if (!(stack.getItem() instanceof UpgradeCardItem card) || card.slot() != slot - 1) return false;
                return card.tier() == 1 || !getStackInSlot(slot - 1).isEmpty();
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            protected void onContentsChanged(int slot) {
                CustomData.update(DataComponents.CUSTOM_DATA, scanner,
                    tag -> tag.put(DATA_KEY, serializeNBT(registries)));
            }
        };
        CustomData data = scanner.get(DataComponents.CUSTOM_DATA);
        if (data != null) data.copyTag().getCompound(DATA_KEY).ifPresent(tag -> handler.deserializeNBT(registries, tag));
        return handler;
    }
}
