package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.network.BossBeamMessage;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

public class DataLance {
   private static final HashMap<Integer, Long> UNTIL = new HashMap<>();

   public static void receive(BossBeamMessage beam) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && !StoryClient.won) {
         PointMemory memory = LidarClient.INSTANCE.memory();
         memory.hideSource(beam.source());
         Vec3 delta = beam.to().m_82546_(beam.from());
         int count = Math.max(8, (int)(delta.m_82553_() * (beam.firing() ? 45 : 9)));
         Random random = new Random(beam.source() * 31L + mc.f_91073_.m_46467_());

         for (int i = 0; i < count; i++) {
            if (beam.firing() || i % 7 <= 3) {
               Vec3 at = beam.from().m_82549_(delta.m_82490_((double)i / count));
               double width = beam.firing() ? 0.1 : 0.018;
               at = at.m_82520_((random.nextDouble() - 0.5) * width, (random.nextDouble() - 0.5) * width, (random.nextDouble() - 0.5) * width);
               if (mc.f_91074_ == null || !(at.m_82557_(mc.f_91074_.m_146892_()) < 0.49)) {
                  memory.addTagged(at.f_82479_, at.f_82480_, at.f_82481_, beam.firing() ? -15263745 : -1644166976, memory.shutterSeconds(), beam.source());
               }
            }
         }

         UNTIL.put(beam.source(), mc.f_91073_.m_46467_() + (beam.firing() ? 9 : 30));
      }
   }

   public static void tick() {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level == null) {
         clear();
      } else {
         Iterator<Entry<Integer, Long>> it = UNTIL.entrySet().iterator();

         while (it.hasNext()) {
            Entry<Integer, Long> e = it.next();
            if (level.m_46467_() >= e.getValue()) {
               LidarClient.INSTANCE.memory().hideSource(e.getKey());
               it.remove();
            }
         }
      }
   }

   public static void clear() {
      for (int id : UNTIL.keySet()) {
         LidarClient.INSTANCE.memory().hideSource(id);
      }

      UNTIL.clear();
   }
}
