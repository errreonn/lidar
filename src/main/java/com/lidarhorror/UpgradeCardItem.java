package com.lidarhorror;

import com.lidarhorror.scanner.UpgradeType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class UpgradeCardItem extends Item {
    private final UpgradeType type;
    private final int tier;

    public UpgradeCardItem(UpgradeType type, int tier) {
        super(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, type.id() + "_card_" + tier)))
            .stacksTo(1));
        this.type = type;
        this.tier = tier;
    }

    public UpgradeType type() { return type; }
    public int tier() { return tier; }
    public int slot() { return type.ordinal() * 3 + tier - 1; }
}
