package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.story.CampaignData;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;

public class AnomalyEntity extends Entity {
   private UUID target;
   private int sourceId;
   private int lifetime = 320;
   private float bodyHeight = 4.65F;
   private boolean struck;
   private int stillTicks;
   private BlockPos waitingDoor;
   private int doorWait;
   private final TunnelNavigation navigation = new TunnelNavigation();

   public AnomalyEntity(EntityType<? extends AnomalyEntity> type, Level level) {
      super(type, level);
      this.setInvisible(true);
      this.setMaxUpStep(1.05F);
      this.refreshDimensions();
   }

   public void begin(ServerPlayer player, int source) {
      this.begin(player, source, true);
   }

   public void begin(ServerPlayer player, int source, boolean arrivalSound) {
      this.target = player.getUUID();
      this.sourceId = source;
      float fit = AnomalyPlacement.fitHeight(player.serverLevel(), this.position(), 4.65);
      if (fit > 0.0F) {
         this.bodyHeight = fit;
         this.refreshDimensions();
      }

      if (arrivalSound) {
         EventSounds.play(player, source, EncounterType.PURSUIT, this.position(), source, 0.9F);
      }

      this.chaseState(player);
   }

   public int sourceId() {
      return this.sourceId;
   }

   public float bodyHeight() {
      return this.bodyHeight;
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.lifetime = 0;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(this.bodyHeight >= 2.8F ? 1.12F : 0.6F, Math.max(1.9F, this.bodyHeight));
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         ServerLevel level = (ServerLevel)this.level();
         ServerPlayer player = this.target == null ? null : level.getServer().getPlayerList().getPlayer(this.target);
         if (player != null && player.level() == level && EntityDirector.eligible(player) && --this.lifetime > 0 && !(this.distanceToSqr(player) > 2500.0)) {
            Vec3 to = player.position().subtract(this.position());
            if (this.tickCount % 20 == 0) {
               this.chaseState(player);
            }

            double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
            int anger = CampaignData.anger(CampaignData.get(level.getServer()).day(level.getServer()));
            double speed = this.tickCount < 35 ? 0.065 : 0.185 + Math.min(0.09, anger * 0.006);
            TunnelNavigation.Waypoint waypoint = this.navigation.next(level, this.position(), player.position(), this.tickCount);
            Vec3 toward = waypoint.feet().subtract(this.position());
            double length = Math.hypot(toward.x, toward.z);
            Vec3 chosen = length < 0.005 ? Vec3.ZERO : new Vec3(toward.x / length, 0.0, toward.z / length).scale(Math.min(speed, length));
            boolean doorPause = this.door(player);
            if (doorPause) {
               chosen = Vec3.ZERO;
            }

            float fitted = AnomalyPlacement.fitHeight(level, this.position(), 4.65);
            if (waypoint.height() > 0.0F) {
               fitted = fitted == 0.0F ? waypoint.height() : Math.min(fitted, waypoint.height());
            }

            if (toward.y > 0.25 && length < 1.5) {
               fitted = Math.min(fitted, 1.9F);
            }

            if (fitted > 0.0F) {
               float next = fitted < this.bodyHeight ? fitted : Math.min(fitted, this.bodyHeight + 0.08F);
               if (Math.abs(next - this.bodyHeight) > 0.005) {
                  this.bodyHeight = next;
                  this.refreshDimensions();
               }
            }

            Vec3 before = this.position();
            double gravity = Math.max(-0.5, this.getDeltaMovement().y - 0.06);
            this.setDeltaMovement(chosen.x, gravity, chosen.z);
            this.move(MoverType.SELF, this.getDeltaMovement());
            if (this.onGround()) {
               this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            }

            if (!doorPause && this.position().distanceToSqr(before) < 4.0E-4) {
               this.stillTicks++;
            } else {
               this.stillTicks = 0;
            }

            if (this.stillTicks > 65) {
               this.finish(player);
            } else {
               float yaw = AnomalyPlacement.facingYaw(this.position(), player.position());
               if (this.tickCount % 3 == 0) {
                  EventSounds.move(player, this.sourceId, this.position().add(0.0, Math.min(1.3, this.bodyHeight * 0.6), 0.0), 0.9F);
                  Manifestation form = new Manifestation(
                     this.sourceId, ManifestationForm.FIGURE, this.getX(), this.getY(), this.getZ(), yaw, this.bodyHeight, 16, this.sourceId, 1.0F
                  );
                  HorrorNetwork.send(player, HorrorMessage.manifestation(form));
               }

               if (!this.struck
                  && this.tickCount > 40
                  && horizontal < 1.15
                  && Math.abs(to.y) < 1.8
                  && !player.isCreative()
                  && player.getHealth() > 4.0F
                  && AnomalyPlacement.clearRay(player, this.position().add(0.0, Math.min(this.bodyHeight * 0.65, 1.4), 0.0))) {
                  float damage = (float)Math.min((Double)HorrorConfig.DAMAGE.get(), (double)Math.max(0.0F, player.getHealth() - 4.0F));
                  if (damage > 0.0F && player.hurt(level.damageSources().generic(), damage)) {
                     HitConsequences.landed(player, this.position().add(0.0, this.bodyHeight * 0.6, 0.0), 0.55F);
                  }

                  this.struck = true;
                  this.lifetime = Math.min(this.lifetime, 12);
               }
            }
         } else {
            this.finish(player);
         }
      }
   }

   private boolean door(ServerPlayer player) {
      BlockHitResult hit = this.level()
         .clip(new ClipContext(this.position().add(0.0, 0.9, 0.0), player.position().add(0.0, 0.9, 0.0), Block.COLLIDER, Fluid.NONE, this));
      if (hit.getType() == Type.BLOCK && !(hit.getLocation().distanceToSqr(this.position()) > 3.0)) {
         BlockState state = this.level().getBlockState(hit.getBlockPos());
         if (state.getBlock() instanceof DoorBlock door && !(Boolean)state.getValue(DoorBlock.OPEN)) {
            BlockPos bottom = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? hit.getBlockPos().below() : hit.getBlockPos();
            if (!bottom.equals(this.waitingDoor)) {
               this.waitingDoor = bottom;
               this.doorWait = 0;
            }

            if (++this.doorWait < 30) {
               return true;
            } else {
               ArrayList<WorldEditJournal.Change> changes = new ArrayList<>();

               for (int i = 0; i < 2; i++) {
                  BlockPos pos = bottom.above(i);
                  BlockState part = this.level().getBlockState(pos);
                  if (part.getBlock() instanceof DoorBlock) {
                     changes.add(new WorldEditJournal.Change(pos, (BlockState)part.setValue(DoorBlock.OPEN, true), false));
                  }
               }

               if (WorldEditJournal.get((ServerLevel)this.level()).batch(player, changes, 240) > 0) {
                  HorrorNetwork.worldSound(player, door.type().doorOpen(), Vec3.atCenterOf(bottom), 1.0F, 1.0F);
                  this.navigation.invalidate();
               }

               this.waitingDoor = null;
               this.doorWait = 0;
               return false;
            }
         } else {
            this.waitingDoor = null;
            this.doorWait = 0;
            return false;
         }
      } else {
         this.waitingDoor = null;
         this.doorWait = 0;
         return false;
      }
   }

   public void finish(ServerPlayer player) {
      if (player != null && player.connection != null && this.sourceId > 0) {
         HorrorNetwork.send(player, new HorrorMessage(1, this.sourceId, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
      }

      this.discard();
   }

   private void chaseState(ServerPlayer player) {
      HorrorNetwork.send(
         player, new HorrorMessage(17, this.sourceId, 1, this.getX(), this.getY(), this.getZ(), 0.0F, 1.0F, Math.max(1, this.lifetime), 0L, 1.0F)
      );
   }
}
