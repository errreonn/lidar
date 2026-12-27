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
         LidarClient.INSTANCE.tick();
         DebuggerClient.INSTANCE.tick();
         HorrorClient.INSTANCE.tick();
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
      LidarClient.INSTANCE.reset();
      StoryClient.reset();
      ActionSounds.reset();
   }

   @SubscribeEvent
   public static void useScanner(InteractionKeyMappingTriggered event) {
      LocalPlayer player = Minecraft.m_91087_().f_91074_;
      if ((event.isUseItem() || event.isAttack())
         && player != null
         && LidarClient.INSTANCE.isActive()
         && (LidarClient.isScanner(player.m_21205_()) || LidarClient.isScanner(player.m_21206_()))) {
         if (event.isUseItem() && player.m_6144_()) {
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
      if (event.getAction() == 1 && ClientSetup.DEBUG_SCAN.m_90830_(event.getButton())) {
         DebuggerClient.INSTANCE.request();
      }

      if (event.getAction() == 1 && ClientSetup.SPHERE_SCAN.m_90830_(event.getButton())) {
         LidarClient.INSTANCE.requestSphereScan();
      }

      if (event.getButton() == 1
         && event.getAction() == 1
         && LidarClient.INSTANCE.holdingScanner()
         && Minecraft.m_91087_().f_91074_ != null
         && !Minecraft.m_91087_().f_91074_.m_6144_()
         && !interactiveGhost()) {
         LidarClient.INSTANCE.requestFullScan();
      }
   }

   @SubscribeEvent
   public static void scroll(MouseScrollingEvent event) {
      if (LidarClient.INSTANCE.isActive() && LidarClient.INSTANCE.holdingScanner() && Minecraft.m_91087_().f_91080_ == null) {
         LidarClient.INSTANCE.resizeCone(event.getScrollDelta());
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void keypad(Key event) {
      if (Minecraft.m_91087_().f_91080_ == null && event.getAction() == 1) {
         if (ClientSetup.FULL_SCAN.m_90832_(event.getKey(), event.getScanCode())) {
            LidarClient.INSTANCE.requestFullScan();
         }

         if (ClientSetup.SPHERE_SCAN.m_90832_(event.getKey(), event.getScanCode())) {
            LidarClient.INSTANCE.requestSphereScan();
         }

         if (ClientSetup.DEBUG_SCAN.m_90832_(event.getKey(), event.getScanCode())) {
            DebuggerClient.INSTANCE.request();
         }

         if (event.getKey() == 334 && ClientSetup.CONE_UP.m_90864_()) {
            KeyMapping.m_90835_(ClientSetup.CONE_UP.getKey());
         }

         if (event.getKey() == 333 && ClientSetup.CONE_DOWN.m_90864_()) {
            KeyMapping.m_90835_(ClientSetup.CONE_DOWN.getKey());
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
      if (LidarClient.INSTANCE.isDark() || Minecraft.m_91087_().f_91073_.m_8055_(event.getTarget().m_82425_()).m_60734_() instanceof GhostBlock) {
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
      Minecraft mc = Minecraft.m_91087_();
      return mc.f_91073_ != null
         && mc.f_91077_ instanceof BlockHitResult hit
         && mc.f_91073_.m_8055_(hit.m_82425_()).m_60734_() instanceof GhostBlock ghost
         && ghost.interactive();
   }
}
