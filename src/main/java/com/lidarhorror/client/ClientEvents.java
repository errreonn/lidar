/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.InputConstants$Key
 *  net.minecraft.client.KeyMapping
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.client.event.ClientPlayerNetworkEvent$LoggingOut
 *  net.minecraftforge.client.event.InputEvent$InteractionKeyMappingTriggered
 *  net.minecraftforge.client.event.InputEvent$Key
 *  net.minecraftforge.client.event.InputEvent$MouseButton$Pre
 *  net.minecraftforge.client.event.InputEvent$MouseScrollingEvent
 *  net.minecraftforge.client.event.RenderBlockScreenEffectEvent
 *  net.minecraftforge.client.event.RenderHandEvent
 *  net.minecraftforge.client.event.RenderHighlightEvent$Block
 *  net.minecraftforge.client.event.RenderLevelStageEvent
 *  net.minecraftforge.client.event.ViewportEvent$ComputeCameraAngles
 *  net.minecraftforge.event.TickEvent$ClientTickEvent
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.eventbus.api.EventPriority
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.client;

import com.lidarhorror.client.ClientSetup;
import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.ActionSounds;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.world.GhostBlock;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar", value={Dist.CLIENT})
public class ClientEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            LidarClient.INSTANCE.tick();
            DebuggerClient.INSTANCE.tick();
            HorrorClient.INSTANCE.tick();
        }
    }

    @SubscribeEvent(priority=Priority.LOWEST)
    public static void renderLevel(RenderLevelStageEvent event) {
        if (LidarClient.INSTANCE.isDark() || LidarClient.INSTANCE.isActive()) {
            LidarClient.INSTANCE.renderer().onRenderStage(event);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        LidarClient.INSTANCE.reset();
        StoryClient.reset();
        ActionSounds.reset();
    }

    @SubscribeEvent
    public static void useScanner(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if ((event.isUseItem() || event.isAttack()) && player != null && LidarClient.INSTANCE.isActive() && (LidarClient.isScanner(player.getMainHandItem()) || LidarClient.isScanner(player.getOffhandItem()))) {
            if (event.isUseItem() && player.isShiftKeyDown()) {
                return;
            }
            if (event.isUseItem() && ClientEvents.interactiveGhost()) {
                return;
            }
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void mouseButton(InputEvent.MouseButton.Pre event) {
        if (event.getAction() == 1 && ClientSetup.DEBUG_SCAN.lambda$static$0(event.getButton())) {
            DebuggerClient.INSTANCE.request();
        }
        if (event.getAction() == 1 && ClientSetup.SPHERE_SCAN.lambda$static$0(event.getButton())) {
            LidarClient.INSTANCE.requestSphereScan();
        }
        if (event.getButton() == 1 && event.getAction() == 1 && LidarClient.INSTANCE.holdingScanner() && Minecraft.getInstance().player != null && !Minecraft.getInstance().player.isShiftKeyDown() && !ClientEvents.interactiveGhost()) {
            LidarClient.INSTANCE.requestFullScan();
        }
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (LidarClient.INSTANCE.isActive() && LidarClient.INSTANCE.holdingScanner() && Minecraft.getInstance().screen == null) {
            LidarClient.INSTANCE.resizeCone(event.getScrollDelta());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void keypad(InputEvent.Key event) {
        if (Minecraft.getInstance().screen != null || event.getAction() != 1) {
            return;
        }
        if (ClientSetup.FULL_SCAN.lambda$static$0(event.getKey(), event.getScanCode())) {
            LidarClient.INSTANCE.requestFullScan();
        }
        if (ClientSetup.SPHERE_SCAN.lambda$static$0(event.getKey(), event.getScanCode())) {
            LidarClient.INSTANCE.requestSphereScan();
        }
        if (ClientSetup.DEBUG_SCAN.lambda$static$0(event.getKey(), event.getScanCode())) {
            DebuggerClient.INSTANCE.request();
        }
        if (event.getKey() == 334 && ClientSetup.CONE_UP.isDefault()) {
            KeyMapping.lambda$static$0((InputConstants.Key)ClientSetup.CONE_UP.getKey());
        }
        if (event.getKey() == 333 && ClientSetup.CONE_DOWN.isDefault()) {
            KeyMapping.lambda$static$0((InputConstants.Key)ClientSetup.CONE_DOWN.getKey());
        }
    }

    @SubscribeEvent
    public static void renderHand(RenderHandEvent event) {
        if (LidarClient.INSTANCE.isDark()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void debugCamera(ViewportEvent.ComputeCameraAngles event) {
        DebuggerClient.INSTANCE.camera(event);
    }

    @SubscribeEvent
    public static void highlight(RenderHighlightEvent.Block event) {
        if (LidarClient.INSTANCE.isDark() || Minecraft.getInstance().level.getBlockState(event.getTarget().getBlockPos()).getMenuProvider() instanceof GhostBlock) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void screenEffect(RenderBlockScreenEffectEvent event) {
        if (LidarClient.INSTANCE.isDark()) {
            event.setCanceled(true);
        }
    }

    private static boolean interactiveGhost() {
        GhostBlock ghost;
        BlockHitResult hit;
        HitResult hitResult;
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && (hitResult = mc.hitResult) instanceof BlockHitResult && (hitResult = mc.level.getBlockState((hit = (BlockHitResult)hitResult).getBlockPos()).getMenuProvider()) instanceof GhostBlock && (ghost = (GhostBlock)hitResult).interactive();
    }
}

