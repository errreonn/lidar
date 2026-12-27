package com.lidarhorror;

import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class CommonEvents {
   private static final String STARTER_GIVEN = "lidar.starterGiven";

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && (Boolean)LidarConfig.STARTER_SCANNER.get()) {
         CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
         if (!persisted.getBoolean("lidar.starterGiven")) {
            ItemStack scanner = new ItemStack((ItemLike)ModItems.SCANNER.get());
            if (!player.getInventory().contains(scanner) && !player.getInventory().add(scanner)) {
               player.drop(scanner, false);
            }

            persisted.putBoolean("lidar.starterGiven", true);
            player.getPersistentData().put("PlayerPersisted", persisted);
            player.sendSystemMessage(Component.translatable("message.lidar.welcome"));
         }
      }
   }
}
