package com.lidarhorror;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

@Mod(value = "lidar", dist = Dist.CLIENT)
public class LidarModClient {
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath("lidar", "scanner"));
    private static final KeyMapping LOCAL = new KeyMapping(
            "key.lidar.scan", Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    private static final KeyMapping FULL = new KeyMapping(
            "key.lidar.full_scan", Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    private static final KeyMapping SPHERE = new KeyMapping(
            "key.lidar.sphere_scan", Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);

    public LidarModClient(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(CATEGORY);
            event.register(LOCAL);
            event.register(FULL);
            event.register(SPHERE);
        });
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
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (Minecraft.getInstance().player == null) return;
            while (LOCAL.consumeClick()) ClientPacketDistributor.sendToServer(new ScanRequestPayload(0));
            while (FULL.consumeClick()) ClientPacketDistributor.sendToServer(new ScanRequestPayload(1));
            while (SPHERE.consumeClick()) ClientPacketDistributor.sendToServer(new ScanRequestPayload(2));
        });
    }
}
