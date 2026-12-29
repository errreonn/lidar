package com.lidarhorror;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class FullScanCardItem extends Item {
    public FullScanCardItem() {
        super(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "full_scan_card")))
            .stacksTo(1));
    }

    public int slot() {
        return 9;
    }
}
