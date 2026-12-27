package com.lidarhorror.client;

import com.lidarhorror.config.LidarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class VhsControls {
   public static void cycle() {
      String label;
      if (!(Boolean)LidarConfig.VHS_ENABLED.get()) {
         LidarConfig.VHS_ENABLED.set(true);
         LidarConfig.VHS_STRENGTH.set(0.4);
         LidarConfig.VHS_SOFTNESS.set(0.65);
         label = "soft";
      } else if ((Double)LidarConfig.VHS_STRENGTH.get() < 0.6) {
         LidarConfig.VHS_STRENGTH.set(0.8);
         LidarConfig.VHS_SOFTNESS.set(0.85);
         label = "tape";
      } else {
         LidarConfig.VHS_ENABLED.set(false);
         label = "off";
      }

      LidarConfig.CLIENT_SPEC.save();
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         player.displayClientMessage(Component.translatable("message.lidar.vhs", new Object[]{Component.translatable("vhs.lidar." + label)}), true);
      }
   }
}
