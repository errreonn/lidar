/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.network.chat.Component
 */
package com.lidarhorror.client;

import com.lidarhorror.config.LidarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class VhsControls {
    public static void cycle() {
        String label;
        if (!((Boolean)LidarConfig.VHS_ENABLED.get()).booleanValue()) {
            LidarConfig.VHS_ENABLED.set((Object)true);
            LidarConfig.VHS_STRENGTH.set((Object)0.4);
            LidarConfig.VHS_SOFTNESS.set((Object)0.65);
            label = "soft";
        } else if ((Double)LidarConfig.VHS_STRENGTH.get() < 0.6) {
            LidarConfig.VHS_STRENGTH.set((Object)0.8);
            LidarConfig.VHS_SOFTNESS.set((Object)0.85);
            label = "tape";
        } else {
            LidarConfig.VHS_ENABLED.set((Object)false);
            label = "off";
        }
        LidarConfig.CLIENT_SPEC.save();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.lambda$updateAutoJump$0((Component)Component.lambda$getString$0((String)"message.lidar.vhs", (Object[])new Object[]{Component.translatable((String)("vhs.lidar." + label))}), true);
        }
    }
}

