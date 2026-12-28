/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.InputConstants$Type
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  net.minecraft.client.KeyMapping
 *  net.minecraft.client.gui.screens.MenuScreens
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.resources.Identifier
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.inventory.MenuType
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.client.event.EntityRenderersEvent$RegisterRenderers
 *  net.minecraftforge.client.event.RegisterGuiOverlaysEvent
 *  net.minecraftforge.client.event.RegisterKeyMappingsEvent
 *  net.minecraftforge.client.event.RegisterShadersEvent
 *  net.minecraftforge.client.settings.IKeyConflictContext
 *  net.minecraftforge.client.settings.KeyConflictContext
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber$Bus
 *  net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
 */
package com.lidarhorror.client;

import com.lidarhorror.client.ScannerScreen;
import com.lidarhorror.client.horror.AnomalySurfaceCapture;
import com.lidarhorror.client.horror.HiddenAnomalyRenderer;
import com.lidarhorror.client.horror.HiddenBossRenderer;
import com.lidarhorror.client.horror.PointScreens;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.client.render.LidarHud;
import com.lidarhorror.client.render.LidarRenderer;
import com.lidarhorror.client.render.VhsPostProcessor;
import com.lidarhorror.client.scan.EntityMaskCapture;
import com.lidarhorror.client.scan.SphereCapture;
import com.lidarhorror.client.scan.SurfaceAreaCapture;
import com.lidarhorror.client.scan.SurfaceSampler;
import com.lidarhorror.horror.ModAnomalies;
import com.lidarhorror.menu.ModMenus;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="lidar", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ClientSetup {
    public static final KeyMapping SCAN = new KeyMapping("key.lidar.scan", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 82, "key.categories.lidar");
    public static final KeyMapping FULL_SCAN = new KeyMapping("key.lidar.full_scan", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 71, "key.categories.lidar");
    public static final KeyMapping SPHERE_SCAN = new KeyMapping("key.lidar.sphere_scan", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 72, "key.categories.lidar");
    public static final KeyMapping DEBUG_SCAN = new KeyMapping("key.lidar.debug_scan", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 74, "key.categories.lidar");
    public static final KeyMapping CONE_UP = new KeyMapping("key.lidar.cone_up", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 61, "key.categories.lidar");
    public static final KeyMapping CONE_DOWN = new KeyMapping("key.lidar.cone_down", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 45, "key.categories.lidar");
    public static final KeyMapping VHS = new KeyMapping("key.lidar.vhs", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 297, "key.categories.lidar");
    public static final KeyMapping CLEAR = new KeyMapping("key.lidar.clear", (IKeyConflictContext)KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, 67, "key.categories.lidar");

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.selfTest((MenuType)((MenuType)ModMenus.SCANNER.get()), ScannerScreen::new));
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SCAN);
        event.register(FULL_SCAN);
        event.register(SPHERE_SCAN);
        event.register(DEBUG_SCAN);
        event.register(CONE_UP);
        event.register(CONE_DOWN);
        event.register(VHS);
        event.register(CLEAR);
    }

    @SubscribeEvent
    public static void entityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer((EntityType)ModAnomalies.ENTITY.get(), HiddenAnomalyRenderer::new);
        event.registerEntityRenderer((EntityType)ModAnomalies.BOSS.get(), HiddenBossRenderer::new);
    }

    @SubscribeEvent
    public static void registerHud(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("scanner", LidarHud::render);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "point_screen"), DefaultVertexFormat.POSITION), PointScreens::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "world_imprint"), DefaultVertexFormat.POSITION_TEX), WorldImprints::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "sphere_area"), DefaultVertexFormat.POSITION), SurfaceAreaCapture::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "sphere_scene"), DefaultVertexFormat.POSITION_COLOR_TEX), SphereCapture::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "sphere_sample"), DefaultVertexFormat.POSITION), SurfaceSampler::setSphereShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "anomaly_surface"), DefaultVertexFormat.POSITION), AnomalySurfaceCapture::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "entity_mask"), DefaultVertexFormat.POSITION_COLOR_TEX), EntityMaskCapture::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "points"), DefaultVertexFormat.POSITION_COLOR), LidarRenderer::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "surface_sample"), DefaultVertexFormat.POSITION), SurfaceSampler::setShader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Identifier.fromNamespaceAndPath("lidar", "vhs"), DefaultVertexFormat.POSITION), VhsPostProcessor::setShader);
    }
}

