package com.lidarhorror;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BatteryItem extends Item {
    public static final int CAPACITY = 28_800;

    public BatteryItem() {
        super(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "battery")))
            .stacksTo(1)
            .durability(CAPACITY));
    }

    public static int charge(ItemStack stack) {
        return Math.max(0, CAPACITY - stack.getDamageValue());
    }

    public static boolean drain(ItemStack stack, int amount) {
        if (stack.isEmpty() || amount <= 0) return false;
        int nextDamage = stack.getDamageValue() + amount;
        stack.setDamageValue(Math.min(CAPACITY, nextDamage));
        return true;
    }
}
