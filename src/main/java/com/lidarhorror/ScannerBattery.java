package com.lidarhorror;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ScannerBattery {
    private static final Map<UUID, Long> SCANNING_UNTIL = new HashMap<>();

    private ScannerBattery() { }

    public static void markScanning(Player player) {
        if (player.level().isClientSide() || !LidarCommands.isModeEnabled(player)) return;
        SCANNING_UNTIL.put(player.getUUID(), player.level().getGameTime() + 25);
    }

    public static void tick(TickEvent.PlayerTickEvent.Post event) {
        if (event.side() != LogicalSide.SERVER || !(event.player() instanceof net.minecraft.server.level.ServerPlayer player)) return;
        ItemStack scanner = player.getMainHandItem().is(LidarHorror.SCANNER.get()) ? player.getMainHandItem()
            : player.getOffhandItem().is(LidarHorror.SCANNER.get()) ? player.getOffhandItem() : ItemStack.EMPTY;
        if (scanner.isEmpty() || !LidarCommands.isModeEnabled(player)) {
            SCANNING_UNTIL.remove(player.getUUID());
            return;
        }

        long gameTime = player.level().getGameTime();
        if (gameTime % 20 != 0) return;
        var storage = ScannerStorage.create(scanner, player.registryAccess());
        ItemStack battery = storage.getStackInSlot(ScannerStorage.BATTERY_SLOT);
        if (!battery.is(LidarHorror.BATTERY.get())) return;

        boolean scanning = SCANNING_UNTIL.getOrDefault(player.getUUID(), Long.MIN_VALUE) >= gameTime;
        int drain = scanning ? 4 : 1;
        if (BatteryItem.charge(battery) <= drain) {
            storage.setStackInSlot(ScannerStorage.BATTERY_SLOT, ItemStack.EMPTY);
        } else {
            BatteryItem.drain(battery, drain);
            storage.setStackInSlot(ScannerStorage.BATTERY_SLOT, battery);
        }
    }
}
