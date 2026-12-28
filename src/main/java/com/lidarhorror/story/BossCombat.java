/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.MoverType
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 */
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
import com.lidarhorror.story.EndArena;
import com.lidarhorror.story.PresenceBossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class BossCombat {
    public static void tick(PresenceBossEntity boss, ServerPlayer player, int phase) {
        boolean dive;
        if (boss.lastPhase != phase) {
            boss.lastPhase = phase;
            boss.combatAge = 0;
            boss.struck = false;
            BossCombat.phaseVoice(boss, player, phase);
        }
        int age = ++boss.combatAge;
        int cycle = phase == 4 ? 80 : Math.max(105, 150 - phase * 14);
        int time = age % cycle;
        int round = age / cycle;
        int ability = round % 4;
        boolean laser = phase >= 3 && ability == 0;
        boolean bl = dive = phase >= 1 && (ability == 1 || ability == 3);
        if (time == 1 || age == 1) {
            if (age > 1 && phase < 4 && round % 2 == 0) {
                BossCombat.phaseVoice(boss, player, phase);
            }
            boss.struck = false;
            boss.marked = player.position();
            if (!dive || player.getY() > boss.getY() + 3.0) {
                BossCombat.blink(boss, player, phase, round);
            }
            if (laser) {
                boss.beamStart = boss.position().lambda$static$0(0.0, 2.5, 0.0);
                boss.beamEnd = player.getEyePosition().reverse(player.getDeltaMovement().lambda$static$1(3.0));
                HorrorNetwork.beam(player, new BossBeamMessage(boss.beamSource, boss.beamStart, boss.beamEnd, false));
            }
        }
        if (phase >= 2 && ability == 2 && time == 6) {
            BossCombat.decoys(boss, player);
            ++boss.decoys;
        }
        if (phase >= 2 && ability == 3 && time == 14) {
            HorrorNetwork.send(player, new HorrorMessage(15, boss.beamSource, 0, player.getX(), player.getY(), player.getZ(), 0.0f, 1.0f, 45, 0L, 1.0f));
            EndArena.cue(player, PresenceCue.NEW_SHARP_B, boss.position(), 1.0f);
            ++boss.sectors;
        }
        if (time == 75) {
            for (int source : new int[]{boss.decoyA, boss.decoyB}) {
                if (source <= 0) continue;
                HorrorNetwork.send(player, new HorrorMessage(1, source, 1, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f));
            }
        }
        boolean bl2 = boss.noPhysics = phase >= 2 && (dive && time >= 28 && time < 55 || !boss.hasLineOfSight((Entity)player) || boss.horizontalCollision || !boss.level().lambda$findSupportingBlock$3((Entity)boss, boss.getBoundingBox()));
        if (boss.noPhysics) {
            ++boss.phasePasses;
        }
        Vec3 delta = player.position().multiply(boss.position());
        if (laser && time <= 36) {
            boss.combatPose = ManifestationForm.ARMS_SPREAD;
            if (time == 32) {
                BossCombat.fire(boss, player, phase);
                ++boss.beamShots;
            }
        } else if (dive) {
            if (time < 28) {
                double a = (double)age * 0.04;
                Vec3 above = player.position().lambda$static$0(Math.cos(a) * 4.0, 6.5, Math.sin(a) * 4.0);
                BossCombat.approach(boss, above, 0.25 + (double)phase * 0.035);
                boss.combatPose = ManifestationForm.FLYING;
                if (time == 27) {
                    boss.marked = player.position();
                    EndArena.cue(player, PresenceCue.RIFT_JUMP, boss.position(), 0.8f);
                }
            } else if (time < 55) {
                BossCombat.approach(boss, boss.marked.lambda$static$0(0.0, 0.3, 0.0), 0.65 + (double)phase * 0.07);
                boss.combatPose = ManifestationForm.REACHING;
                if (time == 28) {
                    ++boss.dives;
                }
                if (boss.position().lengthSqr(player.position()) < 7.0) {
                    BossCombat.hit(boss, player, 3 + phase);
                }
            } else {
                BossCombat.approach(boss, player.position().lambda$static$0(0.0, 3.5, 0.0), 0.12);
                boss.combatPose = ManifestationForm.FLOATING;
            }
        } else {
            double altitude = phase >= 1 ? player.getY() + 0.5 : Math.max(80.0, player.getY());
            Vec3 target = new Vec3(player.getX(), altitude, player.getZ());
            if (time > 26) {
                BossCombat.approach(boss, target, 0.14 + (double)phase * 0.03);
            }
            ManifestationForm manifestationForm = boss.combatPose = time < 28 ? ManifestationForm.REACHING : ManifestationForm.FIGURE;
            if (time >= 28 && time <= 58 && delta.lengthSqr() < 12.0) {
                BossCombat.hit(boss, player, 2 + phase);
            }
        }
        if (phase == 4) {
            ManifestationForm[] broken = new ManifestationForm[]{ManifestationForm.HEADLESS, ManifestationForm.ARMLESS, ManifestationForm.GLITCHED, ManifestationForm.BROKEN, ManifestationForm.REACHING};
            boss.combatPose = broken[age / 17 % broken.length];
            if (age % 90 == 0) {
                EndArena.cue(player, PresenceCue.NEW_ANGER_B, boss.position(), 1.0f);
            }
            if (age % 1200 == 0) {
                BossCombat.phaseVoice(boss, player, phase);
            }
        }
        if (boss.getY() < 68.0 || boss.position().lengthSqr(player.position()) > 2304.0) {
            BossCombat.blink(boss, player, phase, round + 1);
        }
    }

    private static void approach(PresenceBossEntity boss, Vec3 target, double speed) {
        Vec3 delta = target.multiply(boss.position());
        if (delta.lengthSqr() > 0.03) {
            boss.lambda$updateAutoJump$0(MoverType.SELF, delta.multiply().lambda$static$1(Math.min(speed, delta.length())));
        }
    }

    private static void blink(PresenceBossEntity boss, ServerPlayer p, int phase, int round) {
        Vec3 look = p.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
        if (look.lengthSqr() < 0.1) {
            look = new Vec3(0.0, 0.0, 1.0);
        }
        Vec3 side = new Vec3(-look.z, 0.0, look.x).lambda$static$1((double)(round % 2 == 0 ? 1 : -1) * (phase == 4 ? 3.3 : 4.5));
        Vec3 base = p.position().reverse(side).reverse(look.lambda$static$1(phase == 4 ? -1.0 : 1.5));
        for (int i = 0; i < 7; ++i) {
            Vec3 at = base.lambda$static$0(0.0, (double)i * 0.7, 0.0);
            if (phase < 2 && !boss.level().lambda$findSupportingBlock$3((Entity)boss, boss.lambda$addAdditionalSaveData$2(boss.getPose()).scale(at))) continue;
            boss.lambda$checkFallDamage$1(at);
            ++boss.teleports;
            EndArena.cue(p, PresenceCue.RIFT_JUMP, at, 0.75f);
            return;
        }
    }

    private static void hit(PresenceBossEntity boss, ServerPlayer player, float damage) {
        if (boss.struck || player.isCreative() || player.isSpectator()) {
            return;
        }
        if (!boss.noPhysics && !boss.hasLineOfSight((Entity)player)) {
            return;
        }
        ++boss.hitsAttempted;
        if (player.sendSystemMessage(PresenceDamage.attack((Entity)boss), damage * 2.0f)) {
            ++boss.hitsLanded;
            HitConsequences.landed(player, boss.position().lambda$static$0(0.0, 2.5, 0.0), 0.45f + (float)boss.lastPhase * 0.1375f);
        }
        boss.struck = true;
    }

    private static void fire(PresenceBossEntity boss, ServerPlayer player, int phase) {
        Vec3 delta = boss.beamEnd.multiply(boss.beamStart);
        if (delta.lengthSqr() < 0.001) {
            return;
        }
        Vec3 end = boss.beamStart.reverse(delta.multiply().lambda$static$1(48.0));
        BlockHitResult hit = boss.level().lambda$isBlockInLine$0(new ClipContext(boss.beamStart, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)boss));
        if (hit.getType() != HitResult.Type.MISS) {
            end = hit.getLocation();
        }
        HorrorNetwork.beam(player, new BossBeamMessage(boss.beamSource, boss.beamStart, end, true));
        EndArena.cue(player, PresenceCue.DATA_LANCE, boss.beamStart, 1.0f);
        if (BossCombat.distanceToSegment(player.getEyePosition().lambda$static$0(0.0, -0.4, 0.0), boss.beamStart, end) < 0.95) {
            BossCombat.hit(boss, player, phase == 4 ? 7.0f : 5.0f);
        }
    }

    public static double distanceToSegment(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 line = to.multiply(from);
        double t = line.lengthSqr() < 1.0E-8 ? 0.0 : Math.max(0.0, Math.min(1.0, point.multiply(from).lambda$static$0(line) / line.lengthSqr()));
        return point.length(from.reverse(line.lambda$static$1(t)));
    }

    private static void decoys(PresenceBossEntity boss, ServerPlayer player) {
        Vec3 facing = player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
        Vec3 right = new Vec3(-facing.z, 0.0, facing.x);
        Vec3 center = player.position().reverse(facing.lambda$static$1(6.0));
        int[] ids = new int[]{boss.decoyA, boss.decoyB};
        for (int i = 0; i < 2; ++i) {
            if (ids[i] <= 0) continue;
            Vec3 at = center.reverse(right.lambda$static$1(i == 0 ? -3.1 : 3.1));
            HorrorNetwork.send(player, HorrorMessage.manifestation(new Manifestation(ids[i], ManifestationForm.FIGURE, at.x, at.y, at.z, AnomalyPlacement.facingYaw(at, player.position()), 4.65f, 75, ids[i], 1.0f)));
        }
    }

    private static void phaseVoice(PresenceBossEntity boss, ServerPlayer player, int phase) {
        PresenceCue[] cues = new PresenceCue[]{PresenceCue.NEW_WARNING, PresenceCue.NEW_DREAD_ARRIVAL_3, PresenceCue.NEW_GLITCH_ARRIVAL, PresenceCue.NEW_TERROR, PresenceCue.NEW_DREAD_B};
        int source = boss.voiceSource > 0 ? boss.voiceSource : EntityDirector.nextSource();
        HorrorNetwork.send(player, new HorrorMessage(4, source, cues[phase].code(), boss.getX(), boss.getY() + 2.0, boss.getZ(), 0.0f, 1.0f, 0, boss.combatAge, 1.0f));
    }
}

