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
 */
package com.lidarhorror.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class CorruptComponentItem
extends Item {
    private final int tier;

    public CorruptComponentItem(int tier) {
        super(new Item.Properties());
        this.tier = tier;
    }

    public Component getName(ItemStack stack) {
        return Component.translatable((String)this.emptyContents()).withStyle(ChatFormatting.OBFUSCATED);
    }

    public void resolvePage(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add((Component)Component.lambda$getString$0((String)"tooltip.lidar.component_tier", (Object[])new Object[]{this.tier}).withStyle(ChatFormatting.DARK_GRAY));
    }
}

