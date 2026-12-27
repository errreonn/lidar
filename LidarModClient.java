package com.lidarhorror;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "lidar", dist = Dist.CLIENT)
public class LidarModClient {
    public LidarModClient() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) ->
                ClientPacketDistributor.sendToServer(new Hello((byte) 1)));
    }
}
