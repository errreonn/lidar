package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.debug.SurfaceReality;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EchoPlacement;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import com.lidarhorror.network.HorrorMessage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class MemoryEffects {
   private static final Map<Integer, MemoryEffects.Effect> EFFECTS = new LinkedHashMap<>();
   private static final Map<PointMemory, LinkedHashMap<Integer, MemoryEffects.Effect>> ARCHIVE = new WeakHashMap<>();
   private static ArrayDeque<MemoryEffects.Frame> FRAMES = new ArrayDeque<>();
   private static final Map<ResourceKey<Level>, ArrayDeque<MemoryEffects.Frame>> HISTORY = new HashMap<>();
   private static double scanStart;
   private static int scans;
   private static int rewriteIndex;
   private static long powerUntil;
   private static long darkUntil;
   private static long disarmedUntil;

   public static void dimension(ResourceKey<Level> key) {
      FRAMES = HISTORY.computeIfAbsent(key, k -> new ArrayDeque<>());
      scanStart = 0.0;
      scans = 0;
   }

   public static void clearDimensions() {
      HISTORY.clear();
      FRAMES = new ArrayDeque<>();
   }

   public static void forgetDimension(ResourceKey<Level> key) {
      HISTORY.remove(key);
   }

   public static boolean disarmed() {
      ClientLevel l = Minecraft.m_91087_().f_91073_;
      return l != null && l.m_46467_() < disarmedUntil;
   }

   public static void disarmed(int ticks) {
      ClientLevel l = Minecraft.m_91087_().f_91073_;
      if (l != null) {
         disarmedUntil = ticks <= 0 ? 0L : l.m_46467_() + ticks;
      }
   }

   public static boolean powerCut() {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      return level != null && level.m_46467_() < powerUntil;
   }

   public static boolean forceDark() {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      return level != null && level.m_46467_() < darkUntil;
   }

   public static void power(int ticks, boolean dark) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != null) {
         powerUntil = level.m_46467_() + ticks;
         if (dark) {
            darkUntil = powerUntil;
         }
      }
   }

   public static void darkness(int ticks) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != null) {
         darkUntil = level.m_46467_() + ticks;
      }
   }

   public static void scanStarted() {
      scans++;
      scanStart = LidarClient.INSTANCE.memory().shutterSeconds();
      ArrayList<Integer> remove = new ArrayList<>();

      for (MemoryEffects.Effect e : EFFECTS.values()) {
         if (!e.pending) {
            int type = e.message.kind();
            if (type == 2 && !e.changed) {
               PointMemory memory = LidarClient.INSTANCE.memory();
               PointMemory.Mask broken = memory.selectWhere((x, y, z, c, s) -> s == e.message.id() && Math.floorMod(Double.hashCode(y), 11) != 0);
               MemoryTransitions.conceal(memory, broken, true);
               e.changed = true;
            } else if (type == 10 && scans > e.scan + 2) {
               remove.add(e.message.id());
            }
         }
      }

      remove.forEach(id -> remove(id, true));
   }

   public static void scanCompleted() {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91074_ != null) {
         PointMemory m = LidarClient.INSTANCE.memory();
         double since = Math.max(0.0, Math.min(scanStart, m.shutterSeconds() - 3.0));
         int lo = 0;
         int hi = m.size();

         while (lo < hi) {
            int mid = lo + hi >>> 1;
            if (m.born(m.slotFromOldest(mid)) < since) {
               lo = mid + 1;
            } else {
               hi = mid;
            }
         }

         ArrayList<MemoryEffects.Sample> samples = new ArrayList<>();
         Vec3 eye = mc.f_91074_.m_146892_();
         int stride = Math.max(1, (m.size() - lo) / 12000);

         for (int i = lo; i < m.size(); i += stride) {
            int slot = m.slotFromOldest(i);
            if (m.source(slot) == 0 && (m.color(slot) & 0xFF) != 0) {
               samples.add(new MemoryEffects.Sample(m.x(slot) - eye.f_82479_, m.y(slot) - eye.f_82480_, m.z(slot) - eye.f_82481_, m.color(slot)));
            }
         }

         if (!samples.isEmpty()) {
            FRAMES.addLast(new MemoryEffects.Frame(eye, mc.f_91074_.m_146908_(), mc.f_91074_.m_20186_() - eye.f_82480_, List.copyOf(samples)));

            while (FRAMES.size() > 8) {
               FRAMES.removeFirst();
            }
         }
      }
   }

   public static void begin(HorrorMessage message) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && mc.f_91074_ != null && message.kind() != 13) {
         if (message.kind() == 4) {
            eraseHead(message.id());
         } else {
            remove(message.id());
            MemoryEffects.Effect e = new MemoryEffects.Effect(message, mc.f_91073_.m_46467_() + Math.max(20, message.duration()), scans);
            EFFECTS.put(message.id(), e);
            PointMemory m = LidarClient.INSTANCE.memory();
            int firstIndex = m.size();
            Vec3 center = new Vec3(message.x(), message.y(), message.z());
            m.sourceSeverity(message.id(), message.kind() != 5 && message.kind() != 9 && message.kind() != 14 ? 2 : 3);
            switch (message.kind()) {
               case 1:
                  afterPulse(message);
                  break;
               case 2:
                  line(message, 280);
                  break;
               case 3:
                  footprint(message, center);
                  break;
               case 4:
                  eraseHead(message.id());
                  break;
               case 5:
                  figure(message, center, false);
                  break;
               case 6:
                  NegativeSpace.begin(message.id(), message.x(), message.y(), message.z(), message.height());
                  break;
               case 7:
                  Vec3 forward = center.m_82546_(mc.f_91074_.m_20182_()).m_82542_(1.0, 0.0, 1.0).m_82541_();
                  e.forward = forward;
                  double floor = mc.f_91074_.m_20186_();
                  e.mask = m.selectWhere(
                     (x, y, z, c, s) -> {
                        double dx = x - center.f_82479_;
                        double dz = z - center.f_82481_;
                        double across = dx * forward.f_82481_ - dz * forward.f_82479_;
                        double depth = dx * forward.f_82479_ + dz * forward.f_82481_;
                        return s == 0
                           && Math.abs(across) < 1.35 + 0.09 * Math.sin(y * 7.0 + across * 3.0)
                           && Math.abs(depth) < 0.4
                           && y > floor - 0.08
                           && y < floor + 2.75;
                     }
                  );
                  corridor(message, new Vec3(center.f_82479_, floor, center.f_82481_));
                  break;
               case 8:
                  copyFrame(message);
               case 9:
               case 10:
               case 13:
               case 15:
               default:
                  break;
               case 11:
                  turnHead(e, (int)message.yaw());
                  break;
               case 12:
                  e.mask = m.selectWhere(
                     (x, y, z, c, s) -> s == 0
                        && Math.abs(y - center.f_82480_) < 0.15
                        && Math.abs(x - center.f_82479_) < 1.15 + 0.12 * Math.sin(z * 5.0)
                        && Math.abs(z - center.f_82481_) < 1.15 + 0.1 * Math.cos(x * 7.0)
                  );
                  hole(message, center);
                  break;
               case 14:
                  for (Vec3 at : new Vec3[]{center, center.m_82520_(4.0, 0.0, 2.0), center.m_82520_(-4.0, 0.0, 2.0)}) {
                     int first = m.size();
                     figure(message, at, true);
                     MemoryTransitions.revealUnseen(message.id(), m.sourceSince(message.id(), first));
                  }
                  break;
               case 16:
                  for (int i = 0; i < 8; i++) {
                     double a = i * Math.PI * 2.0 / 8.0;
                     m.addTagged(
                        center.f_82479_ + Math.cos(a) * 0.06,
                        center.f_82480_ + 0.015,
                        center.f_82481_ + Math.sin(a) * 0.06,
                        1987803903,
                        m.shutterSeconds(),
                        message.id()
                     );
                  }
            }

            if (message.kind() != 14) {
               if (offscreen(message.kind())) {
                  if (e.mask != null) {
                     e.pending = true;
                     PointMemory.Mask synthetic = m.sourceSince(message.id(), firstIndex);
                     m.alpha(synthetic, 0);
                     AABB area = MemoryTransitions.bounds(m, e.mask);
                     AABB added = MemoryTransitions.bounds(m, synthetic);
                     if (area == null) {
                        area = added;
                     } else if (added != null) {
                        area = area.m_82367_(added);
                     }

                     MemoryTransitions.whenUnseen(message.id(), area, () -> {
                        if (EFFECTS.get(message.id()) == e) {
                           e.pending = false;
                           m.alpha(e.mask, 0);
                           m.restore(synthetic);
                        }
                     });
                  } else if (message.kind() != 8 && message.kind() != 14) {
                     e.pending = true;
                     PointMemory.Mask synthetic = m.sourceSince(message.id(), firstIndex);
                     m.alpha(synthetic, 0);
                     MemoryTransitions.whenUnseen(message.id(), MemoryTransitions.bounds(m, synthetic), () -> {
                        if (EFFECTS.get(message.id()) == e) {
                           e.pending = false;
                           m.restore(synthetic);
                        }
                     });
                  } else {
                     MemoryTransitions.revealUnseen(message.id(), firstIndex, false);
                  }
               } else {
                  if (e.mask != null) {
                     MemoryTransitions.conceal(m, e.mask, true, message.id());
                  }

                  MemoryTransitions.revealSource(message.id(), firstIndex);
               }
            }
         }
      }
   }

   private static boolean offscreen(int kind) {
      return Set.of(2, 3, 5, 7, 8, 12, 14).contains(kind);
   }

   public static MemoryEffects.Capture rewrite(Vec3 eye, double x, double y, double z, int color) {
      Minecraft mc = Minecraft.m_91087_();
      int checked = 0;

      for (MemoryEffects.Effect e : EFFECTS.values()) {
         if (probesOpening(e, x, y, z)) {
            if (mc.f_91073_.m_46467_() < e.until - e.message.duration() + 60L) {
               return new MemoryEffects.Capture(x, y, z, color & -256, e.message.id());
            }

            checked = e.message.id();
            break;
         }
      }

      if (checked != 0) {
         remove(checked, true);
      }

      for (MemoryEffects.Effect ex : EFFECTS.values()) {
         if (!ex.pending) {
            int type = ex.message.kind();
            if (type == 10 && scans > ex.scan && scans <= ex.scan + 2 && !FRAMES.isEmpty()) {
               double distance = Math.hypot(x - eye.f_82479_, z - eye.f_82481_);
               if (distance > 3.0 && Math.abs((y - eye.f_82480_) / distance) < 0.12) {
                  MemoryEffects.Frame old = FRAMES.getFirst();
                  MemoryEffects.Sample sample = old.samples.get(Math.floorMod(rewriteIndex++, old.samples.size()));
                  double angle = Math.toRadians(mc.f_91074_.m_146908_() - old.yaw);
                  double cos = Math.cos(angle);
                  double sin = Math.sin(angle);
                  double dx = sample.x * cos - sample.z * sin;
                  double dz = sample.x * sin + sample.z * cos;
                  double oldDistance = Math.hypot(dx, dz);
                  if (oldDistance < 0.05) {
                     dx = (x - eye.f_82479_) / distance * 3.5;
                     dz = (z - eye.f_82481_) / distance * 3.5;
                  } else if (oldDistance < 3.5) {
                     double factor = 3.5 / oldDistance;
                     dx *= factor;
                     dz *= factor;
                  }

                  return new MemoryEffects.Capture(
                     eye.f_82479_ + dx, eye.f_82480_ + (y - eye.f_82480_) / distance * Math.hypot(dx, dz), eye.f_82481_ + dz, sample.color, ex.message.id()
                  );
               }
            }
         }
      }

      return new MemoryEffects.Capture(x, y, z, color, 0);
   }

   private static boolean probesOpening(MemoryEffects.Effect effect, double x, double y, double z) {
      if (effect.pending) {
         return false;
      } else {
         int kind = effect.message.kind();
         double dx = x - effect.message.x();
         double dy = y - effect.message.y();
         double dz = z - effect.message.z();
         if (kind == 12) {
            return Math.abs(dx) < 1.3 && Math.abs(dz) < 1.3 && Math.abs(dy) < 0.2;
         } else {
            return kind == 7 && effect.forward != null
               ? Math.abs(dx * effect.forward.f_82479_ + dz * effect.forward.f_82481_) < 0.4
                  && Math.abs(dx * effect.forward.f_82481_ - dz * effect.forward.f_82479_) < 1.45
                  && dy > -0.2
                  && dy < 2.8
               : false;
         }
      }
   }

   public static void capture(PointMemory memory, Vec3 eye, double x, double y, double z, int color, double born) {
      if (EFFECTS.isEmpty()) {
         memory.addCaptured(x, y, z, color, born);
         HitAftermath.refreshed(memory, x, y, z);
         NegativeSpace.refreshed(memory, x, y, z);
      } else {
         MemoryEffects.Capture c = rewrite(eye, x, y, z, color);
         memory.addTagged(c.x, c.y, c.z, c.color, born, c.source);
         if (c.source == 0) {
            HitAftermath.refreshed(memory, c.x, c.y, c.z);
            NegativeSpace.refreshed(memory, c.x, c.y, c.z);
         }
      }
   }

   public static void tick() {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != null) {
         ArrayList<Integer> done = new ArrayList<>();

         for (MemoryEffects.Effect e : EFFECTS.values()) {
            if (level.m_46467_() >= e.until) {
               done.add(e.message.id());
            }
         }

         done.forEach(MemoryEffects::remove);
      }
   }

   public static void remove(int source) {
      remove(source, false);
   }

   private static void remove(int source, boolean checkedByScan) {
      MemoryEffects.Effect e = EFFECTS.remove(source);
      if (e != null) {
         PointMemory m = LidarClient.INSTANCE.memory();
         if (e.mask == null) {
            e.mask = NegativeSpace.mask(source);
         }

         MemoryTransitions.cancelSource(source);
         NegativeSpace.remove(source, false);
         if (e.message.kind() == 17) {
            checkedByScan = true;
         }

         if (e.message.kind() == 12 || e.message.kind() == 10) {
            checkedByScan = false;
         }

         if (e.message.kind() != 6) {
            MemoryTransitions.restore(m, e.mask, checkedByScan, source);
         }

         PointMemory.Mask synthetic = m.selectWhere((x, y, z, c, s) -> s == source, true);
         if (e.message.kind() == 10) {
            MemoryTransitions.concealFine(m, synthetic, source);
         } else {
            MemoryTransitions.conceal(m, synthetic, checkedByScan, source);
         }

         if (e.mask != null || !e.moved.isEmpty()) {
            LinkedHashMap<Integer, MemoryEffects.Effect> archive = ARCHIVE.computeIfAbsent(m, k -> new LinkedHashMap<>());
            archive.put(source, e);

            while (archive.size() > 64) {
               archive.remove(archive.keySet().iterator().next());
            }
         }

         if (!e.moved.isEmpty()) {
            AABB area = new AABB(e.moved.get(0).x, e.moved.get(0).y, e.moved.get(0).z, e.moved.get(0).x, e.moved.get(0).y, e.moved.get(0).z);

            for (MemoryEffects.Moved point : e.moved) {
               area = area.m_82367_(new AABB(point.x, point.y, point.z, point.x, point.y, point.z));
            }

            MemoryTransitions.whenUnseen(area, () -> {
               for (MemoryEffects.Moved old : e.moved) {
                  if (m.generation() == old.generation && m.isStoredSlot(old.slot) && m.pageSerial(old.slot) == old.page && m.born(old.slot) == old.born) {
                     m.position(old.slot, old.x, old.y, old.z);
                  }
               }
            });
         }
      }
   }

   public static void clear(boolean history) {
      for (int source : new ArrayList<>(EFFECTS.keySet())) {
         remove(source);
      }

      if (!history) {
         disarmedUntil = 0L;
         darkUntil = 0L;
         powerUntil = 0L;
      }

      if (history) {
         FRAMES.clear();
         scans = 0;
         scanStart = 0.0;
         ARCHIVE.remove(LidarClient.INSTANCE.memory());
      }
   }

   public static Set<Integer> debugSources(DebugView view) {
      PointMemory m = LidarClient.INSTANCE.memory();
      LinkedHashSet<Integer> result = new LinkedHashSet<>();
      LinkedHashMap<Integer, MemoryEffects.Effect> effects = new LinkedHashMap<>(ARCHIVE.getOrDefault(m, new LinkedHashMap<>()));
      effects.putAll(EFFECTS);

      for (Entry<Integer, MemoryEffects.Effect> entry : effects.entrySet()) {
         MemoryEffects.Effect e = entry.getValue();
         if (!e.pending) {
            PointMemory.Mask mask = e.mask == null ? NegativeSpace.mask(entry.getKey()) : e.mask;
            if (mask != null) {
               for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
                  if (m.valid(mask, slot) && (m.color(slot) & 0xFF) == 0 && view.contains(m.x(slot), m.y(slot), m.z(slot))) {
                     result.add(entry.getKey());
                     break;
                  }
               }
            }
         }
      }

      result.addAll(HitAftermath.debugSources(view));
      return result;
   }

   public static void archiveLoss(PointMemory bank, int source, PointMemory.Mask mask) {
      if (bank != null && mask != null && mask.generation() == bank.generation()) {
         bank.sourceSeverity(source, 2);
         MemoryEffects.Effect effect = new MemoryEffects.Effect(new HorrorMessage(8, source, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 1.0F), 0L, 0);
         effect.mask = mask;
         LinkedHashMap<Integer, MemoryEffects.Effect> archive = ARCHIVE.computeIfAbsent(bank, k -> new LinkedHashMap<>());
         archive.put(source, effect);

         while (archive.size() > 64) {
            archive.remove(archive.keySet().iterator().next());
         }
      }
   }

   public static void forgetLoss(PointMemory bank, int source) {
      LinkedHashMap<Integer, MemoryEffects.Effect> archive = ARCHIVE.get(bank);
      if (archive != null) {
         archive.remove(source);
      }
   }

   public static int debugRepair(int source, SurfaceReality reality) {
      PointMemory m = LidarClient.INSTANCE.memory();
      MemoryEffects.Effect e = EFFECTS.remove(source);
      LinkedHashMap<Integer, MemoryEffects.Effect> archive = ARCHIVE.get(m);
      if (e == null && archive != null) {
         e = archive.remove(source);
      } else if (archive != null) {
         archive.remove(source);
      }

      MemoryTransitions.cancelSource(source);
      PointMemory.Mask negative = NegativeSpace.mask(source);
      NegativeSpace.remove(source, true);
      if (e == null && negative == null) {
         return 0;
      } else {
         PointMemory.Mask mask = e == null ? negative : (e.mask == null ? negative : e.mask);
         int restored = 0;
         MemoryTransitions.cancelMask(m, mask);
         if (mask != null) {
            for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
               if (m.valid(mask, slot) && m.source(slot) == 0) {
                  boolean valid = reality.valid(m.x(slot), m.y(slot), m.z(slot));
                  m.color(slot, m.color(slot) & -256 | (valid ? 255 : 0));
                  if (valid) {
                     restored++;
                  }
               }
            }
         }

         if (e != null) {
            for (MemoryEffects.Moved old : e.moved) {
               if (m.generation() == old.generation && m.isStoredSlot(old.slot) && m.pageSerial(old.slot) == old.page && m.born(old.slot) == old.born) {
                  m.position(old.slot, old.x, old.y, old.z);
               }
            }
         }

         return restored;
      }
   }

   private static void line(HorrorMessage message, int count) {
      PointMemory m = LidarClient.INSTANCE.memory();
      Random random = new Random(message.seed());

      for (int i = 0; i < count; i++) {
         double y = message.y() + (count < 10 ? random.nextDouble() : (double)i / count) * 2.5;
         m.addTagged(message.x(), y, message.z(), -16776961, m.shutterSeconds(), message.id());
      }
   }

   private static void afterPulse(HorrorMessage message) {
      Minecraft mc = Minecraft.m_91087_();
      PointMemory m = LidarClient.INSTANCE.memory();
      Vec3 eye = mc.f_91074_.m_146892_();
      Vec3 look = mc.f_91074_.m_20154_();
      Random random = new Random(message.seed());

      for (int i = 0; i < 1600; i++) {
         double angle = Math.toRadians((message.seed() % 2L == 0L ? 1 : -1) * (38.0 + random.nextDouble() * 20.0));
         Vec3 side = new Vec3(
               look.f_82479_ * Math.cos(angle) - look.f_82481_ * Math.sin(angle),
               -0.15 - random.nextDouble() * 0.4,
               look.f_82479_ * Math.sin(angle) + look.f_82481_ * Math.cos(angle)
            )
            .m_82541_();
         BlockHitResult hit = mc.f_91073_.m_45547_(new ClipContext(eye, eye.m_82549_(side.m_82490_(20.0)), Block.COLLIDER, Fluid.NONE, mc.f_91074_));
         if (hit.m_6662_() != Type.MISS) {
            Vec3 p = hit.m_82450_();
            m.addTagged(p.f_82479_, p.f_82480_, p.f_82481_, -522133249, m.shutterSeconds(), message.id());
         }
      }
   }

   private static boolean silhouette(double dx, double dy, double dz, float yaw) {
      double a = Math.toRadians(yaw);
      double x = dx * Math.cos(a) + dz * Math.sin(a);
      double z = -dx * Math.sin(a) + dz * Math.cos(a);
      return Math.abs(z) > 0.8
         ? false
         : x * x + (dy - 2.7) * (dy - 2.7) < 0.16
            || Math.abs(x) < 0.34 && dy > 0.8 && dy < 2.5
            || Math.abs(Math.abs(x) - 0.48) < 0.12 && dy > 1.0 && dy < 2.35
            || Math.abs(Math.abs(x) - 0.18) < 0.12 && dy > 0.0 && dy < 1.0;
   }

   private static void corridor(HorrorMessage message, Vec3 at) {
      Minecraft mc = Minecraft.m_91087_();
      PointMemory m = LidarClient.INSTANCE.memory();
      MemoryEffects.Frame frame = scene();
      if (frame != null) {
         Vec3 forward = at.m_82546_(mc.f_91074_.m_20182_()).m_82542_(1.0, 0.0, 1.0).m_82541_();
         Vec3 right = new Vec3(forward.f_82481_, 0.0, -forward.f_82479_);
         double a = Math.toRadians(frame.yaw);
         double cos = Math.cos(a);
         double sin = Math.sin(a);

         for (MemoryEffects.Sample p : frame.samples) {
            double across = p.x * cos + p.z * sin;
            double depth = -p.x * sin + p.z * cos;
            double up = p.y - frame.floor;
            if (!(Math.abs(across) > 2.2) && !(depth < 0.5) && !(depth > 11.0) && !(up < -0.2) && !(up > 3.1)) {
               Vec3 result = at.m_82549_(right.m_82490_(across * 0.72)).m_82549_(forward.m_82490_(depth - 0.45)).m_82520_(0.0, up, 0.0);
               m.addTagged(result.f_82479_, result.f_82480_, result.f_82481_, p.color, m.shutterSeconds(), message.id());
            }
         }
      }
   }

   private static void hole(HorrorMessage message, Vec3 at) {
      PointMemory m = LidarClient.INSTANCE.memory();
      MemoryEffects.Frame frame = scene();
      if (frame != null) {
         double a = Math.toRadians(frame.yaw);
         double cos = Math.cos(a);
         double sin = Math.sin(a);

         for (MemoryEffects.Sample p : frame.samples) {
            double x = p.x * cos + p.z * sin;
            double z = -p.x * sin + p.z * cos;
            double y = p.y - frame.floor;
            if (!(Math.abs(x) > 2.0) && !(z < 0.5) && !(z > 6.0) && !(y < -0.15) && !(y > 3.1)) {
               m.addTagged(
                  at.f_82479_ + x * 0.58, at.f_82480_ - 0.08 - (z - 0.5) * 0.5, at.f_82481_ + (y - 1.5) * 0.72, p.color, m.shutterSeconds(), message.id()
               );
            }
         }
      }
   }

   private static void copyFrame(HorrorMessage message) {
      PointMemory m = LidarClient.INSTANCE.memory();
      int size = m.size();
      int step = Math.max(1, size / 22000);
      Vec3 here = Minecraft.m_91087_().f_91074_.m_20182_();
      double dx = 1.6 + (message.seed() & 3L) * 0.18;
      double dz = 1.2;

      for (int i = 0; i < size; i += step) {
         int at = m.slotFromOldest(i);
         if (m.source(at) == 0 && (m.color(at) & 0xFF) > 0 && Math.abs(m.x(at) - here.f_82479_) < 18.0 && Math.abs(m.z(at) - here.f_82481_) < 18.0) {
            m.addTagged(m.x(at) + dx, m.y(at), m.z(at) + dz, m.color(at), m.shutterSeconds(), message.id());
         }
      }
   }

   private static MemoryEffects.Frame scene() {
      if (FRAMES.isEmpty()) {
         scanCompleted();
      }

      MemoryEffects.Frame best = null;
      double score = -1.0;

      for (MemoryEffects.Frame frame : FRAMES) {
         double a = Math.toRadians(frame.yaw);
         double sin = Math.sin(a);
         double cos = Math.cos(a);
         double min = Double.POSITIVE_INFINITY;
         double max = -Double.MAX_VALUE;
         int count = 0;

         for (MemoryEffects.Sample p : frame.samples) {
            double x = p.x * cos + p.z * sin;
            double z = -p.x * sin + p.z * cos;
            if (Math.abs(x) < 2.2 && z > 0.5 && z < 12.0) {
               min = Math.min(min, z);
               max = Math.max(max, z);
               count++;
            }
         }

         double value = count * Math.max(0.0, max - min);
         if (value > score) {
            score = value;
            best = frame;
         }
      }

      return best;
   }

   private static void footprint(HorrorMessage message, Vec3 center) {
      Minecraft mc = Minecraft.m_91087_();
      PointMemory memory = LidarClient.INSTANCE.memory();
      BlockHitResult hit = mc.f_91073_
         .m_45547_(new ClipContext(center.m_82520_(0.0, 0.6, 0.0), center.m_82520_(0.0, -3.0, 0.0), Block.COLLIDER, Fluid.NONE, mc.f_91074_));
      if (hit.m_6662_() != Type.MISS) {
         double floor = hit.m_82450_().f_82480_ + 0.006;
         Random random = new Random(message.seed());
         double angle = Math.toRadians(message.yaw());
         double cos = Math.cos(angle);
         double sin = Math.sin(angle);
         int written = 0;

         for (int i = 0; i < 12000 && written < 650; i++) {
            double x = (random.nextDouble() - 0.5) * 0.24;
            double z = (random.nextDouble() - 0.5) * 0.72;
            boolean sole = x * x / 0.0031360000000000003 + (z - 0.15) * (z - 0.15) / 0.0081 < 1.0
               || Math.abs(x) < 0.04 && z > -0.13 && z < 0.18
               || x * x / 0.007568999999999999 + (z + 0.1) * (z + 0.1) / 0.010000000000000002 < 1.0;

            for (int toe = 0; toe < 5; toe++) {
               double tx = (toe - 2) * 0.037;
               sole |= (x - tx) * (x - tx) / 1.69E-4 + (z + 0.24 + Math.abs(toe - 2) * 0.009) * (z + 0.24 + Math.abs(toe - 2) * 0.009) / 0.004096 < 1.0;
            }

            if (sole) {
               memory.addTagged(
                  center.f_82479_ + x * cos - z * sin, floor, center.f_82481_ + x * sin + z * cos, -16776961, memory.shutterSeconds(), message.id()
               );
               written++;
            }
         }
      }
   }

   public static void eraseBlocks(int source, List<BlockPos> blocks, int duration) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && !blocks.isEmpty()) {
         remove(source);
         BlockPos at = blocks.get(0);
         HorrorMessage msg = new HorrorMessage(8, source, 15, at.m_123341_(), at.m_123342_(), at.m_123343_(), 0.0F, 1.0F, duration, 0L, 1.0F);
         MemoryEffects.Effect effect = new MemoryEffects.Effect(msg, mc.f_91073_.m_46467_() + duration, scans);
         PointMemory memory = LidarClient.INSTANCE.memory();
         HashSet<BlockPos> removed = new HashSet<>(blocks);
         ArrayList<MemoryEffects.ErasedRegion> regions = new ArrayList<>();

         for (BlockPos block : blocks) {
            int protectedFaces = 0;

            for (Direction direction : Direction.values()) {
               BlockPos neighbor = block.m_121945_(direction);
               if (!removed.contains(neighbor) && mc.f_91073_.m_8055_(neighbor).m_60804_(mc.f_91073_, neighbor)) {
                  protectedFaces |= 1 << direction.ordinal();
               }
            }

            regions.add(new MemoryEffects.ErasedRegion(block, protectedFaces));
         }

         effect.mask = memory.selectWhere((x, y, z, c, s) -> {
            if (s != 0) {
               return false;
            } else {
               for (MemoryEffects.ErasedRegion region : regions) {
                  if (region.contains(x, y, z)) {
                     return true;
                  }
               }

               return false;
            }
         });
         EFFECTS.put(source, effect);
         MemoryTransitions.conceal(memory, effect.mask, false, source);
      }
   }

   public static void blindSector(int source, int duration) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && mc.f_91074_ != null) {
         remove(source, true);
         PointMemory memory = LidarClient.INSTANCE.memory();
         Vec3 eye = mc.f_91074_.m_146892_();
         Vec3 f = mc.f_91074_.m_20154_();
         double a = Math.toRadians(mc.f_91074_.m_146908_());
         Vec3 right = new Vec3(Math.cos(a), 0.0, Math.sin(a));
         HorrorMessage message = new HorrorMessage(8, source, 17, eye.f_82479_, eye.f_82480_, eye.f_82481_, 0.0F, 1.0F, duration, 0L, 1.0F);
         MemoryEffects.Effect effect = new MemoryEffects.Effect(message, mc.f_91073_.m_46467_() + duration, scans);
         effect.mask = memory.selectWhere((x, y, z, c, id) -> {
            Vec3 d = new Vec3(x - eye.f_82479_, y - eye.f_82480_, z - eye.f_82481_);
            double depth = d.m_82526_(f);
            return depth > 1.0 && Math.abs(d.m_82526_(right)) < depth * 0.19;
         });
         EFFECTS.put(source, effect);
         MemoryTransitions.fade(memory, effect.mask, 0, 12);
      }
   }

   private static void figure(HorrorMessage message, Vec3 at, boolean localFloor) {
      float height = Math.max(1.9F, Math.min(4.65F, message.height()));
      if (localFloor) {
         AnomalyPlacement.Spot spot = EchoPlacement.find(Minecraft.m_91087_().f_91073_, at.m_82520_(0.0, 2.0, 0.0));
         if (spot == null) {
            return;
         }

         at = spot.feet();
         height = spot.height();
      }

      boolean reference = LidarClient.INSTANCE.upgrades().perception() == 3;
      AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(ManifestationForm.FIGURE, 4.65, message.seed(), 0.0F, reference);
      PointMemory m = LidarClient.INSTANCE.memory();
      Random random = new Random(message.seed());
      double angle = Math.toRadians(message.yaw());
      double cos = Math.cos(angle);
      double sin = Math.sin(angle);
      int count = 0;

      for (int i = 0; i < 50000 && count < 2200; i++) {
         AnomalyGeometry.Point p = mesh.sample(random);
         double y = p.y() + height - 4.65;
         if (!(y < 0.0) && !(y > height)) {
            int color = reference ? AnomalyFaceColors.sample(mesh.face(), p, -16776961) : -16776961;
            m.addTagged(
               at.f_82479_ + p.x() * cos - p.z() * sin, at.f_82480_ + y, at.f_82481_ + p.x() * sin + p.z() * cos, color, m.shutterSeconds(), message.id()
            );
            count++;
         }
      }
   }

   private static void turnHead(MemoryEffects.Effect effect, int target) {
      Manifestation form = HorrorClient.INSTANCE.remembered(target);
      if (form != null) {
         AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0F, LidarClient.INSTANCE.upgrades().perception() == 3);
         if (mesh.face() != null) {
            double yaw = Math.toRadians(form.yaw());
            double cos = Math.cos(yaw);
            double sin = Math.sin(yaw);
            AnomalyGeometry.Point center = mesh.face().center();
            double cx = form.x() + center.x() * cos - center.z() * sin;
            double cy = form.y() + form.modelOffsetY() + center.y();
            double cz = form.z() + center.x() * sin + center.z() * cos;
            Vec3 look = Minecraft.m_91087_().f_91074_.m_20182_().m_82492_(cx, cy, cz);
            AnomalyGeometry.Point gaze = mesh.eyes();
            double fx = (gaze.x() - center.x()) * cos - (gaze.z() - center.z()) * sin;
            double fz = (gaze.x() - center.x()) * sin + (gaze.z() - center.z()) * cos;
            double angle = Math.atan2(fx * look.f_82481_ - fz * look.f_82479_, fx * look.f_82479_ + fz * look.f_82481_);
            if (Math.abs(angle) < 0.65) {
               angle = (effect.message.seed() & 1L) == 0L ? 1.1 : -1.1;
            }

            double c = Math.cos(angle);
            double s = Math.sin(angle);
            PointMemory m = LidarClient.INSTANCE.memory();
            PointMemory.Mask mask = headMask(target, form, mesh);
            MemoryTransitions.whenUnseen(MemoryTransitions.bounds(m, mask), () -> {
               if (EFFECTS.get(effect.message.id()) == effect) {
                  for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
                     if (m.valid(mask, slot)) {
                        double x = m.x(slot);
                        double y = m.y(slot);
                        double z = m.z(slot);
                        effect.moved.add(new MemoryEffects.Moved(slot, m.generation(), m.pageSerial(slot), m.born(slot), x, y, z));
                        m.position(slot, cx + (x - cx) * c - (z - cz) * s, y, cz + (x - cx) * s + (z - cz) * c);
                     }
                  }
               }
            });
         }
      }
   }

   private static PointMemory.Mask headMask(int source, Manifestation form, AnomalyGeometry.Mesh mesh) {
      double a = Math.toRadians(form.yaw());
      double c = Math.cos(a);
      double s = Math.sin(a);
      return LidarClient.INSTANCE.memory().selectWhere((x, y, z, color, id) -> {
         if (id != source) {
            return false;
         } else {
            double dx = x - form.x();
            double dz = z - form.z();
            AnomalyGeometry.Point p = mesh.face().normalized(new AnomalyGeometry.Point(dx * c + dz * s, y - form.y() - form.modelOffsetY(), -dx * s + dz * c));
            return Math.abs(p.x()) < 1.6 && Math.abs(p.z()) < 1.75 && p.y() > -1.55 && p.y() < 1.65;
         }
      });
   }

   private static void eraseHead(int source) {
      Manifestation form = HorrorClient.INSTANCE.remembered(source);
      if (form != null) {
         AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0F, LidarClient.INSTANCE.upgrades().perception() == 3);
         if (mesh.face() != null) {
            MemoryTransitions.conceal(LidarClient.INSTANCE.memory(), headMask(source, form, mesh), false);
         }
      }
   }

   public record Capture(double x, double y, double z, int color, int source) {
   }

   private static final class Effect {
      final HorrorMessage message;
      final long until;
      final int scan;
      PointMemory.Mask mask;
      final List<MemoryEffects.Moved> moved = new ArrayList<>();
      boolean changed;
      boolean pending;
      Vec3 forward;

      Effect(HorrorMessage m, long until, int scan) {
         this.message = m;
         this.until = until;
         this.scan = scan;
      }
   }

   private record ErasedRegion(BlockPos pos, int protectedFaces) {
      boolean contains(double x, double y, double z) {
         double dx = x - this.pos.m_123341_();
         double dy = y - this.pos.m_123342_();
         double dz = z - this.pos.m_123343_();
         return !(dx < -0.002) && !(dx > 1.002) && !(dy < -0.002) && !(dy > 1.002) && !(dz < -0.002) && !(dz > 1.002)
            ? ((this.protectedFaces & 1) == 0 || !(Math.abs(dy) < 0.002))
               && ((this.protectedFaces & 2) == 0 || !(Math.abs(dy - 1.0) < 0.002))
               && ((this.protectedFaces & 4) == 0 || !(Math.abs(dz) < 0.002))
               && ((this.protectedFaces & 8) == 0 || !(Math.abs(dz - 1.0) < 0.002))
               && ((this.protectedFaces & 16) == 0 || !(Math.abs(dx) < 0.002))
               && ((this.protectedFaces & 32) == 0 || !(Math.abs(dx - 1.0) < 0.002))
            : false;
      }
   }

   private record Frame(Vec3 eye, float yaw, double floor, List<MemoryEffects.Sample> samples) {
   }

   private record Moved(int slot, long generation, long page, double born, double x, double y, double z) {
   }

   private record Sample(double x, double y, double z, int color) {
   }
}
