/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.network.chat.Component
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraftforge.client.gui.overlay.ForgeGui
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.joml.Vector4f
 */
package com.lidarhorror.client.render;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.HitOverlay;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public class LidarHud {
    private static final int WHITE = -1841692;
    private static final int MUTED = -6906213;

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LidarClient lidar = LidarClient.INSTANCE;
        DebuggerClient debugger = DebuggerClient.INSTANCE;
        if (!lidar.isActive() || mc.options.hideGui || mc.options.renderDebug) {
            return;
        }
        int x = 10;
        int y = 10;
        int panelWidth = Math.min(242, width - 20);
        graphics.lambda$renderItem$3(x - 4, y - 4, x + panelWidth, y + 49, -1174405120);
        graphics.lambda$renderItem$3(mc.font, "LiDAR / " + (debugger.visible() ? "DEBUGGER" : Component.translatable((String)lidar.displayedMode().translationKey()).getString()), x, y, -1841692, false);
        int usedBytes = lidar.displayedMemoryBytes();
        int memoryKiB = lidar.upgrades().memoryKiB();
        boolean interference = HorrorClient.INSTANCE.interference() > 0.1f && mc.level.getGameTime() % 7L < 2L;
        Object memoryDigits = Integer.toString(usedBytes);
        if (interference && ((String)memoryDigits).length() > 1) {
            memoryDigits = ((String)memoryDigits).substring(0, ((String)memoryDigits).length() - 1) + "?";
        }
        graphics.lambda$renderItem$3(mc.font, "MEM " + (String)memoryDigits + "B/" + memoryKiB + "KB  PTS " + lidar.memory().size(), x, y + 13, -1841692, false);
        int barWidth = panelWidth - 5;
        graphics.lambda$renderItem$3(x, y + 25, x + barWidth, y + 27, -14407128);
        graphics.lambda$renderItem$3(x, y + 25, x + barWidth * usedBytes / (memoryKiB * 1024), y + 27, -1841692);
        String status = MemoryEffects.powerCut() ? "no_signal" : (lidar.isScanning() ? "scanning" : "ready");
        graphics.lambda$renderItem$3(mc.font, (Component)(debugger.visible() ? debugger.hudStatus() : (interference ? Component.score((String)"SIGNAL ?") : Component.translatable((String)("hud.lidar." + status)))), x, y + 32, -6906213, false);
        if (debugger.visible()) {
            graphics.lambda$renderItem$3(x, y + 44, x + (int)((double)barWidth * debugger.progress()), y + 45, -1841692);
        } else if (lidar.displayedMode().isSweep()) {
            graphics.lambda$renderItem$3(x, y + 44, x + (int)((double)barWidth * lidar.sweepProgress()), y + 45, -1841692);
        } else {
            graphics.lambda$renderItem$3(mc.font, (Component)Component.lambda$getString$0((String)"hud.lidar.cone", (Object[])new Object[]{Math.round(lidar.coneDegrees())}), x + 100, y + 32, -6906213, false);
        }
        String scannerState = lidar.isScanning() ? (lidar.displayedMode().isSweep() ? "AUTO" : "SCAN") : "STBY";
        graphics.lambda$renderItem$3(mc.font, scannerState, width - mc.font.getSplitter(scannerState) - 12, 12, -6906213, false);
        if (lidar.isScanning() && lidar.displayedMode().isSweep() && mc.screen == null) {
            if (lidar.isSphereScan()) {
                LidarHud.sphereLine(graphics, lidar, width, height);
            } else {
                int scanLine = (int)((double)(height - 1) * lidar.sweepProgress());
                graphics.lambda$renderItem$3(width / 20, scanLine, width * 19 / 20, scanLine + 1, 1083086482);
            }
        }
        if (mc.player.isOnFire()) {
            LidarHud.status(graphics, "fire", width, height);
        } else if (mc.player.isInWall()) {
            LidarHud.status(graphics, "obstructed", width, height);
        } else if (mc.player.isUnderWater()) {
            LidarHud.status(graphics, "submerged", width, height);
        }
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS && mc.hitResult.getLocation().lengthSqr(mc.player.getEyePosition()) <= 25.0) {
            graphics.lambda$renderItem$3(width / 2 - 1, height / 2 + 8, width / 2 + 2, height / 2 + 10, -6906213);
        }
        debugger.render(graphics, width, height);
        HitOverlay.render(graphics, width, height);
    }

    private static void sphereLine(GuiGraphics graphics, LidarClient lidar, int width, int height) {
        double y = lidar.visibleSphereStripeY();
        double radius = Math.sqrt(Math.max(0.0, 1.0 - y * y));
        if (radius < 1.0E-4) {
            return;
        }
        Matrix4f matrix = lidar.renderer().surfaceSampler().sphereHudProjection();
        Vector4f point = new Vector4f();
        double lastX = 0.0;
        double lastY = 0.0;
        boolean previous = false;
        for (int i = 0; i <= 720; ++i) {
            boolean visible;
            double angle = (double)i * Math.PI / 360.0;
            point.set((float)(Math.cos(angle) * radius), (float)y, (float)(Math.sin(angle) * radius), 0.0f).mul((Matrix4fc)matrix);
            double px = ((double)(point.x / point.w) * 0.5 + 0.5) * (double)width;
            double py = (0.5 - (double)(point.y / point.w) * 0.5) * (double)height;
            boolean bl = visible = point.w > 0.0f && px >= 0.0 && px < (double)width && py >= 0.0 && py < (double)height;
            if (visible && previous) {
                int steps = (int)Math.ceil(Math.max(Math.abs(px - lastX), Math.abs(py - lastY)));
                for (int step = 0; step <= steps; ++step) {
                    double t = steps == 0 ? 0.0 : (double)step / (double)steps;
                    int x = (int)Math.round(lastX + (px - lastX) * t);
                    int sy = (int)Math.round(lastY + (py - lastY) * t);
                    graphics.lambda$renderItem$3(x, sy, x + 1, sy + 1, 1619957394);
                }
            }
            previous = visible;
            lastX = px;
            lastY = py;
        }
    }

    private static void status(GuiGraphics graphics, String key, int width, int height) {
        graphics.lambda$renderItem$3(Minecraft.getInstance().font, (Component)Component.translatable((String)("hud.lidar." + key)), width / 2, height - 66, -1841692);
    }
}

