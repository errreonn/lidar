package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EchoPlacement;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class MemoryEchoes {
   public static MemoryEchoes.Result emit(PointMemory memory, Manifestation form, Vec3 player, int copies) {
      int historySize = memory.size();
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (historySize != 0 && level != null) {
         boolean reference = LidarClient.INSTANCE.upgrades().perception() == 3 && AnomalyFaceColors.available();
         AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0F, reference);
         Random random = new Random(form.seed());
         ArrayList<Vec3> anchors = new ArrayList<>();
         ArrayList<Manifestation> placements = new ArrayList<>();
         ArrayList<PointMemory.Mask> groups = new ArrayList<>();
         HashMap<MemoryEchoes.FloorKey, Optional<AnomalyPlacement.Spot>> floors = new HashMap<>();
         int added = 0;
         int completed = 0;

         for (int copy = 0; copy < copies; copy++) {
            double targetX = form.x();
            double targetZ = form.z();
            if (copies > 1) {
               double angle = copy * 2.39996323 + random.nextDouble() * 0.4;
               double radius = 4 + copy % 5 * 3;
               targetX = player.f_82479_ + Math.cos(angle) * radius;
               targetZ = player.f_82481_ + Math.sin(angle) * radius;
            }

            AnomalyPlacement.Spot spot = null;
            double best = Double.POSITIVE_INFINITY;

            for (int attempt = 0; attempt < 128; attempt++) {
               int index = random.nextInt(historySize);
               int slot = memory.slotFromOldest(index);
               if ((memory.color(slot) & 0xFF) != 0 && memory.source(slot) == 0) {
                  double x = memory.x(slot);
                  double z = memory.z(slot);
                  double dy = Math.abs(memory.y(slot) - player.f_82480_);
                  double distance = (x - player.f_82479_) * (x - player.f_82479_) + (z - player.f_82481_) * (z - player.f_82481_);
                  if (!(distance < 9.0) && !(distance > 1024.0) && !(dy > 8.0)) {
                     double score = (x - targetX) * (x - targetX) + (z - targetZ) * (z - targetZ) + index * 6.0 / historySize;
                     if (!(score >= best)) {
                        Vec3 recorded = new Vec3(x, memory.y(slot), z);
                        MemoryEchoes.FloorKey key = new MemoryEchoes.FloorKey(BlockPos.m_274446_(recorded), recorded.f_82480_);
                        AnomalyPlacement.Spot candidate = floors.computeIfAbsent(key, ignored -> Optional.ofNullable(EchoPlacement.find(level, recorded)))
                           .orElse(null);
                        if (candidate != null) {
                           boolean occupied = false;

                           for (Vec3 prior : anchors) {
                              if (prior.m_82557_(candidate.feet()) < 1.5) {
                                 occupied = true;
                                 break;
                              }
                           }

                           if (!occupied) {
                              score += Math.abs(candidate.feet().f_82480_ - recorded.f_82480_) * 0.5;
                              if (score < best) {
                                 best = score;
                                 spot = candidate;
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (spot != null) {
               Vec3 anchor = spot.feet();
               anchors.add(anchor);
               double yaw = Math.toRadians(form.yaw()) + (copies > 1 ? random.nextDouble() * Math.PI * 2.0 : 0.0);
               double cos = Math.cos(yaw);
               double sin = Math.sin(yaw);
               Manifestation placed = new Manifestation(
                  form.id(),
                  form.form(),
                  anchor.f_82479_,
                  anchor.f_82480_,
                  anchor.f_82481_,
                  (float)Math.toDegrees(yaw),
                  form.form().fullBody() ? spot.height() : form.height(),
                  form.durationTicks(),
                  form.seed(),
                  form.density()
               );
               int first = memory.size();
               int targetCount = form.form() == ManifestationForm.FRACTURE ? 48 : 2500;
               int points = 0;

               for (int attemptx = 0; attemptx < targetCount * 24 && points < targetCount; attemptx++) {
                  AnomalyGeometry.Point p = mesh.sample(random);
                  double y = p.y() + placed.modelOffsetY();
                  if (!form.form().fullBody() || !(y < 0.0) && !(y > placed.height())) {
                     int color = reference ? AnomalyFaceColors.sample(mesh.face(), p, -16776961) : -16776961;
                     memory.addTagged(
                        anchor.f_82479_ + cos * p.x() - sin * p.z(),
                        anchor.f_82480_ + y,
                        anchor.f_82481_ + sin * p.x() + cos * p.z(),
                        color,
                        memory.shutterSeconds(),
                        form.id()
                     );
                     points++;
                  }
               }

               if (points > 0) {
                  completed++;
                  placements.add(placed);
                  groups.add(memory.sourceSince(form.id(), first));
               }

               added += points;
            }
         }

         return new MemoryEchoes.Result(completed, added, List.copyOf(placements), List.copyOf(groups));
      } else {
         return new MemoryEchoes.Result(0, 0, List.of(), List.of());
      }
   }

   private record FloorKey(BlockPos cell, double sampledY) {
   }

   public record Result(int copies, int points, List<Manifestation> placements, List<PointMemory.Mask> groups) {
   }
}
