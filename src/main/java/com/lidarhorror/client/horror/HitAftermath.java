package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.debug.SurfaceReality;
import com.lidarhorror.client.memory.FlyingVoid;
import com.lidarhorror.client.memory.MemoryLoss;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.memory.SurfaceEraser;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import com.lidarhorror.horror.shape.FaultVolume;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.scanner.ScanMode;
import com.lidarhorror.sound.ModSounds;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Iterator;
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
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class HitAftermath {
   private static HitAftermath.Active active;
   private static ClientLevel level;
   private static PointMemory memory;
   private static long generation;
   private static long reverseUntil;
   private static int reverseSource;
   private static int lastCode;
   private static int voidRemoved;
   private static SurfaceEraser reverse;
   private static FaultVolume lastVoid;
   private static HitAftermath.Breath breath;
   private static double redirectedY;
   private static final Map<PointMemory, LinkedHashSet<Integer>> OWNED = new WeakHashMap<>();
   private static final Map<PointMemory, LinkedHashMap<Integer, MemoryLoss>> LOSSES = new WeakHashMap<>();
   private static final Map<Integer, SurfaceEraser> ERASERS = new LinkedHashMap<>();
   private static final Map<Integer, FlyingVoid> VOIDS = new LinkedHashMap<>();

   private static MemoryLoss loss(PointMemory bank, int source, PointMemory.Mask mask) {
      MemoryLoss entry = new MemoryLoss(bank, mask);
      LinkedHashMap<Integer, MemoryLoss> losses = LOSSES.computeIfAbsent(bank, k -> new LinkedHashMap<>());
      losses.put(source, entry);

      while (losses.size() > 64) {
         losses.remove(losses.keySet().iterator().next());
      }

      return entry;
   }

   public static void refreshed(PointMemory bank, double x, double y, double z) {
      LinkedHashMap<Integer, MemoryLoss> losses = LOSSES.get(bank);
      if (losses != null) {
         for (MemoryLoss entry : losses.values()) {
            entry.refill(x, y, z);
         }
      }
   }

   private static long now() {
      ClientLevel l = Minecraft.getInstance().level;
      return l == null ? 0L : l.getGameTime();
   }

   public static void receive(HorrorMessage message) {
      if (message.kind() == 0) {
         clear(true);
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (LidarClient.INSTANCE.isActive() && mc.player != null && mc.player.isAlive() && !StoryClient.won) {
            HitAftereffect effect = HitAftereffect.byCode(message.kind());
            if (effect != null) {
               if (level != mc.level || memory != LidarClient.INSTANCE.memory() || memory.generation() != generation) {
                  reset();
               }

               level = mc.level;
               memory = LidarClient.INSTANCE.memory();
               generation = memory.generation();
               lastCode = effect.code;
               memory.sourceSeverity(message.id(), effect.severity());
               LinkedHashSet<Integer> owned = OWNED.computeIfAbsent(memory, k -> new LinkedHashSet<>());
               owned.add(message.id());

               while (owned.size() > 64) {
                  owned.remove(owned.iterator().next());
               }

               if (DebuggerClient.INSTANCE.exclusive()) {
                  DebuggerClient.INSTANCE.cancel(true);
               }

               HitAudio.impact(message.seed());
               if (effect != HitAftereffect.MEMORY_VOID) {
                  HitAudio.glitch(effect);
               }

               if (effect == HitAftereffect.IMPACT_MEMORY || effect == HitAftereffect.FACE_IN_BLACK || effect == HitAftereffect.FALSE_END) {
                  WorldImprints.add(message);
                  if (effect != HitAftereffect.FACE_IN_BLACK) {
                     finishVisual();
                     return;
                  }
               }

               if (effect == HitAftereffect.REVERSE_SCAN) {
                  finishReverse();
                  reverseSource = message.id();
                  reverseUntil = now() + 200L;
                  Vec3 eye = mc.player.getEyePosition();
                  reverse = new SurfaceEraser(memory, eye.x, eye.y, eye.z, LidarClient.INSTANCE.range() + 96.0);
                  PointMemory.Mask mask = reverse.liveMask();
                  MemoryEffects.archiveLoss(memory, reverseSource, mask);
                  reverse.onErased(loss(memory, reverseSource, mask)::add);
                  ERASERS.put(reverseSource, reverse);
               } else if (effect == HitAftereffect.MEMORY_VOID) {
                  eraseVolume(message);
               } else {
                  finishVisual();
                  active = new HitAftermath.Active(message);
                  if (effect == HitAftereffect.INSIDE_ENTITY) {
                     active.mesh = HitGeometry.interior(message.seed());
                  }

                  if (effect == HitAftereffect.HAND_PRINT) {
                     HitOverlay.prepareHand(message.seed());
                  }

                  if (effect == HitAftereffect.SECOND_BREATH) {
                     breath = new HitAftermath.Breath(message.seed());
                     mc.getSoundManager().play(breath);
                  }

                  if (effect == HitAftereffect.BRIEF_FAILURE) {
                     LidarClient.INSTANCE.interruptScan();
                  }

                  LogUtils.getLogger().info("LIDAR_HIT start code={} source={}", effect.code, message.id());
               }
            }
         }
      }
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == level
         && mc.player != null
         && mc.player.isAlive()
         && !StoryClient.won
         && LidarClient.INSTANCE.isActive()
         && (memory == null || memory.generation() == generation)) {
         if (!mc.isPaused()) {
            if (reverse != null && now() >= reverseUntil) {
               finishReverse();
            }

            if (active != null) {
               long age = now() - active.start;
               long scanned = active.scanAt < 0L ? -1L : now() - active.scanAt;
               if (active.effect == HitAftereffect.BRIEF_FAILURE && age >= 60L && !active.recoverySound) {
                  active.recoverySound = true;
                  HitAudio.recovery();
               }

               if ((
                     active.effect == HitAftereffect.WRONG_DIRECTION
                        ? (scanned >= 0L ? scanned >= 120L : age >= active.effect.ticks)
                        : age >= active.effect.ticks
                  )
                  || active.effect == HitAftereffect.HAND_PRINT && recovery() >= 1.0F
                  || active.effect == HitAftereffect.FALSE_APPROACH && active.ended) {
                  finishVisual();
               }
            }
         }
      } else {
         reset();
      }
   }

   public static void frame() {
      if (!Minecraft.getInstance().isPaused()) {
         long deadline = System.nanoTime() + 2000000L;
         Iterator<SurfaceEraser> it = ERASERS.values().iterator();

         while (it.hasNext()) {
            SurfaceEraser job = it.next();
            job.step(200000, Math.min(deadline, System.nanoTime() + 750000L));
            if (job.complete()) {
               it.remove();
            }
         }

         Iterator<FlyingVoid> voids = VOIDS.values().iterator();

         while (voids.hasNext()) {
            FlyingVoid job = voids.next();
            job.step(((float)now() + Minecraft.getInstance().getFrameTime()) / 20.0, Math.min(deadline, System.nanoTime() + 750000L));
            voidRemoved = job.erased();
            if (job.complete()) {
               voids.remove();
            }
         }

         PointMemory bank = LidarClient.INSTANCE.memory();
         LinkedHashMap<Integer, MemoryLoss> losses = LOSSES.get(bank);
         if (losses != null) {
            Iterator<Entry<Integer, MemoryLoss>> itx = losses.entrySet().iterator();

            while (itx.hasNext()) {
               Entry<Integer, MemoryLoss> e = itx.next();
               e.getValue().step(deadline);
               if (!ERASERS.containsKey(e.getKey()) && !VOIDS.containsKey(e.getKey()) && e.getValue().mask.slots().isEmpty()) {
                  MemoryEffects.forgetLoss(bank, e.getKey());
                  itx.remove();
               }
            }
         }
      }
   }

   public static void scanStarted(ScanMode mode) {
      if (active != null && active.scanAt < 0L) {
         if ((active.effect != HitAftereffect.FALSE_APPROACH || mode.isSweep()) && !powerCut()) {
            active.scanAt = now();
         }
      }
   }

   public static void scanEnded() {
      if (active != null && active.scanAt >= 0L && active.effect == HitAftereffect.FALSE_APPROACH) {
         active.ended = true;
      }
   }

   public static void samples(int source, int count) {
      if (active != null && active.source == source) {
         active.samples = (int)Math.min(1000000L, (long)active.samples + count);
      }
   }

   public static int code() {
      return active == null ? 0 : active.effect.code;
   }

   public static int lastCode() {
      return lastCode;
   }

   public static int source() {
      return active == null ? 0 : active.source;
   }

   public static float strength() {
      return active == null ? 0.0F : active.strength;
   }

   public static float age() {
      return active == null ? 0.0F : ((float)(now() - active.start) + Minecraft.getInstance().getFrameTime()) / 20.0F;
   }

   public static float progress() {
      return active == null ? 0.0F : Math.min(1.0F, age() * 20.0F / active.effect.ticks);
   }

   public static float recovery() {
      return active == null ? 0.0F : Math.min(1.0F, active.samples / (active.effect == HitAftereffect.HAND_PRINT ? 120000.0F : 60000.0F));
   }

   public static int snapshotSource() {
      return active != null && active.effect.snapshot() ? active.source : 0;
   }

   public static float shiftX() {
      LocalPlayer p = Minecraft.getInstance().player;
      return active != null && p != null ? Mth.wrapDegrees(p.getYRot() - active.yaw) / 180.0F : 0.0F;
   }

   public static float shiftY() {
      LocalPlayer p = Minecraft.getInstance().player;
      return active != null && p != null ? (p.getXRot() - active.pitch) / 180.0F : 0.0F;
   }

   public static boolean powerCut() {
      return active != null && active.effect == HitAftereffect.BRIEF_FAILURE && now() - active.start < 60L;
   }

   public static boolean reversing() {
      return reverse != null && now() < reverseUntil && reverse.current();
   }

   public static SurfaceEraser eraser() {
      return reversing() && LidarClient.INSTANCE.displayedMode().isSweep() ? reverse : null;
   }

   public static int erased() {
      return reverse == null ? 0 : reverse.erased();
   }

   public static long reverseRemaining() {
      return reverse == null ? 0L : Math.max(0L, reverseUntil - now());
   }

   public static FaultVolume voidVolume() {
      return lastVoid;
   }

   public static int voidRemoved() {
      return voidRemoved;
   }

   public static float dropRate() {
      return active != null && active.effect == HitAftereffect.BRIEF_FAILURE && !powerCut()
         ? 0.45F * Math.max(0.0F, 1.0F - (float)(now() - active.start - 60L) / 80.0F)
         : 0.0F;
   }

   public static float audioGain() {
      return dropRate() > 0.0F ? (now() % 4L == 0L ? 0.08F : (now() % 4L == 1L ? 0.4F : 1.0F)) : 1.0F;
   }

   public static boolean redirecting() {
      return active != null && active.effect == HitAftereffect.WRONG_DIRECTION && active.scanAt >= 0L && now() - active.scanAt < 120L;
   }

   public static boolean inverseSound() {
      return reversing() && LidarClient.INSTANCE.displayedMode().isSweep() || redirecting();
   }

   public static float interference() {
      return code() == HitAftereffect.BRIEF_FAILURE.code
         ? (powerCut() ? 0.7F : 0.65F * Math.max(0.0F, 1.0F - (float)(now() - active.start - 60L) / 80.0F))
         : 0.0F;
   }

   public static double redirectedY() {
      return redirectedY;
   }

   public static Vec3 breathPosition() {
      return breath == null ? null : new Vec3(breath.getX(), breath.getY(), breath.getZ());
   }

   public static void redirectUniforms(ShaderInstance shader, Vec3 origin) {
      if (!redirecting()) {
         shader.safeGetUniform("AimAmount").set(0.0F);
      } else {
         Vec3 to = active.attacker.subtract(origin);
         if (to.lengthSqr() < 0.01) {
            to = new Vec3(-active.forward.z, active.forward.y, active.forward.x);
         }

         to = to.normalize();
         float amount = 1.0F - Math.min(1.0F, (float)(now() - active.scanAt) / 120.0F);
         Vec3 from = Minecraft.getInstance().player.getLookAngle();
         Quaternionf rotation = new Quaternionf()
            .rotationTo(
               new Vector3f((float)from.x, (float)from.y, (float)from.z),
               new Vector3f((float)to.x, (float)to.y, (float)to.z)
            );
         shader.safeGetUniform("AimRotation").set(new Matrix4f().rotation(new Quaternionf().slerp(rotation, amount)));
         shader.safeGetUniform("AimTarget").set((float)to.x, (float)to.y, (float)to.z);
         shader.safeGetUniform("AimAmount").set(amount * 0.9F);
      }
   }

   public static List<HitAftermath.ScanMesh> meshes(Vec3 camera) {
      if (active == null) {
         return List.of();
      } else if (active.effect == HitAftereffect.INSIDE_ENTITY) {
         return List.of(new HitAftermath.ScanMesh(active.mesh, camera, active.yaw, -1000000.0, 1000000.0, active.source));
      } else if (active.effect == HitAftereffect.FALSE_APPROACH && active.scanAt >= 0L && !active.ended) {
         if (active.mesh == null) {
            active.mesh = AnomalyGeometry.build(ManifestationForm.FIGURE, 4.65, active.seed, 0.0F, false);
         }

         Vec3 f = active.forward.multiply(1.0, 0.0, 1.0).normalize();
         if (f.lengthSqr() < 0.1) {
            f = new Vec3(0.0, 0.0, 1.0);
         }

         Vec3 right = new Vec3(-f.z, 0.0, f.x);
         ArrayList<HitAftermath.ScanMesh> result = new ArrayList<>();
         float progress = (float)LidarClient.INSTANCE.sweepProgress();

         for (int i = 0; i < 3; i++) {
            if (progress >= i * 0.26) {
               Vec3 at = active.eye
                  .add(0.0, -Minecraft.getInstance().player.getEyeHeight(), 0.0)
                  .add(f.scale(6.5 - i * 1.5))
                  .add(right.scale((i - 1) * 0.8));
               float fit = AnomalyPlacement.fitHeight(Minecraft.getInstance().level, at, 4.65);
               if (!(fit <= 0.0F)) {
                  result.add(
                     new HitAftermath.ScanMesh(
                        active.mesh, at.add(0.0, fit - 4.65, 0.0), active.yaw + 180.0F, at.y, at.y + fit, active.source
                     )
                  );
               }
            }
         }

         return result;
      } else {
         return List.of();
      }
   }

   private static void eraseVolume(HorrorMessage message) {
      LidarClient.INSTANCE.interruptScan();
      LocalPlayer p = Minecraft.getInstance().player;
      Vec3 anchor = p.getEyePosition().add(p.getLookAngle().scale(7.0));
      Random random = new Random(message.seed());
      double best = Double.POSITIVE_INFINITY;

      for (int i = 0; i < 128 && memory.size() > 0; i++) {
         int slot = memory.slotFromOldest(random.nextInt(memory.size()));
         if ((memory.color(slot) & 0xFF) != 0) {
            Vec3 at = new Vec3(memory.x(slot), memory.y(slot), memory.z(slot));
            double d = at.distanceToSqr(p.getEyePosition());
            if (!(d > LidarClient.INSTANCE.range() * LidarClient.INSTANCE.range()) && !(d < 4.0)) {
               double score = at.distanceToSqr(p.getEyePosition().add(p.getLookAngle().scale(7.0)));
               if (score < best) {
                  best = score;
                  anchor = at;
               }
            }
         }
      }

      lastVoid = new FaultVolume(anchor.x, anchor.y, anchor.z, message.seed());
      FaultVolume shape = lastVoid;
      MemoryLoss[] tracker = new MemoryLoss[1];
      FlyingVoid job = new FlyingVoid(memory, shape, slot -> tracker[0].add(slot), () -> HitAudio.glitch(HitAftereffect.MEMORY_VOID));
      tracker[0] = loss(memory, message.id(), job.mask());
      MemoryEffects.archiveLoss(memory, message.id(), job.mask());
      VOIDS.put(message.id(), job);
      voidRemoved = 0;
      LogUtils.getLogger()
         .info(
            "LIDAR_HIT void source={} shape={} size={}x{}x{} removed={}",
            new Object[]{message.id(), shape.shape, shape.width, shape.height, shape.depth, voidRemoved}
         );
   }

   public static Set<Integer> debugSources(DebugView view) {
      LinkedHashSet<Integer> result = new LinkedHashSet<>();
      if (active != null
         && active.effect != HitAftereffect.SECOND_BREATH
         && active.effect != HitAftereffect.FALSE_APPROACH
         && active.effect != HitAftereffect.WRONG_DIRECTION
         && !powerCut()) {
         result.add(active.source);
      }

      if (reverse != null && reverse.erased() > 0) {
         PointMemory.Mask mask = reverse.liveMask();

         for (int slot = mask.slots().nextSetBit(0); slot >= 0; slot = mask.slots().nextSetBit(slot + 1)) {
            if (memory.valid(mask, slot) && view.contains(memory.x(slot), memory.y(slot), memory.z(slot))) {
               result.add(reverseSource);
               break;
            }
         }
      }

      result.addAll(WorldImprints.debugSources(view));
      return result;
   }

   public static void cure(int source) {
      WorldImprints.cure(source);
      if (active != null && active.source == source) {
         finishVisual();
      }

      if (reverse != null && reverseSource == source) {
         finishReverse();
      }

      SurfaceEraser e = ERASERS.remove(source);
      if (e != null) {
         e.cancel();
      }

      FlyingVoid v = VOIDS.remove(source);
      if (v != null) {
         v.cancel();
      }

      LinkedHashMap<Integer, MemoryLoss> losses = LOSSES.get(LidarClient.INSTANCE.memory());
      if (losses != null) {
         losses.remove(source);
      }
   }

   private static void finishReverse() {
      if (reverse != null) {
         reverse.finish();
         reverse = null;
      }

      reverseUntil = 0L;
      reverseSource = 0;
   }

   private static void cancelJobs() {
      ERASERS.values().forEach(SurfaceEraser::cancel);
      ERASERS.clear();
      VOIDS.values().forEach(FlyingVoid::cancel);
      VOIDS.clear();
   }

   private static void finishVisual() {
      if (active != null && active.effect == HitAftereffect.INSIDE_ENTITY) {
         HorrorClient.INSTANCE.discardCapturedSource(active.source);
      }

      active = null;
      if (breath != null) {
         breath.finish();
         Minecraft.getInstance().getSoundManager().stop(breath);
         breath = null;
      }
   }

   public static void clear(boolean restore) {
      HitAudio.clear();
      if (restore) {
         LidarClient.INSTANCE.interruptScan();
         WorldImprints.clearCurrent();
      }

      finishVisual();
      finishReverse();
      cancelJobs();
      PointMemory m = LidarClient.INSTANCE.memory();
      LinkedHashSet<Integer> sources = OWNED.remove(m);
      if (sources != null && restore) {
         SurfaceReality reality = new SurfaceReality();

         for (int source : sources) {
            MemoryEffects.debugRepair(source, reality);
            HorrorClient.INSTANCE.discardCapturedSource(source);
         }
      }

      LOSSES.remove(m);
      lastVoid = null;
      lastCode = 0;
      voidRemoved = 0;
   }

   public static void reset() {
      HitAudio.clear();
      finishVisual();
      finishReverse();
      cancelJobs();
      level = null;
      memory = null;
      generation = 0L;
      lastVoid = null;
      lastCode = 0;
      voidRemoved = 0;
   }

   private static final class Active {
      final HitAftereffect effect;
      final int source;
      final long seed;
      final long start;
      final float strength;
      final float yaw;
      final float pitch;
      final Vec3 attacker;
      final Vec3 eye;
      final Vec3 forward;
      long scanAt = -1L;
      int samples;
      boolean ended;
      boolean recoverySound;
      AnomalyGeometry.Mesh mesh;

      Active(HorrorMessage m) {
         LocalPlayer p = Minecraft.getInstance().player;
         this.effect = HitAftereffect.byCode(m.kind());
         this.source = m.id();
         this.seed = m.seed();
         this.start = HitAftermath.now();
         this.strength = m.strength();
         this.yaw = p.getYRot();
         this.pitch = p.getXRot();
         this.attacker = new Vec3(m.x(), m.y(), m.z());
         this.eye = p.getEyePosition();
         this.forward = p.getLookAngle();
      }
   }

   private static final class Breath extends AbstractTickableSoundInstance {
      Breath(long seed) {
         super((SoundEvent)ModSounds.PRESENCE_BREATH.get(), SoundSource.AMBIENT, RandomSource.create(seed));
         this.looping = true;
         this.delay = 0;
         this.pitch = 0.78F;
         this.attenuation = Attenuation.NONE;
         Vec3 eye = Minecraft.getInstance().player.getEyePosition();
         this.x = eye.x;
         this.y = eye.y;
         this.z = eye.z;
         this.volume = 0.0F;
      }

      public boolean canStartSilent() {
         return true;
      }

      public void tick() {
         Minecraft mc = Minecraft.getInstance();
         if (HitAftermath.active != null && HitAftermath.active.effect == HitAftereffect.SECOND_BREATH && mc.player != null && mc.player.isAlive()) {
            Vec3 f = mc.player.getLookAngle();
            Vec3 target = mc.player.getEyePosition().add(-f.z * 0.45 - f.x * 0.2, 0.06, f.x * 0.45 - f.z * 0.2);
            double follow = HitAftermath.now() % 17L < 4L ? 0.12 : 0.35;
            this.x = this.x + (target.x - this.x) * follow;
            this.y = this.y + (target.y - this.y) * follow;
            this.z = this.z + (target.z - this.z) * follow;
            float elapsed = (float)(HitAftermath.now() - HitAftermath.active.start) / 20.0F;
            this.volume = PresenceAudio.volume(0.24F) * Math.min(1.0F, elapsed * 3.0F) * Math.min(1.0F, Math.max(0.0F, 6.0F - elapsed) / 2.0F);
         } else {
            this.stop();
         }
      }

      void finish() {
         this.stop();
      }
   }

   public record ScanMesh(AnomalyGeometry.Mesh mesh, Vec3 position, float yaw, double bottom, double top, int source) {
   }
}
