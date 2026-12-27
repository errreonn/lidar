package com.lidarhorror.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Предмет с одной строкой подсказки. */
public class TipItem extends Item {
    private final String tip;

    public TipItem(Properties properties, String tip) {
        super(properties);
        this.tip = tip;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable(tip).withStyle(ChatFormatting.GRAY));
    }
}
