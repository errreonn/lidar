package com.lidarhorror.client.render;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.HitOverlay;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class LidarHud {
   private static final int WHITE = -1841692;
   private static final int MUTED = -6906213;

   public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
      Minecraft mc = Minecraft.m_91087_();
      LidarClient lidar = LidarClient.INSTANCE;
      DebuggerClient debugger = DebuggerClient.INSTANCE;
      if (lidar.isActive() && !mc.f_91066_.f_92062_ && !mc.f_91066_.f_92063_) {
         int x = 10;
         int y = 10;
         int panelWidth = Math.min(242, width - 20);
         graphics.m_280509_(x - 4, y - 4, x + panelWidth, y + 49, -1174405120);
         graphics.m_280056_(
            mc.f_91062_,
            "LiDAR / " + (debugger.visible() ? "DEBUGGER" : Component.m_237115_(lidar.displayedMode().translationKey()).getString()),
            x,
            y,
            -1841692,
            false
         );
         int usedBytes = lidar.displayedMemoryBytes();
         int memoryKiB = lidar.upgrades().memoryKiB();
         boolean interference = HorrorClient.INSTANCE.interference() > 0.1F && mc.f_91073_.m_46467_() % 7L < 2L;
         String memoryDigits = Integer.toString(usedBytes);
         if (interference && memoryDigits.length() > 1) {
            memoryDigits = memoryDigits.substring(0, memoryDigits.length() - 1) + "?";
         }

         graphics.m_280056_(mc.f_91062_, "MEM " + memoryDigits + "B/" + memoryKiB + "KB  PTS " + lidar.memory().size(), x, y + 13, -1841692, false);
         int barWidth = panelWidth - 5;
         graphics.m_280509_(x, y + 25, x + barWidth, y + 27, -14407128);
         graphics.m_280509_(x, y + 25, x + barWidth * usedBytes / (memoryKiB * 1024), y + 27, -1841692);
         String status = MemoryEffects.powerCut() ? "no_signal" : (lidar.isScanning() ? "scanning" : "ready");
         graphics.m_280614_(
            mc.f_91062_,
            (Component)(debugger.visible()
               ? debugger.hudStatus()
               : (interference ? Component.m_237113_("SIGNAL ?") : Component.m_237115_("hud.lidar." + status))),
            x,
            y + 32,
            -6906213,
            false
         );
         if (debugger.visible()) {
            graphics.m_280509_(x, y + 44, x + (int)(barWidth * debugger.progress()), y + 45, -1841692);
         } else if (lidar.displayedMode().isSweep()) {
            graphics.m_280509_(x, y + 44, x + (int)(barWidth * lidar.sweepProgress()), y + 45, -1841692);
         } else {
            graphics.m_280614_(
               mc.f_91062_, Component.m_237110_("hud.lidar.cone", new Object[]{Math.round(lidar.coneDegrees())}), x + 100, y + 32, -6906213, false
            );
         }

         String scannerState = lidar.isScanning() ? (lidar.displayedMode().isSweep() ? "AUTO" : "SCAN") : "STBY";
         graphics.m_280056_(mc.f_91062_, scannerState, width - mc.f_91062_.m_92895_(scannerState) - 12, 12, -6906213, false);
         if (lidar.isScanning() && lidar.displayedMode().isSweep() && mc.f_91080_ == null) {
            if (lidar.isSphereScan()) {
               sphereLine(graphics, lidar, width, height);
            } else {
               int scanLine = (int)((height - 1) * lidar.sweepProgress());
               graphics.m_280509_(width / 20, scanLine, width * 19 / 20, scanLine + 1, 1083086482);
            }
         }

         if (mc.f_91074_.m_6060_()) {
            status(graphics, "fire", width, height);
         } else if (mc.f_91074_.m_5830_()) {
            status(graphics, "obstructed", width, height);
         } else if (mc.f_91074_.m_5842_()) {
            status(graphics, "submerged", width, height);
         }

         if (mc.f_91077_ != null && mc.f_91077_.m_6662_() != Type.MISS && mc.f_91077_.m_82450_().m_82557_(mc.f_91074_.m_146892_()) <= 25.0) {
            graphics.m_280509_(width / 2 - 1, height / 2 + 8, width / 2 + 2, height / 2 + 10, -6906213);
         }

         debugger.render(graphics, width, height);
         HitOverlay.render(graphics, width, height);
      }
   }

   private static void sphereLine(GuiGraphics graphics, LidarClient lidar, int width, int height) {
      double y = lidar.visibleSphereStripeY();
      double radius = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      if (!(radius < 1.0E-4)) {
         Matrix4f matrix = lidar.renderer().surfaceSampler().sphereHudProjection();
         Vector4f point = new Vector4f();
         double lastX = 0.0;
         double lastY = 0.0;
         boolean previous = false;

         for (int i = 0; i <= 720; i++) {
            double angle = i * Math.PI / 360.0;
            point.set((float)(Math.cos(angle) * radius), (float)y, (float)(Math.sin(angle) * radius), 0.0F).mul(matrix);
            double px = (point.x / point.w * 0.5 + 0.5) * width;
            double py = (0.5 - point.y / point.w * 0.5) * height;
            boolean visible = point.w > 0.0F && px >= 0.0 && px < width && py >= 0.0 && py < height;
            if (visible && previous) {
               int steps = (int)Math.ceil(Math.max(Math.abs(px - lastX), Math.abs(py - lastY)));

               for (int step = 0; step <= steps; step++) {
                  double t = steps == 0 ? 0.0 : (double)step / steps;
                  int x = (int)Math.round(lastX + (px - lastX) * t);
                  int sy = (int)Math.round(lastY + (py - lastY) * t);
                  graphics.m_280509_(x, sy, x + 1, sy + 1, 1619957394);
               }
            }

            previous = visible;
            lastX = px;
            lastY = py;
         }
      }
   }

   private static void status(GuiGraphics graphics, String key, int width, int height) {
      graphics.m_280653_(Minecraft.m_91087_().f_91062_, Component.m_237115_("hud.lidar." + key), width / 2, height - 66, -1841692);
   }
}
