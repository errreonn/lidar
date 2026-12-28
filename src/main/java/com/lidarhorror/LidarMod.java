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
            registrar.playToServer(ScanRequestPayload.TYPE, ScanRequestPayload.CODEC, (payload, context) -> {
                if (context.player() instanceof net.minecraft.server.level.ServerPlayer player
                        && Hooks.modeScanner != null) {
                    Hooks.modeScanner.accept(player, payload.mode());
                }
            });
            registrar.playToClient(ScanPointsPayload.TYPE, ScanPointsPayload.CODEC);
        });
    }
}
