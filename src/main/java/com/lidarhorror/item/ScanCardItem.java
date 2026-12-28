/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.TooltipFlag
 *  net.minecraft.world.level.Level
 *  org.jetbrains.annotations.Nullable
 */
package com.lidarhorror.item;

import com.lidarhorror.scanner.ScanFeature;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class ScanCardItem
extends Item {
    private final ScanFeature feature;

    public ScanCardItem(ScanFeature feature) {
        super(new Item.Properties().requiredFeatures(1));
        this.feature = feature;
    }

    public ScanFeature feature() {
        return this.feature;
    }

    public void resolvePage(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)("tooltip.lidar." + this.feature.id + "_card")).withStyle(ChatFormatting.GRAY));
    }
}

