package com.lidarhorror.story;

import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.HitConsequences;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.PresenceDamage;
import com.lidarhorror.network.BossBeamMessage;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.sound.PresenceCue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class BossCombat {
   public static void tick(PresenceBossEntity boss, ServerPlayer player, int phase) {
      if (boss.lastPhase != phase) {
         boss.lastPhase = phase;
         boss.combatAge = 0;
         boss.struck = false;
         phaseVoice(boss, player, phase);
      }

      int age = ++boss.combatAge;
      int cycle = phase == 4 ? 80 : Math.max(105, 150 - phase * 14);
      int time = age % cycle;
      int round = age / cycle;
      int ability = round % 4;
      boolean laser = phase >= 3 && ability == 0;
      boolean dive = phase >= 1 && (ability == 1 || ability == 3);
      if (time == 1 || age == 1) {
         if (age > 1 && phase < 4 && round % 2 == 0) {
            phaseVoice(boss, player, phase);
         }

         boss.struck = false;
         boss.marked = player.position();
         if (!dive || player.getY() > boss.getY() + 3.0) {
            blink(boss, player, phase, round);
         }

         if (laser) {
            boss.beamStart = boss.position().add(0.0, 2.5, 0.0);
            boss.beamEnd = player.getEyePosition().add(player.getDeltaMovement().scale(3.0));
            HorrorNetwork.beam(player, new BossBeamMessage(boss.beamSource, boss.beamStart, boss.beamEnd, false));
         }
      }

      if (phase >= 2 && ability == 2 && time == 6) {
         decoys(boss, player);
         boss.decoys++;
      }

      if (phase >= 2 && ability == 3 && time == 14) {
         HorrorNetwork.send(
            player, new HorrorMessage(15, boss.beamSource, 0, player.getX(), player.getY(), player.getZ(), 0.0F, 1.0F, 45, 0L, 1.0F)
         );
         EndArena.cue(player, PresenceCue.NEW_SHARP_B, boss.position(), 1.0F);
         boss.sectors++;
      }

      if (time == 75) {
         for (int source : new int[]{boss.decoyA, boss.decoyB}) {
            if (source > 0) {
               HorrorNetwork.send(player, new HorrorMessage(1, source, 1, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
            }
         }
      }

      boss.noPhysics = phase >= 2
         && (dive && time >= 28 && time < 55 || !boss.hasLineOfSight(player) || boss.horizontalCollision || !boss.level().noCollision(boss, boss.getBoundingBox()));
      if (boss.noPhysics) {
         boss.phasePasses++;
      }

      Vec3 delta = player.position().subtract(boss.position());
      if (laser && time <= 36) {
         boss.combatPose = ManifestationForm.ARMS_SPREAD;
         if (time == 32) {
            fire(boss, player, phase);
            boss.beamShots++;
         }
      } else if (dive) {
         if (time < 28) {
            double a = age * 0.04;
            Vec3 above = player.position().add(Math.cos(a) * 4.0, 6.5, Math.sin(a) * 4.0);
            approach(boss, above, 0.25 + phase * 0.035);
            boss.combatPose = ManifestationForm.FLYING;
            if (time == 27) {
               boss.marked = player.position();
               EndArena.cue(player, PresenceCue.RIFT_JUMP, boss.position(), 0.8F);
            }
         } else if (time < 55) {
            approach(boss, boss.marked.add(0.0, 0.3, 0.0), 0.65 + phase * 0.07);
            boss.combatPose = ManifestationForm.REACHING;
            if (time == 28) {
               boss.dives++;
            }

            if (boss.position().distanceToSqr(player.position()) < 7.0) {
               hit(boss, player, 3 + phase);
            }
         } else {
            approach(boss, player.position().add(0.0, 3.5, 0.0), 0.12);
            boss.combatPose = ManifestationForm.FLOATING;
         }
      } else {
         double altitude = phase >= 1 ? player.getY() + 0.5 : Math.max(80.0, player.getY());
         Vec3 target = new Vec3(player.getX(), altitude, player.getZ());
         if (time > 26) {
            approach(boss, target, 0.14 + phase * 0.03);
         }

         boss.combatPose = time < 28 ? ManifestationForm.REACHING : ManifestationForm.FIGURE;
         if (time >= 28 && time <= 58 && delta.lengthSqr() < 12.0) {
            hit(boss, player, 2 + phase);
         }
      }

      if (phase == 4) {
         ManifestationForm[] broken = new ManifestationForm[]{
            ManifestationForm.HEADLESS, ManifestationForm.ARMLESS, ManifestationForm.GLITCHED, ManifestationForm.BROKEN, ManifestationForm.REACHING
         };
         boss.combatPose = broken[age / 17 % broken.length];
         if (age % 90 == 0) {
            EndArena.cue(player, PresenceCue.NEW_ANGER_B, boss.position(), 1.0F);
         }

         if (age % 1200 == 0) {
            phaseVoice(boss, player, phase);
         }
      }

      if (boss.getY() < 68.0 || boss.position().distanceToSqr(player.position()) > 2304.0) {
         blink(boss, player, phase, round + 1);
      }
   }

   private static void approach(PresenceBossEntity boss, Vec3 target, double speed) {
      Vec3 delta = target.subtract(boss.position());
      if (delta.lengthSqr() > 0.03) {
         boss.move(MoverType.SELF, delta.normalize().scale(Math.min(speed, delta.length())));
      }
   }

   private static void blink(PresenceBossEntity boss, ServerPlayer p, int phase, int round) {
      Vec3 look = p.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
      if (look.lengthSqr() < 0.1) {
         look = new Vec3(0.0, 0.0, 1.0);
      }

      Vec3 side = new Vec3(-look.z, 0.0, look.x).scale((round % 2 == 0 ? 1 : -1) * (phase == 4 ? 3.3 : 4.5));
      Vec3 base = p.position().add(side).add(look.scale(phase == 4 ? -1.0 : 1.5));

      for (int i = 0; i < 7; i++) {
         Vec3 at = base.add(0.0, i * 0.7, 0.0);
         if (phase >= 2 || boss.level().noCollision(boss, boss.getDimensions(boss.getPose()).makeBoundingBox(at))) {
            boss.setPos(at);
            boss.teleports++;
            EndArena.cue(p, PresenceCue.RIFT_JUMP, at, 0.75F);
            return;
         }
      }
   }

   private static void hit(PresenceBossEntity boss, ServerPlayer player, float damage) {
      if (!boss.struck && !player.isCreative() && !player.isSpectator()) {
         if (boss.noPhysics || boss.hasLineOfSight(player)) {
            boss.hitsAttempted++;
            if (player.hurt(PresenceDamage.attack(boss), damage * 2.0F)) {
               boss.hitsLanded++;
               HitConsequences.landed(player, boss.position().add(0.0, 2.5, 0.0), 0.45F + boss.lastPhase * 0.1375F);
            }

            boss.struck = true;
         }
      }
   }

   private static void fire(PresenceBossEntity boss, ServerPlayer player, int phase) {
      Vec3 delta = boss.beamEnd.subtract(boss.beamStart);
      if (!(delta.lengthSqr() < 0.001)) {
         Vec3 end = boss.beamStart.add(delta.normalize().scale(48.0));
         BlockHitResult hit = boss.level().clip(new ClipContext(boss.beamStart, end, Block.COLLIDER, Fluid.NONE, boss));
         if (hit.getType() != Type.MISS) {
            end = hit.getLocation();
         }

         HorrorNetwork.beam(player, new BossBeamMessage(boss.beamSource, boss.beamStart, end, true));
         EndArena.cue(player, PresenceCue.DATA_LANCE, boss.beamStart, 1.0F);
         if (distanceToSegment(player.getEyePosition().add(0.0, -0.4, 0.0), boss.beamStart, end) < 0.95) {
            hit(boss, player, phase == 4 ? 7.0F : 5.0F);
         }
      }
   }

   public static double distanceToSegment(Vec3 point, Vec3 from, Vec3 to) {
      Vec3 line = to.subtract(from);
      double t = line.lengthSqr() < 1.0E-8 ? 0.0 : Math.max(0.0, Math.min(1.0, point.subtract(from).dot(line) / line.lengthSqr()));
      return point.distanceTo(from.add(line.scale(t)));
   }

   private static void decoys(PresenceBossEntity boss, ServerPlayer player) {
      Vec3 facing = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
      Vec3 right = new Vec3(-facing.z, 0.0, facing.x);
      Vec3 center = player.position().add(facing.scale(6.0));
      int[] ids = new int[]{boss.decoyA, boss.decoyB};

      for (int i = 0; i < 2; i++) {
         if (ids[i] > 0) {
            Vec3 at = center.add(right.scale(i == 0 ? -3.1 : 3.1));
            HorrorNetwork.send(
               player,
               HorrorMessage.manifestation(
                  new Manifestation(
                     ids[i],
                     ManifestationForm.FIGURE,
                     at.x,
                     at.y,
                     at.z,
                     AnomalyPlacement.facingYaw(at, player.position()),
                     4.65F,
                     75,
                     ids[i],
                     1.0F
                  )
               )
            );
         }
      }
   }

   private static void phaseVoice(PresenceBossEntity boss, ServerPlayer player, int phase) {
      PresenceCue[] cues = new PresenceCue[]{
         PresenceCue.NEW_WARNING, PresenceCue.NEW_DREAD_ARRIVAL_3, PresenceCue.NEW_GLITCH_ARRIVAL, PresenceCue.NEW_TERROR, PresenceCue.NEW_DREAD_B
      };
      int source = boss.voiceSource > 0 ? boss.voiceSource : EntityDirector.nextSource();
      HorrorNetwork.send(
         player, new HorrorMessage(4, source, cues[phase].code(), boss.getX(), boss.getY() + 2.0, boss.getZ(), 0.0F, 1.0F, 0, boss.combatAge, 1.0F)
      );
   }
}
