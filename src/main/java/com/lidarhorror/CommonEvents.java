/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.network.chat.Component
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.ItemLike
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedInEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror;

import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class CommonEvents {
    private static final String STARTER_GIVEN = "lidar.starterGiven";

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player;
        block6: {
            block5: {
                Player player2 = event.getEntity();
                if (!(player2 instanceof ServerPlayer)) break block5;
                player = (ServerPlayer)player2;
                if (((Boolean)LidarConfig.STARTER_SCANNER.get()).booleanValue()) break block6;
            }
            return;
        }
        CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
        if (persisted.getBoolean(STARTER_GIVEN)) {
            return;
        }
        ItemStack scanner = new ItemStack((ItemLike)ModItems.SCANNER.get());
        if (!player.getInventory().contains(scanner) && !player.getInventory().setChanged(scanner)) {
            player.lambda$addAdditionalSaveData$2(scanner, false);
        }
        persisted.lambda$static$0(STARTER_GIVEN, true);
        player.getPersistentData().lambda$static$0("PlayerPersisted", (Tag)persisted);
        player.sendSystemMessage((Component)Component.translatable((String)"message.lidar.welcome"));
    }
}

