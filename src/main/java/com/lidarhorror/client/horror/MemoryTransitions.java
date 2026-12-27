package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.config.LidarConfig;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MemoryTransitions {
   private static final List<MemoryTransitions.Pending> WAITING = new ArrayList<>();
   private static final List<MemoryTransitions.Fade> FADES = new ArrayList<>();
   private static final List<Runnable> COLOR_TICKS = new ArrayList<>();

   public static boolean inView(AABB box) {
      Minecraft mc = Minecraft.getInstance();
      if (box != null && mc.player != null && mc.level != null) {
         Vec3 eye = mc.player.getEyePosition();
         Vec3 f = mc.player.getLookAngle();
         double yaw = Math.toRadians(mc.player.getYRot());
         double dx = Math.max(0.0, Math.max(box.minX - eye.x, eye.x - box.maxX));
         double dy = Math.max(0.0, Math.max(box.minY - eye.y, eye.y - box.maxY));
         double dz = Math.max(0.0, Math.max(box.minZ - eye.z, eye.z - box.maxZ));
         double range = (Double)LidarConfig.VISIBLE_DISTANCE.get() + 1.0;
         if (dx * dx + dy * dy + dz * dz > range * range) {
            return false;
         } else {
            Vec3 r = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
            Vec3 up = f.cross(r).normalize();
            double vertical = Math.tan(Math.toRadians(Math.min(170.0, ((Integer)mc.options.fov().get()).intValue() * 1.2 + 15.0)) * 0.5);
            double horizontal = vertical * mc.getMainRenderTarget().width / Math.max(1.0, (double)mc.getMainRenderTarget().height);
            Vec3 center = box.getCenter().subtract(eye);
            double x = box.getXsize() * 0.5 + 0.06;
            double y = box.getYsize() * 0.5 + 0.06;
            double z = box.getZsize() * 0.5 + 0.06;

            for (Vec3 plane : new Vec3[]{
               f, f.scale(horizontal).add(r), f.scale(horizontal).subtract(r), f.scale(vertical).add(up), f.scale(vertical).subtract(up)
            }) {
               if (center.dot(plane) + Math.abs(plane.x) * x + Math.abs(plane.y) * y + Math.abs(plane.z) * z < 0.0) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static AABB bounds(PointMemory memory, PointMemory.Mask mask) {
      AABB area = null;
      if (mask == null) {
         return null;
      } else {
         for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
            if (memory.valid(mask, slot)) {
               AABB p = new AABB(memory.x(slot), memory.y(slot), memory.z(slot), memory.x(slot), memory.y(slot), memory.z(slot));
               area = area == null ? p : area.minmax(p);
            }
         }

         return area == null ? null : area.inflate(0.08);
      }
   }

   public static void whenUnseen(AABB area, Runnable change) {
      whenUnseen(0, area, change);
   }

   public static void whenUnseen(int source, AABB area, Runnable change) {
      if (!inView(area)) {
         change.run();
      } else {
         WAITING.add(new MemoryTransitions.Pending(source, area, change));
      }
   }

   public static void cancelSource(int source) {
      WAITING.removeIf(p -> p.source == source);
      PointMemory m = LidarClient.INSTANCE.memory();
      cancelFade(m, m.selectWhere((x, y, z, c, s) -> s == source, true));
   }

   public static void cancelMask(PointMemory memory, PointMemory.Mask mask) {
      cancelFade(memory, mask);
   }

   public static void revealUnseen(int source, int firstIndex, boolean together) {
      PointMemory m = LidarClient.INSTANCE.memory();
      PointMemory.Mask mask = m.sourceSince(source, firstIndex);
      m.alpha(mask, 0);

      for (PointMemory.Mask part : together ? List.of(mask) : regions(m, mask)) {
         whenUnseen(source, bounds(m, part), () -> m.restore(part));
      }
   }

   public static void revealUnseen(int source, PointMemory.Mask mask) {
      PointMemory m = LidarClient.INSTANCE.memory();
      m.alpha(mask, 0);
      whenUnseen(source, bounds(m, mask), () -> m.restore(mask));
   }

   private static List<PointMemory.Mask> regions(PointMemory memory, PointMemory.Mask mask) {
      return regions(memory, mask, 4);
   }

   private static List<PointMemory.Mask> regions(PointMemory memory, PointMemory.Mask mask, int size) {
      HashMap<String, BitSet> groups = new HashMap<>();
      if (mask == null) {
         return List.of();
      } else {
         for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
            if (memory.valid(mask, slot)) {
               String cell = (int)Math.floor(memory.x(slot) / size)
                  + ":"
                  + (int)Math.floor(memory.y(slot) / size)
                  + ":"
                  + (int)Math.floor(memory.z(slot) / size);
               groups.computeIfAbsent(cell, k -> new BitSet()).set(slot);
            }
         }

         ArrayList<PointMemory.Mask> list = new ArrayList<>();

         for (BitSet bits : groups.values()) {
            list.add(new PointMemory.Mask(mask.generation(), mask.pages(), bits));
         }

         return list;
      }
   }

   public static void revealSource(int source) {
      revealSource(source, 0);
   }

   public static void revealSource(int source, int firstIndex) {
      PointMemory memory = LidarClient.INSTANCE.memory();
      PointMemory.Mask mask = memory.sourceSince(source, firstIndex);

      for (PointMemory.Mask part : regions(memory, mask)) {
         if (inView(bounds(memory, part))) {
            memory.alpha(part, 0);
            FADES.add(new MemoryTransitions.Fade(memory, part, 0, 255, 45));
         }
      }
   }

   public static void hideSource(int source) {
      PointMemory memory = LidarClient.INSTANCE.memory();
      conceal(memory, memory.selectWhere((x, y, z, c, s) -> s == source, true), false);
   }

   public static void concealFine(PointMemory memory, PointMemory.Mask mask, int source) {
      cancelFade(memory, mask);

      for (PointMemory.Mask part : regions(memory, mask, 2)) {
         whenUnseen(source, bounds(memory, part), () -> memory.alpha(part, 0));
      }
   }

   public static void conceal(PointMemory memory, PointMemory.Mask mask, boolean gradual) {
      conceal(memory, mask, gradual, 0);
   }

   public static void conceal(PointMemory memory, PointMemory.Mask mask, boolean gradual, int source) {
      cancelFade(memory, mask);

      for (PointMemory.Mask part : regions(memory, mask)) {
         AABB area = bounds(memory, part);
         if (gradual && inView(area)) {
            FADES.add(new MemoryTransitions.Fade(memory, part, opacity(memory, part), 0, 40));
         } else {
            whenUnseen(source, area, () -> memory.alpha(part, 0));
         }
      }
   }

   public static void restore(PointMemory memory, PointMemory.Mask mask, boolean gradual) {
      restore(memory, mask, gradual, 0);
   }

   public static void restore(PointMemory memory, PointMemory.Mask mask, boolean gradual, int source) {
      cancelFade(memory, mask);

      for (PointMemory.Mask part : regions(memory, mask)) {
         if (gradual && inView(bounds(memory, part))) {
            FADES.add(new MemoryTransitions.Fade(memory, part, opacity(memory, part), 255, 40));
         } else {
            whenUnseen(source, bounds(memory, part), () -> memory.restore(part));
         }
      }
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !mc.isPaused()) {
         Iterator<MemoryTransitions.Fade> it = FADES.iterator();

         while (it.hasNext()) {
            MemoryTransitions.Fade fade = it.next();
            fade.apply(Math.min(1.0F, (float)(++fade.age) / fade.duration));
            if (fade.age >= fade.duration) {
               it.remove();
            }
         }

         ArrayList<MemoryTransitions.Pending> ready = new ArrayList<>();
         Iterator<MemoryTransitions.Pending> itx = WAITING.iterator();

         while (itx.hasNext()) {
            MemoryTransitions.Pending item = itx.next();
            if (!inView(item.area)) {
               ready.add(item);
               itx.remove();
            }
         }

         ready.forEach(p -> p.action.run());

         for (Runnable task : new ArrayList<>(COLOR_TICKS)) {
            task.run();
         }
      }
   }

   public static void settle() {
      for (MemoryTransitions.Fade fade : FADES) {
         fade.apply(1.0F);
      }

      FADES.clear();
      ArrayList<MemoryTransitions.Pending> pending = new ArrayList<>(WAITING);
      WAITING.clear();
      pending.forEach(p -> p.action.run());

      for (int i = 0; i < 100 && !COLOR_TICKS.isEmpty(); i++) {
         for (Runnable task : new ArrayList<>(COLOR_TICKS)) {
            task.run();
         }
      }
   }

   public static int pending() {
      return WAITING.size() + FADES.size();
   }

   public static void fade(PointMemory memory, PointMemory.Mask mask, int target, int duration) {
      cancelFade(memory, mask);

      for (PointMemory.Mask part : regions(memory, mask)) {
         int first = part.slots().nextSetBit(0);
         int from = first < 0 ? 255 : memory.color(first) & 0xFF;
         FADES.add(new MemoryTransitions.Fade(memory, part, from, target, duration));
      }
   }

   private static void cancelFade(PointMemory m, PointMemory.Mask mask) {
      if (mask != null) {
         Iterator<MemoryTransitions.Fade> it = FADES.iterator();

         while (it.hasNext()) {
            MemoryTransitions.Fade f = it.next();
            if (f.memory == m && f.mask.generation() == mask.generation() && f.mask.slots().intersects(mask.slots())) {
               BitSet remaining = (BitSet)f.mask.slots().clone();
               remaining.andNot(mask.slots());
               if (remaining.isEmpty()) {
                  it.remove();
               } else {
                  f.mask = new PointMemory.Mask(f.mask.generation(), f.mask.pages(), remaining);
               }
            }
         }
      }
   }

   private static int opacity(PointMemory memory, PointMemory.Mask mask) {
      int first = mask.slots().nextSetBit(0);
      return first < 0 ? 0 : memory.color(first) & 0xFF;
   }

   public static void colorSource(int source, int target) {
      PointMemory memory = LidarClient.INSTANCE.memory();
      PointMemory.Mask mask = memory.selectWhere((x, y, z, c, s) -> s == source);
      whenUnseen(source, bounds(memory, mask), () -> {
         for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
            if (memory.valid(mask, slot)) {
               memory.color(slot, target & -256 | memory.color(slot) & 0xFF);
            }
         }
      });
   }

   private static final class Fade {
      final PointMemory memory;
      PointMemory.Mask mask;
      final int to;
      final int duration;
      final int[] slots;
      final byte[] initial;
      int age;

      Fade(PointMemory m, PointMemory.Mask s, int from, int to, int duration) {
         this.memory = m;
         this.mask = s;
         this.to = to;
         this.duration = duration;
         this.slots = s.slots().stream().toArray();
         this.initial = new byte[this.slots.length];

         for (int i = 0; i < this.slots.length; i++) {
            this.initial[i] = (byte)(m.valid(s, this.slots[i]) ? m.color(this.slots[i]) & 0xFF : 0);
         }
      }

      void apply(float t) {
         float ease = t * t * (3.0F - 2.0F * t);

         for (int i = 0; i < this.slots.length; i++) {
            int slot = this.slots[i];
            if (this.mask.slots().get(slot) && this.memory.valid(this.mask, slot)) {
               int from = this.initial[i] & 255;
               this.memory.color(slot, this.memory.color(slot) & -256 | Math.round(from + (this.to - from) * ease));
            }
         }
      }
   }

   private record Pending(int source, AABB area, Runnable action) {
   }
}
