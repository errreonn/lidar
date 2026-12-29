package com.lidarhorror;

import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Keeps LiDAR scanners and their installed components across ordinary player death. */
public final class ScannerRecovery {
    private static final String RECOVERY_TAG = "lidar_scanner_recovery";
    private static final String SLOT_TAG = "Slot";
    private static final String STACK_TAG = "Stack";

    private ScannerRecovery() { }

    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) return;

        Inventory inventory = player.getInventory();
        ListTag saved = new ListTag();
        DynamicOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, player.registryAccess());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.is(LidarHorror.SCANNER.get())) continue;
            var encoded = ItemStack.CODEC.encodeStart(ops, stack.copy()).result();
            if (encoded.isEmpty() || !(encoded.get() instanceof CompoundTag stackTag)) return;
            CompoundTag entry = new CompoundTag();
            entry.putInt(SLOT_TAG, slot);
            entry.put(STACK_TAG, stackTag);
            saved.add(entry);
        }
        if (!saved.isEmpty()) player.getPersistentData().put(RECOVERY_TAG, saved);
    }

    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || !player.getPersistentData().contains(RECOVERY_TAG)) return;
        event.getDrops().removeIf(drop -> drop.getItem().is(LidarHorror.SCANNER.get()));
    }

    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getOriginal() instanceof ServerPlayer original)
            || !(event.getEntity() instanceof ServerPlayer respawned)) return;
        Tag raw = original.getPersistentData().get(RECOVERY_TAG);
        if (!(raw instanceof ListTag saved)) return;

        DynamicOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, respawned.registryAccess());
        Inventory inventory = respawned.getInventory();
        for (Tag entryRaw : saved) {
            if (!(entryRaw instanceof CompoundTag entry)) continue;
            Tag encoded = entry.get(STACK_TAG);
            if (encoded == null) continue;
            ItemStack.CODEC.parse(ops, encoded).result().filter(stack -> !stack.isEmpty()).ifPresent(stack -> {
                int slot = entry.getIntOr(SLOT_TAG, -1);
                if (slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
                    inventory.setItem(slot, stack);
                } else if (!inventory.add(stack)) {
                    respawned.drop(stack, false, Prediction.SERVER_ONLY);
                }
            });
        }
        original.getPersistentData().remove(RECOVERY_TAG);
    }
}
