package com.lidarhorror;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod("lidar")
public class LidarMod {
    private static final Logger LOG = LoggerFactory.getLogger("lidar");

    public LidarMod(IEventBus modBus) {
        com.lidarhorror.item.ModItems.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToServer(Hello.TYPE, Hello.CODEC, (payload, context) ->
                    LOG.info("Мод подключён: {}", context.player().getName().getString()));
            registrar.playToClient(ScanPointsPayload.TYPE, ScanPointsPayload.CODEC);
        });
    }
}
