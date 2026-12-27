package com.lidarhorror.client.horror;

import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class HitOverlay {
   private static List<HitOverlay.Dot> hand = List.of();

   public static void prepareHand(long seed) {
      AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(ManifestationForm.HAND, 3.0, seed, 0.0F);
      Random random = new Random(seed);
      ArrayList<HitOverlay.Dot> dots = new ArrayList<>();
      boolean left = (seed & 1L) == 0L;

      for (int i = 0; i < 2400; i++) {
         AnomalyGeometry.Point p = mesh.sample(random);
         double x = (left ? 0.15 : 0.85) + (left ? -1 : 1) * p.x() / Math.max(0.01, mesh.width()) * 0.24;
         double y = 0.79 - p.y() / mesh.height() * 0.67;
         dots.add(new HitOverlay.Dot(x, y, 150 + random.nextInt(105), random.nextDouble()));
      }

      hand = List.copyOf(dots);
   }

   public static void render(GuiGraphics graphics, int width, int height) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91080_ == null && mc.f_91074_ != null && mc.f_91074_.m_6084_()) {
         int code = HitAftermath.code();
         float age = HitAftermath.age();
         float progress = HitAftermath.progress();
         if (code == HitAftereffect.HAND_PRINT.code || code == HitAftereffect.FACE_IN_BLACK.code) {
            graphics.m_280168_().m_85836_();
            graphics.m_280168_().m_252880_(0.0F, 0.0F, 400.0F);

            try {
               if (code == HitAftereffect.HAND_PRINT.code) {
                  float recovery = HitAftermath.recovery();
                  float alpha = Math.min(1.0F, (1.0F - progress) * 4.0F);
                  int size = Math.max(1, height / 360);

                  for (HitOverlay.Dot dot : hand) {
                     if (dot.order >= recovery) {
                        int x = (int)(dot.x * width);
                        int y = (int)(dot.y * height);
                        graphics.m_280509_(x, y, x + size, y + size, (int)(alpha * 230.0F) << 24 | dot.red << 16);
                     }
                  }
               } else if (code == HitAftereffect.FACE_IN_BLACK.code) {
                  int darkness = (int)(255.0 * Math.max(0.0, Math.min(1.0, (0.8 - age) / 0.45)));
                  if (darkness > 0) {
                     graphics.m_280509_(0, 0, width, height, darkness << 24);
                  }

                  graphics.m_280262_();
                  WorldImprints.renderOnly(HitAftermath.source());
               }
            } finally {
               graphics.m_280168_().m_85849_();
            }
         }
      }
   }

   private record Dot(double x, double y, int red, double order) {
   }
}
