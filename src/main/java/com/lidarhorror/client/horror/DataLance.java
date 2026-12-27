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
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !StoryClient.won) {
         PointMemory memory = LidarClient.INSTANCE.memory();
         memory.hideSource(beam.source());
         Vec3 delta = beam.to().subtract(beam.from());
         int count = Math.max(8, (int)(delta.length() * (beam.firing() ? 45 : 9)));
         Random random = new Random(beam.source() * 31L + mc.level.getGameTime());

         for (int i = 0; i < count; i++) {
            if (beam.firing() || i % 7 <= 3) {
               Vec3 at = beam.from().add(delta.scale((double)i / count));
               double width = beam.firing() ? 0.1 : 0.018;
               at = at.add((random.nextDouble() - 0.5) * width, (random.nextDouble() - 0.5) * width, (random.nextDouble() - 0.5) * width);
               if (mc.player == null || !(at.distanceToSqr(mc.player.getEyePosition()) < 0.49)) {
                  memory.addTagged(at.x, at.y, at.z, beam.firing() ? -15263745 : -1644166976, memory.shutterSeconds(), beam.source());
               }
            }
         }

         UNTIL.put(beam.source(), mc.level.getGameTime() + (beam.firing() ? 9 : 30));
      }
   }

   public static void tick() {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         clear();
      } else {
         Iterator<Entry<Integer, Long>> it = UNTIL.entrySet().iterator();

         while (it.hasNext()) {
            Entry<Integer, Long> e = it.next();
            if (level.getGameTime() >= e.getValue()) {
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
