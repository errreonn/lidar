/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphics
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class HitOverlay {
    private static List<Dot> hand = List.of();

    public static void prepareHand(long seed) {
        AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(ManifestationForm.HAND, 3.0, seed, 0.0f);
        Random random = new Random(seed);
        ArrayList<Dot> dots = new ArrayList<Dot>();
        boolean left = (seed & 1L) == 0L;
        for (int i = 0; i < 2400; ++i) {
            AnomalyGeometry.Point p = mesh.sample(random);
            double x = (left ? 0.15 : 0.85) + (double)(left ? -1 : 1) * p.x() / Math.max(0.01, mesh.width()) * 0.24;
            double y = 0.79 - p.y() / mesh.height() * 0.67;
            dots.add(new Dot(x, y, 150 + random.nextInt(105), random.nextDouble()));
        }
        hand = List.copyOf(dots);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void render(GuiGraphics graphics, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !mc.player.isAlive()) {
            return;
        }
        int code = HitAftermath.code();
        float age = HitAftermath.age();
        float progress = HitAftermath.progress();
        if (code != HitAftereffect.HAND_PRINT.code && code != HitAftereffect.FACE_IN_BLACK.code) {
            return;
        }
        graphics.lambda$renderItem$1().lambda$new$0();
        graphics.lambda$renderItem$1().lambda$new$0(0.0f, 0.0f, 400.0f);
        try {
            if (code == HitAftereffect.HAND_PRINT.code) {
                float recovery = HitAftermath.recovery();
                float alpha = Math.min(1.0f, (1.0f - progress) * 4.0f);
                int size = Math.max(1, height / 360);
                for (Dot dot : hand) {
                    if (!(dot.order >= (double)recovery)) continue;
                    int x = (int)(dot.x * (double)width);
                    int y = (int)(dot.y * (double)height);
                    graphics.lambda$renderItem$3(x, y, x + size, y + size, (int)(alpha * 230.0f) << 24 | dot.red << 16);
                }
            } else if (code == HitAftereffect.FACE_IN_BLACK.code) {
                int darkness = (int)(255.0 * Math.max(0.0, Math.min(1.0, (0.8 - (double)age) / 0.45)));
                if (darkness > 0) {
                    graphics.lambda$renderItem$3(0, 0, width, height, darkness << 24);
                }
                graphics.flush();
                WorldImprints.renderOnly(HitAftermath.source());
            }
        }
        finally {
            graphics.lambda$renderItem$1().popPose();
        }
    }

    private record Dot(double x, double y, int red, double order) {
    }
}

