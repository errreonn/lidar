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
         CompoundTag persisted = player.getPersistentData().m_128469_("PlayerPersisted");
         if (!persisted.m_128471_("lidar.starterGiven")) {
            ItemStack scanner = new ItemStack((ItemLike)ModItems.SCANNER.get());
            if (!player.m_150109_().m_36063_(scanner) && !player.m_150109_().m_36054_(scanner)) {
               player.m_36176_(scanner, false);
            }

            persisted.m_128379_("lidar.starterGiven", true);
            player.getPersistentData().m_128365_("PlayerPersisted", persisted);
            player.m_213846_(Component.m_237115_("message.lidar.welcome"));
         }
      }
   }
}
