package com.lidarhorror.client.debug;

import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.MemoryTransitions;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class DebugAnalysis {
   public final PointMemory memory;
   public final DebugView view;
   private final long generation;
   private final int size;
   private final SurfaceReality reality = new SurfaceReality();
   private final Map<Integer, Long> pages = new HashMap<>();
   private final BitSet stale = new BitSet();
   private final Set<Integer> sources = new LinkedHashSet<>();
   private int cursor;
   private int severity;

   public DebugAnalysis(PointMemory memory, DebugView view) {
      this.memory = memory;
      this.view = view;
      this.generation = memory.generation();
      this.size = memory.size();
   }

   public boolean current() {
      return this.generation == this.memory.generation();
   }

   public void step(int budget) {
      if (this.current()) {
         for (int end = Math.min(this.size, this.cursor + budget); this.cursor < end; this.cursor++) {
            int slot = this.memory.slotFromOldest(this.cursor);
            if ((this.memory.color(slot) & 0xFF) != 0) {
               double x = this.memory.x(slot);
               double y = this.memory.y(slot);
               double z = this.memory.z(slot);
               if (this.view.contains(x, y, z)) {
                  int source = this.memory.source(slot);
                  if (source != 0) {
                     this.severity = Math.max(this.severity, this.memory.sourceSeverity(source));
                     this.sources.add(source);
                  } else if (!this.reality.valid(x, y, z)) {
                     this.stale.set(slot);
                     this.pages.put(slot / 8192, this.memory.pageSerial(slot));
                     this.severity = Math.max(this.severity, 1);
                  }
               }
            }
         }
      }
   }

   public void finish() {
      this.step(Integer.MAX_VALUE - this.cursor);

      for (int source : MemoryEffects.debugSources(this.view)) {
         this.sources.add(source);
         this.severity = Math.max(this.severity, this.memory.sourceSeverity(source));
      }
   }

   public int severity() {
      return Math.max(this.severity, this.liveDanger());
   }

   public int liveDanger() {
      Minecraft mc = Minecraft.m_91087_();
      HorrorClient horror = HorrorClient.INSTANCE;
      if (horror.chasing()) {
         return 5;
      } else if (mc.f_91074_ != null && mc.f_91073_ != null) {
         for (Manifestation form : horror.visible()) {
            if (!horror.negative(form.id()) && form.form() != ManifestationForm.BARRIER) {
               AABB bounds = new AABB(form.x() - 1.0, form.y(), form.z() - 1.0, form.x() + 1.0, form.y() + form.height(), form.z() + 1.0);
               if (this.view.intersects(bounds)) {
                  AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0F, false);
                  Random random = new Random(form.seed());
                  double angle = Math.toRadians(form.yaw());
                  double cos = Math.cos(angle);
                  double sin = Math.sin(angle);

                  for (int sample = 0; sample < 256; sample++) {
                     AnomalyGeometry.Point p = mesh.sample(random);
                     Vec3 at = new Vec3(form.x() + cos * p.x() - sin * p.z(), form.y() + form.modelOffsetY() + p.y(), form.z() + sin * p.x() + cos * p.z());
                     if (!(at.f_82480_ < form.clipBottom()) && !(at.f_82480_ > form.clipTop()) && this.view.contains(at.f_82479_, at.f_82480_, at.f_82481_)) {
                        BlockHitResult hit = mc.f_91073_.m_45547_(new ClipContext(this.view.eye, at, Block.COLLIDER, Fluid.NONE, mc.f_91074_));
                        if (hit.m_6662_() == Type.MISS || hit.m_82450_().m_82557_(this.view.eye) >= at.m_82557_(this.view.eye) - 0.05) {
                           return 4;
                        }
                     }
                  }
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public int repair(int maximum) {
      if (!this.current()) {
         return 0;
      } else {
         int changed = 0;
         PointMemory.Mask mask = new PointMemory.Mask(this.generation, Map.copyOf(this.pages), this.stale);
         changed += this.stale.cardinality();
         this.memory.alpha(mask, 0);
         SurfaceReality now = new SurfaceReality();

         for (int source : this.sources) {
            if (this.memory.sourceSeverity(source) <= maximum) {
               HitAftermath.cure(source);
               changed += MemoryEffects.debugRepair(source, now);
               MemoryTransitions.cancelSource(source);
               changed += this.memory.hideSource(source);
               HorrorClient.INSTANCE.cureNegative(source);
            }
         }

         return changed;
      }
   }

   public int checked() {
      return this.cursor;
   }

   public int stalePoints() {
      return this.stale.cardinality();
   }

   public Map<Integer, Integer> foundSources() {
      TreeMap<Integer, Integer> result = new TreeMap<>();

      for (int source : this.sources) {
         result.put(source, this.memory.sourceSeverity(source));
      }

      return result;
   }
}
