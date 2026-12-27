package com.lidarhorror.client;

import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.ActionSounds;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.world.GhostBlock;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.RenderHighlightEvent.Block;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar",
   value = {Dist.CLIENT}
)
public class ClientEvents {
   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         com.lidarhorror.client.link.ServerLink.tick();
         LidarClient.INSTANCE.tick();
         DebuggerClient.INSTANCE.tick();
         if (com.lidarhorror.client.link.ServerLink.unlocked()) {
            HorrorClient.INSTANCE.tick();
         } else {
            HorrorClient.INSTANCE.reset();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void renderLevel(RenderLevelStageEvent event) {
      if (LidarClient.INSTANCE.isDark() || LidarClient.INSTANCE.isActive()) {
         LidarClient.INSTANCE.renderer().onRenderStage(event);
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      com.lidarhorror.client.link.ServerLink.reset();
      LidarClient.INSTANCE.reset();
      StoryClient.reset();
      ActionSounds.reset();
   }

   @SubscribeEvent
   public static void useScanner(InteractionKeyMappingTriggered event) {
      LocalPlayer player = Minecraft.getInstance().player;
      if ((event.isUseItem() || event.isAttack())
         && player != null
         && LidarClient.INSTANCE.isActive()
         && (LidarClient.isScanner(player.getMainHandItem()) || LidarClient.isScanner(player.getOffhandItem()))) {
         if (event.isUseItem() && player.isShiftKeyDown()) {
            return;
         }

         if (event.isUseItem() && interactiveGhost()) {
            return;
         }

         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void mouseButton(Pre event) {
      if (event.getAction() == 1 && ClientSetup.DEBUG_SCAN.matchesMouse(event.getButton())) {
         DebuggerClient.INSTANCE.request();
      }

      if (event.getAction() == 1 && ClientSetup.SPHERE_SCAN.matchesMouse(event.getButton())) {
         LidarClient.INSTANCE.requestSphereScan();
      }

      if (event.getButton() == 1
         && event.getAction() == 1
         && LidarClient.INSTANCE.holdingScanner()
         && Minecraft.getInstance().player != null
         && !Minecraft.getInstance().player.isShiftKeyDown()
         && !interactiveGhost()) {
         LidarClient.INSTANCE.requestFullScan();
      }
   }

   @SubscribeEvent
   public static void scroll(MouseScrollingEvent event) {
      if (LidarClient.INSTANCE.isActive() && LidarClient.INSTANCE.holdingScanner() && Minecraft.getInstance().screen == null) {
         LidarClient.INSTANCE.resizeCone(event.getScrollDelta());
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void keypad(Key event) {
      if (Minecraft.getInstance().screen == null && event.getAction() == 1) {
         if (ClientSetup.FULL_SCAN.matches(event.getKey(), event.getScanCode())) {
            LidarClient.INSTANCE.requestFullScan();
         }

         if (ClientSetup.SPHERE_SCAN.matches(event.getKey(), event.getScanCode())) {
            LidarClient.INSTANCE.requestSphereScan();
         }

         if (ClientSetup.DEBUG_SCAN.matches(event.getKey(), event.getScanCode())) {
            DebuggerClient.INSTANCE.request();
         }

         if (event.getKey() == 334 && ClientSetup.CONE_UP.isDefault()) {
            KeyMapping.click(ClientSetup.CONE_UP.getKey());
         }

         if (event.getKey() == 333 && ClientSetup.CONE_DOWN.isDefault()) {
            KeyMapping.click(ClientSetup.CONE_DOWN.getKey());
         }
      }
   }

   @SubscribeEvent
   public static void renderHand(RenderHandEvent event) {
      if (LidarClient.INSTANCE.isDark()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void debugCamera(ComputeCameraAngles event) {
      DebuggerClient.INSTANCE.camera(event);
   }

   @SubscribeEvent
   public static void highlight(Block event) {
      if (LidarClient.INSTANCE.isDark() || Minecraft.getInstance().level.getBlockState(event.getTarget().getBlockPos()).getBlock() instanceof GhostBlock) {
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
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null
         && mc.hitResult instanceof BlockHitResult hit
         && mc.level.getBlockState(hit.getBlockPos()).getBlock() instanceof GhostBlock ghost
         && ghost.interactive();
   }
}
