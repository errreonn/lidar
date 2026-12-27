package com.lidarhorror.client.debug;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.joml.Matrix4f;

/** Инструмент вырезан. Пустые методы оставлены, чтобы не ломать вызовы в эффектах. */
public class DebuggerClient {
   public static final DebuggerClient INSTANCE = new DebuggerClient();

   public boolean exclusive() { return false; }
   public int severity() { return 0; }
   public boolean visible() { return false; }
   public double progress() { return 0.0; }
   public void tick() {}
   public void camera(ComputeCameraAngles event) {}
   public void frame(RenderLevelStageEvent event, Matrix4f view) {}
   public void cancel(boolean feedback) {}
   public void reset() {}
   public float interference() { return 0.0F; }
   public boolean suppressInterference() { return false; }
   public Component hudStatus() { return Component.empty(); }
   public void render(GuiGraphics graphics, int width, int height) {}
}
