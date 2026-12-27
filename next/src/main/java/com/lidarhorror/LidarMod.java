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
        com.lidarhorror.game.HorrorGame.register();
        com.lidarhorror.item.ModItems.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(Hello.TYPE, Hello.CODEC, (payload, context) ->
                        LOG.info("Мод подключён: {}", context.player().getName().getString())));
    }
}
