package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EncounterRun {
   private final EncounterType type;
   private final int source;
   private final long seed;
   private int tick;
   private int stage;
   private int seenAt = -1;
   private int expires;
   private boolean waitingForScan;
   private Manifestation form;
   private AnomalyEntity core;
   private ExpansionEncounter expanded;
   private Vec3 soundPosition;
   private Vec3 playerPosition;
   private final ResourceKey<Level> dimension;

   private EncounterRun(EncounterType type, int source, long seed, ServerPlayer player) {
      this.type = type;
      this.source = source;
      this.seed = seed;
      this.dimension = player.level().dimension();
      this.expires = 520;
   }

   public static EncounterRun begin(EncounterType type, ServerPlayer player, EntityDirector.Session state) {
      Random random = state.random;
      int source = EntityDirector.nextSource();
      EncounterRun run = new EncounterRun(type, source, random.nextLong(), player);
      if (type.scripted()) {
         run.expanded = ExpansionEncounter.begin(type, source, run.seed, player, state);
         if (run.expanded == null) {
            return null;
         } else {
            state.lastSource = source;
            return run;
         }
      } else if (type.soundOnly()) {
         Vec3 back = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(type == EncounterType.FOOTSTEPS ? -5.0 : 14.0);
         run.soundPosition = player.position().add(back).add((random.nextDouble() - 0.5) * 5.0, 0.0, (random.nextDouble() - 0.5) * 5.0);
         run.expires = type == EncounterType.FOOTSTEPS ? 125 : 95;
         return run;
      } else if (type == EncounterType.SENSOR_DRIFT) {
         run.effect(player, 0, 50, 0.45F);
         EventSounds.play(player, source, type, player.getEyePosition(), run.seed, 0.9F);
         run.expires = 80;
         return run;
      } else if (type == EncounterType.VANISHING_TRACE) {
         if (state.lastSource == 0) {
            return null;
         } else {
            HorrorNetwork.send(player, new HorrorMessage(1, state.lastSource, 1, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
            EventSounds.play(player, source, type, player.getEyePosition(), run.seed, 0.9F);
            run.effect(player, 1, 18, 0.2F);
            run.expires = 80;
            return run;
         }
      } else if (type == EncounterType.FACE) {
         if (!ScannerUpgrades.hasSweep(player)) {
            return null;
         } else {
            run.waitingForScan = true;
            HorrorNetwork.send(player, new HorrorMessage(6, source, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, run.seed, 1.0F));
            state.lastSource = source;
            return run;
         }
      } else if (type == EncounterType.DOOR_SEAL) {
         if (!(Boolean)HorrorConfig.WORLD_INTERFERENCE.get()) {
            return null;
         } else {
            Vec3 behind = player.position().subtract(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(3.0));
            BlockPos pos = BlockPos.containing(behind);
            if (player.level().getBlockState(pos.below()).getCollisionShape(player.level(), pos.below()).isEmpty()) {
               return null;
            } else {
               TemporaryObstructions journal = TemporaryObstructions.get(player.serverLevel());
               if (!journal.place(player, pos, 130)) {
                  return null;
               } else {
                  journal.place(player, pos.above(), 130);
                  run.soundPosition = Vec3.atCenterOf(pos);
                  EventSounds.play(player, source, type, run.soundPosition, run.seed, 1.0F);
                  run.expires = 150;
                  return run;
               }
            }
         }
      } else {
         double min = type == EncounterType.BEHIND_YOU
            ? 3.5
            : (
               type == EncounterType.TUNNEL_PROBE
                  ? 4.5
                  : (type == EncounterType.PURSUIT ? 10.0 : (type == EncounterType.PHANTOM_BARRIER ? 4.0 : (type == EncounterType.FALSE_RETURN ? 4.5 : 13.0)))
            );
         double max = type == EncounterType.BEHIND_YOU
            ? 6.5
            : (type == EncounterType.TUNNEL_PROBE ? 10.0 : (type == EncounterType.PHANTOM_BARRIER ? 8.0 : (type == EncounterType.FALSE_RETURN ? 8.0 : 23.5)));
         double angle = type == EncounterType.BEHIND_YOU ? 180.0 : (type == EncounterType.PASSING_SHAPE ? 65.0 : 0.0);
         AnomalyPlacement.Spot spot = type == EncounterType.CEILING_CRAWL
            ? AnomalyPlacement.findCeiling(player, random)
            : AnomalyPlacement.find(player, random, min, max, angle, type == EncounterType.TUNNEL_PROBE ? 25.0 : 105.0, type == EncounterType.CORNER_PEEK);
         if (spot == null) {
            return null;
         } else {
            ManifestationForm shape = switch (type) {
               case FALSE_RETURN -> ManifestationForm.FRACTURE;
               case PHANTOM_BARRIER -> ManifestationForm.BARRIER;
               case CEILING_CRAWL -> ManifestationForm.CEILING;
               default -> ManifestationForm.FIGURE;
            };
            float height = type == EncounterType.FALSE_RETURN ? 0.65F : spot.height();
            Vec3 feet = spot.feet();
            if (type == EncounterType.DISTANT_WATCHER && random.nextInt(3) == 0) {
               ManifestationForm[] variants = new ManifestationForm[]{
                  ManifestationForm.LYING,
                  ManifestationForm.LEANING,
                  ManifestationForm.ARMS_SPREAD,
                  ManifestationForm.REACHING,
                  ManifestationForm.HEADLESS,
                  ManifestationForm.ARMLESS,
                  ManifestationForm.BROKEN,
                  ManifestationForm.GLITCHED,
                  ManifestationForm.FLOATING,
                  ManifestationForm.FLYING
               };
               shape = variants[random.nextInt(variants.length)];
               if (shape == ManifestationForm.LYING) {
                  height = 0.9F;
               }

               if (shape == ManifestationForm.FLOATING || shape == ManifestationForm.FLYING) {
                  Vec3 floating = feet.add(0.0, 1.2, 0.0);
                  if (AnomalyPlacement.fitHeight(player.serverLevel(), floating, 4.65) >= 4.65F) {
                     feet = floating;
                     height = 4.65F;
                  } else {
                     shape = ManifestationForm.LEANING;
                  }
               }
            }

            if (type == EncounterType.FALSE_RETURN) {
               feet = feet.add(0.0, 1.0, 0.0);
            }

            run.form = new Manifestation(
               source, shape, feet.x, feet.y, feet.z, spot.yaw(), height, 520, run.seed, type == EncounterType.FALSE_RETURN ? 0.22F : 1.0F
            );
            state.lastSource = source;
            run.playerPosition = player.position();
            if (type == EncounterType.TUNNEL_PROBE || type == EncounterType.BEHIND_YOU) {
               run.expires = Integer.MAX_VALUE;
            }

            if (type == EncounterType.PURSUIT) {
               if (!(Boolean)HorrorConfig.CHASES.get()) {
                  return null;
               }

               run.core = (AnomalyEntity)((EntityType)ModAnomalies.ENTITY.get()).create(player.serverLevel());
               if (run.core == null) {
                  return null;
               }

               run.core.setPos(feet);
               run.core.begin(player, source);
               player.serverLevel().addFreshEntity(run.core);
               run.expires = 350;
            } else if (type != EncounterType.MEMORY_ECHO && type != EncounterType.MEMORY_STORM) {
               run.send(player);
            } else {
               HorrorMessage m = HorrorMessage.manifestation(run.form);
               HorrorNetwork.send(
                  player,
                  new HorrorMessage(
                     type == EncounterType.MEMORY_STORM ? 7 : 3,
                     m.id(),
                     m.kind(),
                     m.x(),
                     m.y(),
                     m.z(),
                     m.yaw(),
                     m.height(),
                     m.duration(),
                     m.seed(),
                     m.strength()
                  )
               );
               run.expires = type == EncounterType.MEMORY_STORM ? 360 : 90 + random.nextInt(90);
               EventSounds.play(player, source, type, player.getEyePosition(), run.seed, 0.85F);
            }

            return run;
         }
      }
   }

   public boolean tick(ServerPlayer player, EntityDirector.Session state) {
      if (this.expanded != null) {
         boolean done = this.expanded.tick(player, state);
         if (done) {
            this.expanded.cancel(player);
         }

         return done;
      } else if (player.level().dimension() != this.dimension) {
         this.cancel(player);
         return true;
      } else if (this.waitingForScan) {
         return false;
      } else {
         this.tick++;
         if (state.seenSource == this.source && player.level().getGameTime() - state.lastSeen < 15L && this.seenAt < 0) {
            this.seenAt = this.tick;
         }

         if (this.type == EncounterType.FOOTSTEPS && this.tick % 18 == 1 && this.tick < 110) {
            this.soundPosition = this.soundPosition.add(player.position().subtract(this.soundPosition).normalize().scale(0.35));
            this.sound(player, 1, 0.42F + this.tick % 3 * 0.04F);
         }

         if (this.type == EncounterType.DISTANT_KNOCK && (this.tick == 12 || this.tick == 65)) {
            this.sound(player, 0, this.tick == 12 ? 0.7F : 0.32F);
         }

         if (this.type == EncounterType.BEHIND_YOU && this.seenAt < 0 && this.form != null) {
            Vec3 shift = player.position().subtract(this.playerPosition);
            this.playerPosition = player.position();
            Vec3 at = new Vec3(this.form.x(), this.form.y(), this.form.z()).add(shift);
            float fit = AnomalyPlacement.fitHeight(player.serverLevel(), at, 4.65);
            if (fit > 0.0F) {
               this.form = new Manifestation(
                  this.source,
                  this.form.form(),
                  at.x,
                  at.y,
                  at.z,
                  AnomalyPlacement.facingYaw(at, player.position()),
                  fit,
                  120,
                  this.seed,
                  1.0F
               );
            }

            if (this.tick % 3 == 0) {
               this.send(player);
            }
         }

         if (this.type == EncounterType.TUNNEL_PROBE && this.form != null) {
            if (this.tick % 60 == 0) {
               this.send(player);
            }

            Vec3 atx = new Vec3(this.form.x(), this.form.y(), this.form.z());
            if (this.seenAt >= 0 && player.position().distanceToSqr(atx) < 4.0) {
               this.remove(player, false);
               return true;
            } else {
               return false;
            }
         } else {
            if (this.type == EncounterType.BEHIND_YOU && this.tick == 70 && this.seenAt < 0 && (this.seed & 3L) == 0L && this.form != null) {
               this.soundPosition = new Vec3(this.form.x(), this.form.y() + Math.min(1.6, this.form.height() * 0.8), this.form.z());
               this.sound(player, 4, 0.35F);
            }

            if (this.type == EncounterType.STALKING
               && this.seenAt >= 0
               && this.tick - this.seenAt > 45
               && this.stage < 3
               && !AnomalyPlacement.inView(player, new Vec3(this.form.x(), this.form.y(), this.form.z()), this.form.height())) {
               double min = Math.max(3.5, (double)(13 - this.stage * 3));
               double max = min + 4.0;
               AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, state.random, min, max, 0.0, 135.0, false);
               if (spot != null && !AnomalyPlacement.inView(player, spot.feet(), spot.height())) {
                  Vec3 p = spot.feet();
                  this.form = new Manifestation(
                     this.source, ManifestationForm.FIGURE, p.x, p.y, p.z, spot.yaw(), spot.height(), 300, this.seed, 1.0F
                  );
                  this.send(player);
                  this.stage++;
                  this.seenAt = -1;
               }
            }

            if (this.type == EncounterType.PASSING_SHAPE && this.form != null && this.tick % 5 == 0 && this.tick < 60) {
               double yaw = Math.toRadians(this.form.yaw());
               Vec3 pos = new Vec3(this.form.x() + Math.cos(yaw) * 0.22, this.form.y(), this.form.z() + Math.sin(yaw) * 0.22);
               float fitx = AnomalyPlacement.fitHeight(player.serverLevel(), pos, this.form.height());
               if (fitx > 0.0F) {
                  this.form = new Manifestation(
                     this.source, this.form.form(), pos.x, pos.y, pos.z, this.form.yaw(), fitx, 50, this.seed, 1.0F
                  );
                  this.send(player);
               }

               this.expires = 85;
            }

            if (this.seenAt >= 0
               && this.type != EncounterType.STALKING
               && this.type != EncounterType.PURSUIT
               && this.type != EncounterType.PHANTOM_BARRIER
               && this.type != EncounterType.FACE) {
               int delay = this.type == EncounterType.FALSE_RETURN ? 12 : 28 + (int)Math.abs(this.seed % 35L);
               this.expires = Math.min(this.expires, this.seenAt + delay);
            }

            if (this.core != null && this.core.isRemoved()) {
               this.cancel(player);
               return true;
            } else if (this.tick < this.expires) {
               return false;
            } else {
               boolean erase = this.type == EncounterType.MEMORY_ECHO || this.type == EncounterType.MEMORY_STORM;
               this.remove(player, erase);
               return true;
            }
         }
      }
   }

   public boolean owns(int id, ServerPlayer player) {
      if (this.expanded != null) {
         return this.expanded.owns(id, player);
      } else if (id != this.source) {
         return false;
      } else {
         Vec3 at = this.core != null ? this.core.position() : (this.form == null ? null : new Vec3(this.form.x(), this.form.y(), this.form.z()));
         return at != null && player.position().distanceToSqr(at) < 1225.0;
      }
   }

   public EncounterType type() {
      return this.type;
   }

   public int source() {
      return this.source;
   }

   public int stage() {
      return this.expanded == null ? this.stage : this.expanded.stage();
   }

   public void disarmHit(int source) {
      if (this.expanded != null) {
         this.expanded.disarmHit(source);
      }
   }

   public boolean waitingForFullScan() {
      return this.waitingForScan;
   }

   public boolean fullScanStarted(ServerPlayer player, int token) {
      if (this.waitingForScan && this.type == EncounterType.FACE && token == this.source) {
         this.waitingForScan = false;
         this.tick = 0;
         this.expires = 2400;
         this.form = FacePlacement.create(player.level(), player.getEyePosition(), player.getLookAngle(), player.getY(), this.source, this.seed, this.expires);
         if (this.form != null) {
            SharedManifestations.publish(player, this.form);
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean fullScanFinished(ServerPlayer player, int token) {
      if (this.type == EncounterType.FACE && !this.waitingForScan && token == this.source) {
         this.remove(player, false);
         return true;
      } else {
         return false;
      }
   }

   public Manifestation manifestation() {
      return this.expanded == null ? this.form : this.expanded.manifestation();
   }

   public Manifestation recordedForm(ServerPlayer player) {
      if (this.expanded != null) {
         return this.expanded.recordedForm(player);
      } else {
         return this.core != null
            ? new Manifestation(
               this.source,
               ManifestationForm.FIGURE,
               this.core.getX(),
               this.core.getY(),
               this.core.getZ(),
               AnomalyPlacement.facingYaw(this.core.position(), player.position()),
               this.core.bodyHeight(),
               100,
               this.seed,
               1.0F
            )
            : this.form;
      }
   }

   public void cancel(ServerPlayer player) {
      if (this.expanded != null) {
         this.expanded.cancel(player);
      } else {
         this.remove(player, false);
      }

      TemporaryObstructions.get(player.serverLevel()).restore(player.serverLevel(), player.getUUID(), true);
   }

   private void remove(ServerPlayer player, boolean erase) {
      if (this.core != null && !this.core.isRemoved()) {
         this.core.finish(player);
      }

      HorrorNetwork.send(player, new HorrorMessage(1, this.source, erase ? 1 : 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
   }

   private void send(ServerPlayer player) {
      HorrorNetwork.send(player, HorrorMessage.manifestation(this.form));
   }

   private void effect(ServerPlayer player, int kind, int duration, float strength) {
      HorrorNetwork.send(player, new HorrorMessage(2, this.source, kind, 0.0, 0.0, 0.0, 0.0F, 1.0F, duration, this.seed, strength));
   }

   private void sound(ServerPlayer player, int kind, float volume) {
      HorrorNetwork.send(
         player,
         new HorrorMessage(
            4,
            this.source,
            kind,
            this.soundPosition.x,
            this.soundPosition.y,
            this.soundPosition.z,
            0.0F,
            1.0F,
            0,
            this.seed + this.tick,
            volume
         )
      );
   }
}
