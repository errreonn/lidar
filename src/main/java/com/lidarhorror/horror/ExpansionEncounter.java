package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.sound.PresenceCue;
import com.lidarhorror.story.PocketRealms;
import com.lidarhorror.story.ScannerRecovery;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class ExpansionEncounter {
   private final EncounterType type;
   private final int id;
   private final int previousSource;
   private final long seed;
   private final Set<Integer> sources = new LinkedHashSet<>();
   private final List<BlockPos> seals = new ArrayList<>();
   private final ResourceKey<Level> dimension;
   private int tick;
   private int stage;
   private int expires = 400;
   private int startedFull;
   private int startedTurns;
   private int startedResets;
   private int startedPlacements;
   private int startedDoors;
   private int learned;
   private long began;
   private long seenAt = -1L;
   private Vec3 anchor;
   private Vec3 direction;
   private float height = 4.65F;
   private float yaw;
   private Manifestation form;
   private AnomalyEntity chase;
   private UUID item;
   private long[] rhythm;
   private final Manifestation recalled;
   private int formUntil;
   private int nextPace;
   private int nicheFloor;
   private BlockHitResult nicheTarget;
   private boolean finished;

   private ExpansionEncounter(EncounterType type, int id, long seed, ServerPlayer player, EntityDirector.Session session) {
      this.type = type;
      this.id = id;
      this.seed = seed;
      this.recalled = session.recordedDimension == player.level().dimension() ? session.lastRecorded : null;
      this.previousSource = this.recalled == null ? session.lastSource : this.recalled.id();
      this.dimension = player.level().dimension();
      this.sources.add(id);
      InteractionHistory.Observation o = InteractionHistory.get(player);
      this.startedFull = o.fullScans;
      this.startedTurns = o.turns;
      this.startedResets = o.resets;
      this.startedPlacements = o.placed;
      this.startedDoors = o.doors;
      this.learned = o.resets >= o.placed && o.resets >= o.doors ? 0 : (o.doors >= o.placed ? 1 : 2);
      this.began = player.level().getGameTime();
      this.direction = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
      this.anchor = player.position();
      this.yaw = player.getYRot();
   }

   public static boolean suitable(EncounterType type, ServerPlayer player, EntityDirector.Session session) {
      if (!type.enabled()) {
         return false;
      } else if (!type.scripted()) {
         return true;
      } else {
         InteractionHistory.Observation o = InteractionHistory.get(player);
         long now = player.level().getGameTime();

         return switch (type) {
            case EXTRA_STEP, SECOND_PACE, COUNTER_TURN, PLAYER_DOUBLE -> o.moving > 15 && o.trail.size() > 40;
            case AFTER_PULSE -> session.mode != 0;
            case ANSWERING_BREATH -> o.idle > 60;
            case STRAIGHT_TRACE, WALL_REPLY, DOOR_HAND, EXTRA_JOINTS, RETREATING_PEEK, NEGATIVE_SHAPE, ROUTE_EDIT, INSIDE_WALL, EMPTY_NICHE -> wall(player)
               != null;
            case EMPTY_DOORWAY, CLOSING_DOOR, REPEATING_ROOMS -> o.door != null && o.door.distToCenterSqr(player.position()) < 324.0;
            case HEAD_OVER_WALL -> {
               BlockHitResult wall = wall(player);
               yield wall != null
                  && player.level().getBlockState(wall.getBlockPos().above()).isAir()
                  && player.level()
                     .getBlockState(
                        new BlockPos(wall.getBlockPos().getX(), player.getBlockY() - 1, wall.getBlockPos().getZ()).relative(wall.getDirection().getOpposite())
                     )
                     .isAir();
            }
            case UNDER_BED -> bed(player) != null;
            case WORK_WATCHER, BASE_SIEGE -> o.working > 80 || o.work != null && o.placed > 2 && now - o.workedAt < 300L;
            case FUTURE_RECORD, DOUBLE_ROOM, MISSING_MIDDLE, FALSE_FLOOR, REPEATED_RECORD -> session.memoryPercent > 8;
            case TURNING_RECORD, RECORD_STRIKE, ANGRY_RETURN -> session.lastRecorded != null
               && session.recordedDimension == player.level().dimension()
               && session.memoryPercent > 8;
            case RETURNED_BLOCK -> o.broken != null && now - o.brokenAt < 1200L && player.level().getBlockState(o.broken).isAir() && !o.brokenState.hasBlockEntity();
            case GROWING_PASSAGE, PASSAGE_CLAIM, LAST_CORRIDOR -> AnomalyPlacement.fitHeight(player.serverLevel(), player.position(), 4.65) < 2.8;
            case SHIFTED_ITEM -> {
               if (o.dropped != null && player.serverLevel().getEntity(o.dropped) instanceof ItemEntity e && e.distanceToSqr(player) < 400.0) {
                  yield true;
               }

               yield false;
            }
            case DISARM -> player.getMainHandItem().getItem() instanceof ScannerItem
               || player.getOffhandItem().getItem() instanceof ScannerItem
               || player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ScannerItem;
            case LEARNED_TRICK -> Math.max(o.resets, Math.max(o.placed, o.doors)) >= 3;
            default -> true;
         };
      }
   }

   public static ExpansionEncounter begin(EncounterType type, int id, long seed, ServerPlayer player, EntityDirector.Session session) {
      ExpansionEncounter e = new ExpansionEncounter(type, id, seed, player, session);
      InteractionHistory.Observation o = InteractionHistory.get(player);
      Random random = new Random(seed);
      if (type != EncounterType.REPEATING_ROOMS && type != EncounterType.LAST_CORRIDOR) {
         if (EnumSet.of(
               EncounterType.BACK_TURN,
               EncounterType.EXTRA_JOINTS,
               EncounterType.RISING_HEIGHT,
               EncounterType.COUNTER_TURN,
               EncounterType.WORK_WATCHER,
               EncounterType.RETREATING_PEEK,
               EncounterType.FUTURE_RECORD,
               EncounterType.LATE_COLOR,
               EncounterType.REPEATED_RECORD,
               EncounterType.TOUCH,
               EncounterType.LOCKED_ROOM,
               EncounterType.FALSE_EXITS,
               EncounterType.DISARM,
               EncounterType.PASSAGE_CLAIM,
               EncounterType.RECORD_STRIKE,
               EncounterType.HEAVY_SHOULDERS,
               EncounterType.ANGRY_RETURN,
               EncounterType.BASE_SIEGE,
               EncounterType.PLAYER_DOUBLE,
               EncounterType.LEARNED_TRICK,
               EncounterType.CONTACT
            )
            .contains(type)) {
            AnomalyPlacement.Spot spot = AnomalyPlacement.find(
               player,
               random,
               type == EncounterType.TOUCH ? 2.5 : (type == EncounterType.DISARM ? 3.5 : 7.0),
               type == EncounterType.TOUCH ? 4.0 : 17.0,
               0.0,
               100.0,
               type == EncounterType.RETREATING_PEEK
            );
            if (spot == null) {
               return null;
            }

            e.anchor = spot.feet();
            e.height = spot.height();
            e.yaw = spot.yaw();
         }

         if ((type == EncounterType.RECORD_STRIKE || type == EncounterType.ANGRY_RETURN) && e.recalled != null) {
            e.anchor = new Vec3(e.recalled.x(), e.recalled.y(), e.recalled.z());
            float fit = AnomalyPlacement.fitHeight(player.serverLevel(), e.anchor, 4.65);
            e.height = fit > 0.0F ? fit : 1.9F;
            e.yaw = e.recalled.yaw();
         }

         if (type == EncounterType.RISING_HEIGHT && e.height < 3.4F) {
            return null;
         } else {
            switch (type) {
               case EXTRA_STEP:
               case SECOND_PACE:
               case AFTER_PULSE:
               case ANSWERING_BREATH:
               case WALL_REPLY:
                  e.expires = 700;
                  break;
               case COUNTER_TURN:
                  e.sound(player, 1, e.anchor, 0.7F);
                  break;
               case PLAYER_DOUBLE:
                  e.expires = 360;
                  break;
               case STRAIGHT_TRACE:
               case ROUTE_EDIT:
               case INSIDE_WALL:
               case EMPTY_NICHE:
                  BlockHitResult hitx = wall(player);
                  if (hitx == null) {
                     return null;
                  }

                  e.anchor = hitx.getLocation().add(Vec3.atLowerCornerOf(hitx.getDirection().getNormal()).scale(0.025)).add(0.0, -1.5, 0.0);
                  e.yaw = AnomalyPlacement.facingYaw(e.anchor, player.position());
                  if (type != EncounterType.EMPTY_NICHE) {
                     e.edit(player, type == EncounterType.STRAIGHT_TRACE ? 2 : (type == EncounterType.ROUTE_EDIT ? 7 : 13), e.anchor, 300);
                  } else {
                     e.nicheTarget = hitx;
                     e.nicheFloor = player.getBlockY();
                  }
                  break;
               case DOOR_HAND:
                  BlockHitResult hit = wall(player);
                  if (hit == null) {
                     return null;
                  }

                  e.anchor = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.04)).add(0.0, -0.7, 0.0);
                  e.height = 1.4F;
                  e.emit(player, ManifestationForm.HAND, e.anchor, e.height, e.yaw, 350, 1.0F);
                  break;
               case EXTRA_JOINTS:
                  BlockHitResult hitExtraJoints = wall(player);
                  if (hitExtraJoints == null) {
                     return null;
                  }

                  e.anchor = hitExtraJoints.getLocation().add(Vec3.atLowerCornerOf(hitExtraJoints.getDirection().getNormal()).scale(0.1)).add(0.0, -0.25, 0.0);
                  e.yaw = AnomalyPlacement.facingYaw(e.anchor, player.position());
                  e.emit(player, ManifestationForm.JOINTS, e.anchor, 1.1F, e.yaw, 260, 0.85F);
                  break;
               case RETREATING_PEEK:
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 450, 1.0F);
                  break;
               case NEGATIVE_SHAPE:
                  BlockHitResult hitNegativeShape = wall(player);
                  if (hitNegativeShape == null) {
                     return null;
                  }

                  double distance = Math.min(6.0, hitNegativeShape.getLocation().distanceTo(player.getEyePosition()) - 0.8);
                  if (distance < 1.5) {
                     return null;
                  }

                  e.anchor = player.position().add(e.direction.scale(distance));
                  e.height = AnomalyPlacement.fitHeight(player.serverLevel(), e.anchor, 4.65);
                  if (e.height <= 0.0F) {
                     return null;
                  }

                  e.yaw = AnomalyPlacement.facingYaw(e.anchor, player.position());
                  e.color(player, 2);
                  e.edit(player, 6, e.anchor, 500);
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 500, 1.0F);
                  e.expires = 520;
                  break;
               case EMPTY_DOORWAY:
                  if (o.door == null) {
                     return null;
                  }

                  e.anchor = Vec3.atCenterOf(o.door).add(0.0, -0.5, 0.0);
                  BlockPos floor = o.door.below();
                  SoundType material = player.level().getBlockState(floor).getSoundType(player.level(), floor, player);
                  HorrorNetwork.worldSound(player, material.getStepSound(), e.anchor, 0.35F * material.getVolume(), material.getPitch());
                  e.edit(player, 3, e.anchor, 500);
                  break;
               case CLOSING_DOOR:
                  if (o.door == null) {
                     return null;
                  }

                  e.anchor = Vec3.atBottomCenterOf(o.door);
                  if (!e.closeDoor(player, o.door)) {
                     return null;
                  }
               case REPEATING_ROOMS:
               case LAST_CORRIDOR:
               default:
                  break;
               case HEAD_OVER_WALL:
                  BlockHitResult hitHeadOverWall = wall(player);
                  if (hitHeadOverWall == null) {
                     return null;
                  }

                  e.anchor = Vec3.atBottomCenterOf(hitHeadOverWall.getBlockPos().above()).add(Vec3.atLowerCornerOf(hitHeadOverWall.getDirection().getOpposite().getNormal()).scale(0.7));
                  e.emit(player, ManifestationForm.HEAD, e.anchor, 0.85F, AnomalyPlacement.facingYaw(e.anchor, player.position()), 240, 1.0F);
                  break;
               case UNDER_BED:
                  BlockPos pos = bed(player);
                  if (pos == null) {
                     return null;
                  }

                  Vec3 toward = player.position().subtract(Vec3.atBottomCenterOf(pos)).multiply(1.0, 0.0, 1.0).normalize();
                  e.anchor = Vec3.atBottomCenterOf(pos).add(toward.scale(0.46)).add(0.0, -0.25, 0.0);
                  e.emit(player, ManifestationForm.HEAD, e.anchor, 0.65F, AnomalyPlacement.facingYaw(e.anchor, player.position()), 240, 1.0F);
                  break;
               case WORK_WATCHER:
                  e.emit(player, ManifestationForm.LEANING, e.anchor, e.height, e.yaw, 1000, 1.0F);
                  e.expires = 1400;
                  break;
               case BASE_SIEGE:
                  e.anchor = o.work == null ? player.position() : Vec3.atCenterOf(o.work);
                  e.expires = 24000;
                  EventSounds.play(player, id, type, e.anchor, seed, 0.7F);
                  break;
               case FUTURE_RECORD:
                  e.edit(player, 5, e.anchor, 400);
                  e.expires = 4000;
                  break;
               case DOUBLE_ROOM:
               case MISSING_MIDDLE:
               case FALSE_FLOOR:
                  if (type == EncounterType.FALSE_FLOOR) {
                     e.anchor = player.position().add(e.direction.scale(2.5));
                  }

                  e.edit(player, type == EncounterType.DOUBLE_ROOM ? 8 : (type == EncounterType.MISSING_MIDDLE ? 10 : 12), e.anchor, 700);
                  e.expires = 720;
                  break;
               case REPEATED_RECORD:
                  e.edit(player, 14, e.anchor, 650);
                  e.expires = 700;
                  break;
               case TURNING_RECORD:
                  e.edit(player, 11, player.position(), 700);
                  e.expires = 720;
                  break;
               case RECORD_STRIKE:
                  e.edit(player, 11, player.position(), 140);
                  EventSounds.play(player, id, type, e.anchor, seed, 0.9F);
                  e.expires = 430;
                  break;
               case ANGRY_RETURN:
                  e.emit(player, ManifestationForm.GLITCHED, e.anchor, e.height, e.yaw, 220, 1.0F);
                  EventSounds.play(player, id, type, e.anchor, seed, 1.0F);
                  e.expires = 450;
                  break;
               case RETURNED_BLOCK:
                  if (o.broken == null || o.brokenState == null || !player.level().getBlockState(o.broken).isAir()) {
                     return null;
                  }

                  if (!WorldEditJournal.get(player.serverLevel()).change(player, o.broken, o.brokenState, 300, true)) {
                     return null;
                  }

                  SoundType placed = o.brokenState.getSoundType(player.level(), o.broken, player);
                  HorrorNetwork.worldSound(player, placed.getPlaceSound(), Vec3.atCenterOf(o.broken), 1.0F, placed.getPitch());
                  break;
               case GROWING_PASSAGE:
                  e.anchor = player.position();
                  e.expires = 300;
                  break;
               case PASSAGE_CLAIM:
                  e.placeSeal(player, BlockPos.containing(player.position().subtract(e.direction.scale(3.0))), 430);
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 180, 1.0F);
                  e.expires = 480;
                  break;
               case SHIFTED_ITEM:
                  if (o.dropped == null || !(player.serverLevel().getEntity(o.dropped) instanceof ItemEntity drop)) {
                     return null;
                  }

                  e.item = drop.getUUID();
                  e.anchor = player.position();
                  break;
               case DISARM:
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 800, 1.0F);
                  e.packet(player, 16, 0, e.anchor, 800, 1.0F);
                  e.expires = 800;
                  break;
               case LEARNED_TRICK:
                  e.expires = 1000;
                  EventSounds.play(player, id, type, e.anchor, seed, 0.8F);
                  e.emit(player, ManifestationForm.LEANING, e.anchor, e.height, e.yaw, 800, 1.0F);
                  break;
               case WRONG_DISTANCE:
                  e.anchor = player.position().add(e.direction.scale(17.0));
                  e.voice(player, PresenceCue.CALM, e.anchor, 0.6F);
                  e.expires = 200;
                  break;
               case BACK_TURN:
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw + 180.0F, 500, 1.0F);
                  break;
               case RISING_HEIGHT:
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, Math.min(e.height, 2.7F), e.yaw, 500, 1.0F);
                  break;
               case LATE_COLOR:
                  e.color(player, 0);
                  e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 400, 1.0F);
                  break;
               case TOUCH:
                  e.emit(player, ManifestationForm.REACHING, e.anchor, e.height, e.yaw, 100, 1.0F);
                  e.expires = 120;
                  break;
               case LOCKED_ROOM:
                  e.sealExits(player, 3);
                  EventSounds.play(player, id, type, e.anchor, seed, 0.9F);
                  e.emit(player, ManifestationForm.ARMS_SPREAD, e.anchor, e.height, e.yaw, 180, 1.0F);
                  e.expires = 480;
                  break;
               case FALSE_EXITS:
                  Vec3 blocked = falseExit(player);
                  if (blocked == null) {
                     return null;
                  }

                  e.edit(player, 7, new Vec3(blocked.x, player.getY(), blocked.z), 500);
                  e.expires = 500;
                  break;
               case POWER_CUT:
                  e.packet(player, 9, 0, player.position(), 110, 1.0F);
                  EventSounds.play(player, id, type, player.position().subtract(e.direction.scale(13.0)), seed, 0.35F);
                  e.expires = 135;
                  break;
               case HEAVY_SHOULDERS:
                  player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 180, 1, false, false, true));
                  EventSounds.play(player, id, type, player.getEyePosition(), seed, 1.0F);
                  e.expires = 200;
                  break;
               case CONTACT:
                  e.edit(player, 8, player.position(), 600);
                  EventSounds.play(player, id, type, e.anchor, seed, 0.75F);
                  e.expires = 8000;
            }

            return e;
         }
      } else if (!PocketRealms.begin(player, type == EncounterType.REPEATING_ROOMS)) {
         return null;
      } else {
         e.expires = 2;
         return e;
      }
   }

   public boolean tick(ServerPlayer player, EntityDirector.Session session) {
      if (player.level().dimension() != this.dimension) {
         return true;
      } else {
         this.tick++;
         InteractionHistory.Observation o = InteractionHistory.get(player);
         long now = player.level().getGameTime();
         if (session.seenSource == this.id && now - session.lastSeen < 20L && this.seenAt < 0L) {
            this.seenAt = this.tick;
         }

         if (this.form != null && this.tick >= this.formUntil) {
            this.packet(player, 1, 0, this.anchor, 0, 0.0F);
            this.form = null;
         }

         if (this.form != null && this.tick % 100 == 0) {
            this.send(player, this.form);
         }

         switch (this.type) {
            case EXTRA_STEP:
               if (this.stage == 0 && o.idle >= 3) {
                  EventSounds.replay(player, this.id, 0, player.position().subtract(this.direction.scale(2.5)), 1.0F);
                  this.stage = 1;
                  this.expires = this.tick + 160;
               } else if (this.stage == 1 && o.moving > 5) {
                  this.stage = 2;
               } else if (this.stage == 2 && o.idle > 2) {
                  EventSounds.replay(player, this.id, 0, player.position().subtract(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.0)), 0.8F);
                  return true;
               }
               break;
            case SECOND_PACE:
               if (o.turns > this.startedTurns) {
                  return true;
               }

               InteractionHistory.Moment past = o.past(8);
               boolean walking = past != null && player.position().subtract(past.feet()).horizontalDistanceSqr() > 0.012 && o.idle < 8;
               if (walking && this.tick >= this.nextPace) {
                  EventSounds.replay(
                     player,
                     this.id,
                     0,
                     player.position().subtract(this.direction.scale(2.8)).add(-this.direction.z * 0.3, 0.0, this.direction.x * 0.3),
                     0.35F + 0.55F * Math.min(1.0F, this.tick / 200.0F)
                  );
                  this.nextPace = this.tick + (this.stage++ % 2 == 0 ? 9 : 12);
               } else if (!walking) {
                  this.nextPace = this.tick + 4;
               }
               break;
            case COUNTER_TURN:
               if (this.stage == 0 && o.turns > this.startedTurns) {
                  AnomalyPlacement.Spot spotx = AnomalyPlacement.find(player, new Random(this.seed + this.tick), 8.0, 15.0, 0.0, 20.0, false);
                  if (spotx != null) {
                     this.anchor = spotx.feet();
                     this.height = spotx.height();
                     this.yaw = spotx.yaw();
                     this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 180, 1.0F);
                     this.stage = 1;
                  }
               }

               if (this.stage == 1 && this.tick % 5 == 0) {
                  Vec3 next = this.anchor.add(player.position().subtract(this.anchor).multiply(1.0, 0.0, 1.0).normalize().scale(0.3));
                  if (AnomalyPlacement.fitHeight(player.serverLevel(), next, this.height) > 0.0F) {
                     this.anchor = next;
                     this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 60, 1.0F);
                  }

                  if (this.anchor.distanceToSqr(player.position()) < 20.0) {
                     return true;
                  }
               }
               break;
            case PLAYER_DOUBLE:
               this.doublePlayer(player, o);
               break;
            case AFTER_PULSE:
               if (this.stage == 0 && o.localStopped >= this.began) {
                  this.edit(player, 1, player.position(), 600);
                  EventSounds.play(player, this.id, this.type, player.position().add(this.direction.scale(2.0)), this.seed, 0.85F);
                  this.expires = this.tick + 620;
                  this.stage++;
               }
               break;
            case ANSWERING_BREATH:
               if (this.stage == 0 && o.idle > 65) {
                  EventSounds.play(player, this.id, this.type, player.position().subtract(this.direction.scale(2.0)), this.seed, 0.8F);
                  this.stage = 1;
               }

               if (this.stage == 1 && o.turns > this.startedTurns) {
                  this.packet(player, 11, 0, this.anchor, 0, 0.0F);
                  this.stage = 2;
               }

               if (this.stage == 2 && o.turns > this.startedTurns + 1) {
                  EventSounds.play(player, this.id, this.type, player.position().add(this.direction.scale(3.0)), this.seed + 1L, 0.9F);
                  this.stage = 3;
                  this.expires = this.tick + 160;
               }

               if (this.stage == 3 && o.turns > this.startedTurns + 2) {
                  this.packet(player, 11, 0, this.anchor, 0, 0.0F);
                  return true;
               }
            case STRAIGHT_TRACE:
            case NEGATIVE_SHAPE:
            case INSIDE_WALL:
            case EMPTY_DOORWAY:
            case REPEATING_ROOMS:
            case HEAD_OVER_WALL:
            case UNDER_BED:
            case DOUBLE_ROOM:
            case MISSING_MIDDLE:
            case FALSE_FLOOR:
            case REPEATED_RECORD:
            case TURNING_RECORD:
            case RETURNED_BLOCK:
            case LAST_CORRIDOR:
            default:
               break;
            case WALL_REPLY:
               if (this.rhythm == null && o.taps.size() == 3 && o.taps.getLast() >= this.began) {
                  long[] taps = o.taps.stream().mapToLong(Long::longValue).toArray();
                  this.rhythm = new long[]{this.tick + 18, this.tick + 18 + taps[1] - taps[0], this.tick + 18 + taps[2] - taps[0]};
                  this.anchor = Vec3.atCenterOf(o.tapped).add(this.direction.scale(2.0));
                  this.expires = (int)this.rhythm[2] + 100;
               }

               if (this.rhythm != null) {
                  for (int beat = 0; beat < this.rhythm.length; beat++) {
                     if (this.tick == this.rhythm[beat]) {
                        EventSounds.replay(player, this.id, 2 + beat, this.anchor, 0.9F);
                     }
                  }
               }
               break;
            case DOOR_HAND:
               if (this.tick > 180 && this.tick % 5 == 0 && this.form != null) {
                  this.anchor = this.anchor.add(this.direction.scale(0.06));
                  this.emit(player, ManifestationForm.HAND, this.anchor, 1.4F, this.yaw, 40, 1.0F);
               }
               break;
            case EXTRA_JOINTS:
               if (this.tick == 110) {
                  this.anchor = this.anchor.add(1.7, 0.2, 1.0);
                  this.emit(player, ManifestationForm.HAND, this.anchor, 2.2F, this.yaw + 45.0F, 180, 1.0F);
               }
               break;
            case RETREATING_PEEK:
               if (player.position().distanceToSqr(this.anchor) < 36.0 && this.tick % 5 == 0) {
                  Vec3 next = this.anchor.add(this.anchor.subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.1));
                  float fit = AnomalyPlacement.fitHeight(player.serverLevel(), next, this.height);
                  if (fit == 0.0F) {
                     return true;
                  }

                  this.anchor = next;
                  this.emit(player, ManifestationForm.FIGURE, this.anchor, fit, this.yaw, 60, 1.0F);
               }
               break;
            case ROUTE_EDIT:
               if (this.stage == 0 && this.tick > 80 && o.fullScans > this.startedFull) {
                  Vec3 alternate = falseExit(player, this.anchor);
                  if (alternate != null) {
                     this.edit(player, 7, new Vec3(alternate.x, player.getY(), alternate.z), 500);
                  }

                  this.stage = 1;
               }
               break;
            case EMPTY_NICHE:
               if (this.stage == 0 && this.tick >= 40 && this.nicheUnseen(player)) {
                  this.openNiche(player);
                  this.stage = 1;
               }
               break;
            case CLOSING_DOOR:
               if (this.tick == 120 && o.door != null) {
                  this.closeDoor(player, o.door);
               }
               break;
            case WORK_WATCHER:
               boolean busy = player.containerMenu != player.inventoryMenu || now - o.workedAt < 40L;
               if (busy && this.stage == 0) {
                  this.formUntil = this.tick + 200;
                  this.expires = this.tick + 300;
               } else if (this.tick > 80 && this.stage == 0) {
                  this.expires = this.tick + 50;
                  this.stage = 1;
               }
               break;
            case BASE_SIEGE:
               this.siege(player, o);
               break;
            case FUTURE_RECORD:
               if (this.tick == 410) {
                  this.packet(player, 1, 1, this.anchor, 0, 0.0F);
               }

               if (this.tick > 2400 && this.stage == 0 && player.position().distanceToSqr(this.anchor) < 784.0) {
                  this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 300, 1.0F);
                  this.stage = 1;
                  this.expires = this.tick + 310;
               }
               break;
            case RECORD_STRIKE:
               if (this.tick == 90) {
                  this.startChase(player);
               }
               break;
            case ANGRY_RETURN:
               if (this.stage == 0 && o.fullScans >= this.startedFull + 2) {
                  this.startChase(player);
                  this.stage = 1;
               }

               if (this.tick == 150 && this.stage == 0) {
                  this.startChase(player);
               }
               break;
            case GROWING_PASSAGE:
               if (this.tick % 35 == 0 && this.tick <= 210) {
                  Vec3 behind = player.position().subtract(this.direction.scale(3 + this.stage));
                  this.placeSeal(player, BlockPos.containing(behind), 300);
                  this.stage++;
               }
               break;
            case PASSAGE_CLAIM:
               if (this.tick == 95) {
                  this.startChase(player);
               }
               break;
            case SHIFTED_ITEM:
               if ((this.tick == 50 || this.tick == 150) && player.serverLevel().getEntity(this.item) instanceof ItemEntity drop) {
                  Vec3 at = player.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(3.0));
                  AnomalyPlacement.Spot floor = EchoPlacement.find(player.serverLevel(), at.add(0.0, 1.0, 0.0));
                  if (floor != null) {
                     drop.setPos(floor.feet().add(0.0, 0.15, 0.0));
                     drop.setDeltaMovement(Vec3.ZERO);
                  }
               }
               break;
            case DISARM:
               if (this.stage == 0 && this.seenAt >= 0L && this.tick - this.seenAt >= 6L) {
                  AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, new Random(this.seed + this.tick), 2.5, 4.5, 120.0, 160.0, false);
                  if (spot == null) {
                     return true;
                  }

                  if (!ScannerRecovery.disarm(player, spot.feet().add(0.0, 0.15, 0.0), 480)) {
                     return true;
                  }

                  this.form = null;
                  this.packet(player, 1, 0, this.anchor, 0, 0.0F);
                  EventSounds.play(player, this.id, this.type, this.anchor, this.seed, 0.9F);
                  this.stage = 1;
                  this.expires = this.tick + 500;
               }

               if (this.stage == 1 && !ScannerRecovery.isDisarmed(player)) {
                  return true;
               }
               break;
            case LEARNED_TRICK:
               if (this.stage == 0
                  && this.tick > 20
                  && (
                     this.learned == 0 && o.resets > this.startedResets
                        || this.learned == 1 && o.doors > this.startedDoors
                        || this.learned == 2 && o.placed > this.startedPlacements
                  )) {
                  if (this.learned == 0) {
                     this.edit(player, 5, this.anchor, 500);
                  } else if (this.learned == 1 && o.door != null) {
                     BlockState state = player.level().getBlockState(o.door);
                     if (state.getBlock() instanceof DoorBlock) {
                        this.setDoor(player, o.door, !(Boolean)state.getValue(DoorBlock.OPEN));
                     }
                  } else {
                     Vec3 side = player.position().add(-this.direction.z * 3.0, 0.0, this.direction.x * 3.0);
                     AnomalyPlacement.Spot fit = EchoPlacement.find(player.serverLevel(), side.add(0.0, 1.0, 0.0));
                     if (fit != null) {
                        this.emit(
                           player, ManifestationForm.HEADLESS, fit.feet(), fit.height(), AnomalyPlacement.facingYaw(fit.feet(), player.position()), 400, 1.0F
                        );
                     }
                  }

                  EventSounds.play(player, this.id, this.type, this.anchor, this.seed + 1L, 1.0F);
                  this.stage = 1;
                  this.expires = this.tick + 500;
               }
               break;
            case WRONG_DISTANCE:
               if (this.tick == 95) {
                  this.packet(player, 11, 0, this.anchor, 0, 0.0F);
                  this.voice(player, PresenceCue.DATA_BREATH, player.getEyePosition().add(this.direction), 0.9F);
               }
               break;
            case BACK_TURN:
               if (this.seenAt >= 0L && this.stage == 0 && !AnomalyPlacement.inView(player, this.anchor, this.height)) {
                  this.edit(player, 4, this.anchor, 1);
                  this.emit(player, ManifestationForm.BACK_LOOK, this.anchor, this.height, this.yaw + 180.0F, 500, 1.0F);
                  this.stage = 1;
                  this.expires = this.tick + 480;
               }
               break;
            case RISING_HEIGHT:
               if (this.stage == 0 && o.fullScans >= this.startedFull + 2) {
                  this.emit(player, ManifestationForm.FIGURE, this.anchor, Math.min(this.height, 4.3F), this.yaw, 260, 1.0F);
                  this.stage = 1;
                  this.expires = this.tick + 220;
               }
               break;
            case LATE_COLOR:
               if (this.seenAt >= 0L && this.stage == 0) {
                  this.form = null;
                  this.packet(player, 1, 0, this.anchor, 0, 0.0F);
                  this.stage = 1;
                  this.expires = this.tick + 190;
               }

               if (this.stage == 1 && this.tick - this.seenAt >= 20L) {
                  this.color(player, 1);
                  this.stage = 2;
               }
               break;
            case TOUCH:
               if (this.tick == 45) {
                  Vec3 forward = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
                  AnomalyPlacement.Spot landing = EchoPlacement.find(
                     player.serverLevel(), player.position().add(forward.scale(0.8)).add(0.0, 0.2, 0.0)
                  );
                  if (landing != null && Math.abs(landing.feet().y - player.getY()) < 0.4) {
                     player.push(forward.x * 0.18, 0.03, forward.z * 0.18);
                     player.hurtMarked = true;
                  }
               }
               break;
            case LOCKED_ROOM:
            case FALSE_EXITS:
               if (this.tick == 100) {
                  this.startChase(player);
               }
               break;
            case POWER_CUT:
               if (this.tick <= 110 && this.tick % 4 == 0) {
                  EventSounds.move(
                     player, this.id, player.getEyePosition().subtract(this.direction.scale(13.0 - 12 * this.tick / 110.0)), 0.35F + 0.65F * this.tick / 110.0F
                  );
               }
               break;
            case HEAVY_SHOULDERS:
               if (o.resets > this.startedResets || o.fullScans >= this.startedFull + 2) {
                  player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                  this.sound(player, 3, player.position(), 0.5F);
                  return true;
               }
               break;
            case CONTACT:
               this.contact(player, o);
         }

         return this.finished || this.tick >= this.expires || this.chase != null && this.chase.isRemoved();
      }
   }

   private void siege(ServerPlayer player, InteractionHistory.Observation o) {
      if (player.position().distanceToSqr(this.anchor) > 4900.0) {
         this.finished = true;
      } else {
         if (this.tick == 1200 || this.tick == 4800 || this.tick == 8400) {
            AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, new Random(this.seed + this.tick), 12.0, 20.0, 90.0, 100.0, false);
            if (spot != null) {
               this.emit(player, ManifestationForm.LEANING, spot.feet(), spot.height(), spot.yaw(), 200, 1.0F);
            }
         }

         if (this.tick % 2400 == 300) {
            EventSounds.play(player, this.id, EncounterType.BASE_SIEGE, this.anchor, this.seed + this.tick, 0.85F);
         }

         if (this.tick == 12000) {
            this.sealExits(player, 1);
            this.stage = 1;
         }

         if (this.stage == 1 && !this.seals.isEmpty() && this.seals.stream().allMatch(pos -> {
            BlockState s = player.level().getBlockState(pos);
            return s.isAir() || s.getBlock() instanceof DoorBlock && (Boolean)s.getValue(DoorBlock.OPEN);
         })) {
            this.finished = true;
         } else {
            if (this.tick == 18000) {
               EventSounds.play(player, this.id, EncounterType.ANGRY_RETURN, this.anchor, this.seed + this.tick, 1.0F);
               this.sealExits(player, 3);
               this.startChase(player);
               this.stage = 2;
            }
         }
      }
   }

   private void doublePlayer(ServerPlayer player, InteractionHistory.Observation o) {
      if (this.tick % 4 == 0) {
         int delay = Math.max(0, 100 - this.tick / 3);
         InteractionHistory.Moment past = o.past(delay);
         if (past != null) {
            Vec3 at = past.feet().add(-this.direction.z * 4.0, 0.0, this.direction.x * 4.0);
            if (this.tick > 260) {
               InteractionHistory.Moment previous = o.past(10);
               if (previous != null) {
                  at = player.position()
                     .add(player.position().subtract(previous.feet()).scale(2.0))
                     .add(-this.direction.z * 4.0, 0.0, this.direction.x * 4.0);
               }
            }

            AnomalyPlacement.Spot fit = EchoPlacement.find(player.serverLevel(), at.add(0.0, 1.0, 0.0));
            if (fit != null) {
               this.emit(player, ManifestationForm.FIGURE, fit.feet(), fit.height(), past.yaw(), 25, 1.0F);
            }

            if (this.tick == 328) {
               this.placeSeal(player, BlockPos.containing(player.position().add(this.direction.scale(3.0))), 100);
            }
         }
      }
   }

   private void contact(ServerPlayer player, InteractionHistory.Observation o) {
      if (this.tick == 1200) {
         this.edit(player, 8, player.position(), 650);
         EventSounds.play(player, this.id, EncounterType.CONTACT, this.anchor, this.seed + this.tick, 0.9F);
      }

      if (this.tick == 2600) {
         if (o.door != null) {
            this.closeDoor(player, o.door);
         } else {
            this.sound(player, 0, player.position().subtract(this.direction.scale(5.0)), 0.7F);
         }
      }

      if (this.tick == 4000) {
         AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, new Random(this.seed), 3.0, 5.0, 0.0, 20.0, false);
         if (spot == null) {
            this.finished = true;
            return;
         }

         this.anchor = spot.feet();
         this.height = spot.height();
         this.yaw = spot.yaw();
         this.direction = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
         this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 400, 1.0F);
         this.startedFull = o.fullScans;
         this.stage = 1;
      }

      if (this.stage == 1) {
         if (player.position().subtract(this.anchor).dot(this.direction) > 1.0) {
            this.finished = true;
            return;
         }

         if (o.fullScans > this.startedFull + 1 || this.tick > 4050 && o.idle > 50) {
            this.startChase(player);
            this.stage = 2;
            this.expires = this.tick + 320;
         }
      }
   }

   private boolean closeDoor(ServerPlayer player, BlockPos door) {
      return this.setDoor(player, door, false);
   }

   private boolean setDoor(ServerPlayer player, BlockPos door, boolean open) {
      BlockState state = player.level().getBlockState(door);
      if (!(state.getBlock() instanceof DoorBlock)) {
         return false;
      } else {
         BlockPos bottom = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? door.below() : door;
         ArrayList<WorldEditJournal.Change> edits = new ArrayList<>();

         for (int i = 0; i < 2; i++) {
            BlockPos pos = bottom.above(i);
            BlockState part = player.level().getBlockState(pos);
            if (part.getBlock() instanceof DoorBlock) {
               edits.add(new WorldEditJournal.Change(pos, (BlockState)part.setValue(DoorBlock.OPEN, open), false));
            }
         }

         int duration = this.type == EncounterType.BASE_SIEGE ? Math.max(300, this.expires - this.tick + 100) : 300;
         int result = WorldEditJournal.get(player.serverLevel()).batch(player, edits, duration);
         if (result > 0) {
            DoorBlock doorBlock = (DoorBlock)state.getBlock();
            HorrorNetwork.worldSound(player, open ? doorBlock.type().doorOpen() : doorBlock.type().doorClose(), Vec3.atCenterOf(bottom), 1.0F, 1.0F);
         }

         return result > 0;
      }
   }

   private void sealExits(ServerPlayer player, int count) {
      int found = 0;

      for (Direction d : Plane.HORIZONTAL) {
         for (int distance = 2; distance <= 8 && found < count; distance++) {
            BlockPos pos = player.blockPosition().relative(d, distance);
            BlockState block = player.level().getBlockState(pos);
            if (block.getBlock() instanceof DoorBlock) {
               if (this.closeDoor(player, pos)) {
                  found++;
                  this.seals.add(pos);
               }
               break;
            }

            Direction side = d.getClockWise();
            boolean narrow = !player.level().getBlockState(pos.relative(side)).getCollisionShape(player.level(), pos.relative(side)).isEmpty()
               && !player.level().getBlockState(pos.relative(side.getOpposite())).getCollisionShape(player.level(), pos.relative(side.getOpposite())).isEmpty();
            if (narrow && block.isAir()) {
               this.placeSeal(player, pos, Math.min(24000, this.expires + 60));
               found++;
               break;
            }
         }
      }

      if (found == 0) {
         Vec3 behind = player.position().subtract(this.direction.scale(3.0));
         this.placeSeal(player, BlockPos.containing(behind), Math.min(24000, this.expires + 60));
      }
   }

   private void placeSeal(ServerPlayer player, BlockPos pos, int duration) {
      List<WorldEditJournal.Change> changes = List.of(
         new WorldEditJournal.Change(pos, ((GhostBlock)ModGhostBlocks.BRITTLE.get()).defaultBlockState(), false),
         new WorldEditJournal.Change(pos.above(), ((GhostBlock)ModGhostBlocks.BRITTLE.get()).defaultBlockState(), false)
      );
      if (player.level().getBlockState(pos).isAir()
         && player.level().getBlockState(pos.above()).isAir()
         && !player.level().getBlockState(pos.below()).getCollisionShape(player.level(), pos.below()).isEmpty()
         && WorldEditJournal.get(player.serverLevel()).batch(player, changes, duration) > 0) {
         this.seals.add(pos);
         this.seals.add(pos.above());
         SoundType material = player.level().getBlockState(pos).getSoundType(player.level(), pos, player);
         HorrorNetwork.worldSound(player, material.getPlaceSound(), Vec3.atCenterOf(pos), 1.0F, material.getPitch());
      }
   }

   private void startChase(ServerPlayer player) {
      if (this.chase == null && (Boolean)HorrorConfig.CHASES.get()) {
         AnomalyPlacement.Spot spot = (this.type == EncounterType.RECORD_STRIKE || this.type == EncounterType.ANGRY_RETURN) && this.recalled != null
            ? EchoPlacement.find(player.serverLevel(), this.anchor.add(0.0, 1.0, 0.0))
            : null;
         if (spot == null && this.type == EncounterType.PASSAGE_CLAIM && AnomalyPlacement.fitHeight(player.serverLevel(), this.anchor, 4.65) > 0.0F) {
            spot = new AnomalyPlacement.Spot(this.anchor, AnomalyPlacement.fitHeight(player.serverLevel(), this.anchor, 4.65), this.yaw);
         }

         if (spot == null) {
            spot = AnomalyPlacement.find(player, new Random(this.seed + this.tick), 5.0, 10.0, 0.0, 100.0, false);
         }

         if (spot != null) {
            this.form = null;
            this.chase = (AnomalyEntity)((EntityType)ModAnomalies.ENTITY.get()).create(player.serverLevel());
            if (this.chase != null) {
               this.chase.setPos(spot.feet());
               this.chase.begin(player, this.id, this.type != EncounterType.BASE_SIEGE);
               player.serverLevel().addFreshEntity(this.chase);
            }
         }
      }
   }

   private void emit(ServerPlayer player, ManifestationForm shape, Vec3 at, float height, float yaw, int duration, float density) {
      this.form = new Manifestation(
         this.id, shape, at.x, at.y, at.z, yaw, height, Math.min(2400, Math.max(1, duration)), this.seed, density
      );
      this.formUntil = this.tick + duration;
      this.send(player, this.form);
   }

   private void send(ServerPlayer player, Manifestation form) {
      HorrorNetwork.send(player, HorrorMessage.manifestation(form));
   }

   private void color(ServerPlayer player, int color) {
      this.packet(player, 10, color, this.anchor, 0, 1.0F);
   }

   private void edit(ServerPlayer player, int kind, Vec3 at, int duration) {
      HorrorNetwork.send(
         player,
         new HorrorMessage(
            8, this.id, kind, at.x, at.y, at.z, kind == 11 ? this.previousSource : this.yaw, this.height, duration, this.seed, 1.0F
         )
      );
   }

   private void sound(ServerPlayer player, int kind, Vec3 at, float strength) {
      this.packet(player, 4, kind, at, 0, strength);
   }

   private void voice(ServerPlayer player, PresenceCue cue, Vec3 at, float strength) {
      this.sound(player, cue.code(), at, strength);
   }

   private void packet(ServerPlayer player, int action, int kind, Vec3 at, int duration, float strength) {
      HorrorNetwork.send(
         player, new HorrorMessage(action, this.id, kind, at.x, at.y, at.z, 0.0F, 1.0F, duration, this.seed + this.tick, strength)
      );
   }

   public void cancel(ServerPlayer player) {
      if (this.chase != null && !this.chase.isRemoved()) {
         this.chase.finish(player);
      }

      for (int source : this.sources) {
         HorrorNetwork.send(player, new HorrorMessage(1, source, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
      }

      ServerLevel original = player.server.getLevel(this.dimension);
      if (original != null) {
         WorldEditJournal.get(original).restore(original, player.getUUID(), true);
      }

      if (this.type == EncounterType.DISARM) {
         ScannerRecovery.recoverDisarmed(player);
      }

      if (this.type == EncounterType.HEAVY_SHOULDERS) {
         player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
      }
   }

   public boolean owns(int source, ServerPlayer player) {
      return this.sources.contains(source)
         && player.position().distanceToSqr(this.form == null ? this.anchor : new Vec3(this.form.x(), this.form.y(), this.form.z())) < 1225.0;
   }

   public Manifestation manifestation() {
      return this.form;
   }

   public Manifestation recordedForm(ServerPlayer player) {
      return this.chase == null
         ? this.form
         : new Manifestation(
            this.id,
            ManifestationForm.FIGURE,
            this.chase.getX(),
            this.chase.getY(),
            this.chase.getZ(),
            AnomalyPlacement.facingYaw(this.chase.position(), player.position()),
            this.chase.bodyHeight(),
            100,
            this.seed,
            1.0F
         );
   }

   public int stage() {
      return this.stage;
   }

   public void disarmHit(int source) {
      if (this.type == EncounterType.DISARM && this.id == source && this.stage == 0 && this.seenAt < 0L) {
         this.seenAt = this.tick;
      }
   }

   private static BlockHitResult wall(ServerPlayer player) {
      BlockHitResult hit = player.level()
         .clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(16.0)), Block.COLLIDER, Fluid.NONE, player));
      return hit.getType() == Type.BLOCK && hit.getDirection().getAxis() != Axis.Y ? hit : null;
   }

   private static Vec3 falseExit(ServerPlayer player) {
      return falseExit(player, null);
   }

   private static Vec3 falseExit(ServerPlayer player, Vec3 exclude) {
      Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();

      for (double degrees : new double[]{45.0, -45.0, 80.0, -80.0, 120.0, -120.0, 180.0, 0.0}) {
         double angle = Math.toRadians(degrees);
         Vec3 d = new Vec3(
            look.x * Math.cos(angle) - look.z * Math.sin(angle), 0.0, look.x * Math.sin(angle) + look.z * Math.cos(angle)
         );
         BlockHitResult hit = player.level()
            .clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(d.scale(14.0)), Block.COLLIDER, Fluid.NONE, player));
         if (hit.getType() == Type.BLOCK
            && hit.getDirection().getAxis() != Axis.Y
            && hit.getLocation().distanceToSqr(player.position()) > 4.0
            && (exclude == null || hit.getLocation().distanceToSqr(exclude) > 16.0)) {
            return hit.getLocation().subtract(d.scale(0.02));
         }
      }

      return null;
   }

   private void openNiche(ServerPlayer player) {
      BlockHitResult hit = this.nicheTarget;
      if (hit != null) {
         ArrayList<WorldEditJournal.Change> changes = new ArrayList<>();
         LinkedHashMap<BlockPos, BlockState> before = new LinkedHashMap<>();

         for (int y = 0; y < 5; y++) {
            for (int width = 0; width < 2; width++) {
               BlockPos pos = new BlockPos(
                  hit.getBlockPos().getX() + (hit.getDirection().getAxis() == Axis.Z ? width : 0),
                  this.nicheFloor + y,
                  hit.getBlockPos().getZ() + (hit.getDirection().getAxis() == Axis.X ? width : 0)
               );
               before.put(pos, player.level().getBlockState(pos));
               changes.add(new WorldEditJournal.Change(pos, Blocks.AIR.defaultBlockState(), false));
            }
         }

         if (WorldEditJournal.get(player.serverLevel()).batch(player, changes, 800) != 0) {
            List<BlockPos> removed = before.entrySet()
               .stream()
               .filter(e -> !e.getValue().isAir() && player.level().getBlockState(e.getKey()).isAir())
               .map(Entry::getKey)
               .toList();
            if (!removed.isEmpty()) {
               HorrorNetwork.erasedBlocks(player, this.id, removed, 800);
               BlockPos at = removed.get(0);
               SoundType material = before.get(at).getSoundType(player.level(), at, player);
               HorrorNetwork.worldSound(player, material.getBreakSound(), Vec3.atCenterOf(at), 1.0F, material.getPitch());
            }
         }
      }
   }

   private boolean nicheUnseen(ServerPlayer player) {
      if (this.nicheTarget == null) {
         return false;
      } else {
         BlockPos p = this.nicheTarget.getBlockPos();
         Vec3 eye = player.getEyePosition();
         Vec3 look = player.getLookAngle();
         int widthX = this.nicheTarget.getDirection().getAxis() == Axis.Z ? 2 : 1;
         int widthZ = this.nicheTarget.getDirection().getAxis() == Axis.X ? 2 : 1;

         for (int x : new int[]{0, widthX}) {
            for (int y : new int[]{0, 5}) {
               for (int z : new int[]{0, widthZ}) {
                  if (new Vec3(p.getX() + x, this.nicheFloor + y, p.getZ() + z).subtract(eye).dot(look) > 0.0) {
                     return false;
                  }
               }
            }
         }

         return true;
      }
   }

   private static BlockPos bed(ServerPlayer player) {
      BlockPos base = player.blockPosition();

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            for (int y = -2; y <= 2; y++) {
               BlockPos pos = base.offset(x, y, z);
               if (player.level().getBlockState(pos).getBlock() instanceof BedBlock) {
                  return pos;
               }
            }
         }
      }

      return null;
   }
}
