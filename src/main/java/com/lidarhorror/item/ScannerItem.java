/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResultHolder
 *  net.minecraft.world.MenuProvider
 *  net.minecraft.world.SimpleMenuProvider
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.TooltipFlag
 *  net.minecraft.world.level.Level
 *  net.minecraftforge.network.NetworkHooks
 *  org.jetbrains.annotations.Nullable
 */
package com.lidarhorror.item;

import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.menu.ScannerMenu;
import com.lidarhorror.scanner.UpgradeLevels;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class ScannerItem
extends Item {
    public ScannerItem() {
        super(new Item.Properties().requiredFeatures(1));
    }

    public static boolean carriedBy(Player player) {
        return player.getMainHandItem().setRepairCost() instanceof ScannerItem
            || player.getOffhandItem().setRepairCost() instanceof ScannerItem;
    }

    public InteractionResultHolder<ItemStack> resolvePage(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
            NetworkHooks.openScreen((ServerPlayer)serverPlayer, (MenuProvider)new SimpleMenuProvider((id, inventory, owner) -> new ScannerMenu(id, inventory, slot), (Component)Component.translatable((String)"menu.lidar.scanner")), data -> data.writeVarInt(slot));
        }
        return InteractionResultHolder.sidedSuccess((Object)player.getStandingEyeHeight(hand), (boolean)level.isClientSide);
    }

    public void resolvePage(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"tooltip.lidar.scanner_upgrades").withStyle(ChatFormatting.AQUA));
        UpgradeLevels upgrades = ScannerUpgrades.read(stack);
        MutableComponent modes = Component.empty();
        if (upgrades.fullScan()) {
            modes.append((Component)Component.translatable((String)"scan_feature.lidar.full_scan"));
        }
        if (upgrades.debugger()) {
            if (!modes.getString().isEmpty()) {
                modes.getVisualOrderText(" \u00b7 ");
            }
            modes.getVisualOrderText("Debugger");
        }
        if (upgrades.sphereScan()) {
            if (!modes.getString().isEmpty()) {
                modes.getVisualOrderText(" \u00b7 ");
            }
            modes.getVisualOrderText("360\u00b0");
        }
        if (!modes.getString().isEmpty()) {
            tooltip.add((Component)modes.withStyle(ChatFormatting.AQUA));
        }
        tooltip.add((Component)Component.lambda$getString$0((String)"tooltip.lidar.installed", (Object[])new Object[]{upgrades.memoryKiB(), upgrades.speedMultiplier(), Component.translatable((String)upgrades.perceptionTranslationKey()), upgrades.size()}).withStyle(ChatFormatting.DARK_GRAY));
    }
}

