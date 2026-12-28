package com.lidarhorror;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "lidar", dist = Dist.CLIENT)
public class LidarModClient {
    public LidarModClient(IEventBus modBus) {
        modBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(ScanPointsPayload.TYPE, (payload, context) -> {
                    var level = Minecraft.getInstance().level;
                    if (level == null) return;
                    var dust = new DustParticleOptions(0x66FFCC, 0.35F);
                    for (var point : payload.points()) {
                        level.addParticle(dust, point.x, point.y, point.z, 0, 0, 0);
                    }
                }));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) ->
                ClientPacketDistributor.sendToServer(new Hello((byte) 1)));
    }
}
