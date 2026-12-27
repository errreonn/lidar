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
      this.m_6842_(true);
      this.m_274367_(1.05F);
      this.m_6210_();
   }

   public void begin(ServerPlayer player, int source) {
      this.begin(player, source, true);
   }

   public void begin(ServerPlayer player, int source, boolean arrivalSound) {
      this.target = player.m_20148_();
      this.sourceId = source;
      float fit = AnomalyPlacement.fitHeight(player.m_284548_(), this.m_20182_(), 4.65);
      if (fit > 0.0F) {
         this.bodyHeight = fit;
         this.m_6210_();
      }

      if (arrivalSound) {
         EventSounds.play(player, source, EncounterType.PURSUIT, this.m_20182_(), source, 0.9F);
      }

      this.chaseState(player);
   }

   public int sourceId() {
      return this.sourceId;
   }

   public float bodyHeight() {
      return this.bodyHeight;
   }

   protected void m_8097_() {
   }

   protected void m_7378_(CompoundTag tag) {
      this.lifetime = 0;
   }

   protected void m_7380_(CompoundTag tag) {
   }

   public boolean m_142391_() {
      return false;
   }

   public boolean m_6072_() {
      return false;
   }

   public boolean m_6087_() {
      return false;
   }

   public EntityDimensions m_6972_(Pose pose) {
      return EntityDimensions.m_20395_(this.bodyHeight >= 2.8F ? 1.12F : 0.6F, Math.max(1.9F, this.bodyHeight));
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void m_8119_() {
      super.m_8119_();
      if (!this.m_9236_().f_46443_) {
         ServerLevel level = (ServerLevel)this.m_9236_();
         ServerPlayer player = this.target == null ? null : level.m_7654_().m_6846_().m_11259_(this.target);
         if (player != null && player.m_9236_() == level && EntityDirector.eligible(player) && --this.lifetime > 0 && !(this.m_20280_(player) > 2500.0)) {
            Vec3 to = player.m_20182_().m_82546_(this.m_20182_());
            if (this.f_19797_ % 20 == 0) {
               this.chaseState(player);
            }

            double horizontal = Math.sqrt(to.f_82479_ * to.f_82479_ + to.f_82481_ * to.f_82481_);
            int anger = CampaignData.anger(CampaignData.get(level.m_7654_()).day(level.m_7654_()));
            double speed = this.f_19797_ < 35 ? 0.065 : 0.185 + Math.min(0.09, anger * 0.006);
            TunnelNavigation.Waypoint waypoint = this.navigation.next(level, this.m_20182_(), player.m_20182_(), this.f_19797_);
            Vec3 toward = waypoint.feet().m_82546_(this.m_20182_());
            double length = Math.hypot(toward.f_82479_, toward.f_82481_);
            Vec3 chosen = length < 0.005 ? Vec3.f_82478_ : new Vec3(toward.f_82479_ / length, 0.0, toward.f_82481_ / length).m_82490_(Math.min(speed, length));
            boolean doorPause = this.door(player);
            if (doorPause) {
               chosen = Vec3.f_82478_;
            }

            float fitted = AnomalyPlacement.fitHeight(level, this.m_20182_(), 4.65);
            if (waypoint.height() > 0.0F) {
               fitted = fitted == 0.0F ? waypoint.height() : Math.min(fitted, waypoint.height());
            }

            if (toward.f_82480_ > 0.25 && length < 1.5) {
               fitted = Math.min(fitted, 1.9F);
            }

            if (fitted > 0.0F) {
               float next = fitted < this.bodyHeight ? fitted : Math.min(fitted, this.bodyHeight + 0.08F);
               if (Math.abs(next - this.bodyHeight) > 0.005) {
                  this.bodyHeight = next;
                  this.m_6210_();
               }
            }

            Vec3 before = this.m_20182_();
            double gravity = Math.max(-0.5, this.m_20184_().f_82480_ - 0.06);
            this.m_20334_(chosen.f_82479_, gravity, chosen.f_82481_);
            this.m_6478_(MoverType.SELF, this.m_20184_());
            if (this.m_20096_()) {
               this.m_20256_(this.m_20184_().m_82542_(1.0, 0.0, 1.0));
            }

            if (!doorPause && this.m_20182_().m_82557_(before) < 4.0E-4) {
               this.stillTicks++;
            } else {
               this.stillTicks = 0;
            }

            if (this.stillTicks > 65) {
               this.finish(player);
            } else {
               float yaw = AnomalyPlacement.facingYaw(this.m_20182_(), player.m_20182_());
               if (this.f_19797_ % 3 == 0) {
                  EventSounds.move(player, this.sourceId, this.m_20182_().m_82520_(0.0, Math.min(1.3, this.bodyHeight * 0.6), 0.0), 0.9F);
                  Manifestation form = new Manifestation(
                     this.sourceId, ManifestationForm.FIGURE, this.m_20185_(), this.m_20186_(), this.m_20189_(), yaw, this.bodyHeight, 16, this.sourceId, 1.0F
                  );
                  HorrorNetwork.send(player, HorrorMessage.manifestation(form));
               }

               if (!this.struck
                  && this.f_19797_ > 40
                  && horizontal < 1.15
                  && Math.abs(to.f_82480_) < 1.8
                  && !player.m_7500_()
                  && player.m_21223_() > 4.0F
                  && AnomalyPlacement.clearRay(player, this.m_20182_().m_82520_(0.0, Math.min(this.bodyHeight * 0.65, 1.4), 0.0))) {
                  float damage = (float)Math.min((Double)HorrorConfig.DAMAGE.get(), (double)Math.max(0.0F, player.m_21223_() - 4.0F));
                  if (damage > 0.0F && player.m_6469_(level.m_269111_().m_269264_(), damage)) {
                     HitConsequences.landed(player, this.m_20182_().m_82520_(0.0, this.bodyHeight * 0.6, 0.0), 0.55F);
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
      BlockHitResult hit = this.m_9236_()
         .m_45547_(new ClipContext(this.m_20182_().m_82520_(0.0, 0.9, 0.0), player.m_20182_().m_82520_(0.0, 0.9, 0.0), Block.COLLIDER, Fluid.NONE, this));
      if (hit.m_6662_() == Type.BLOCK && !(hit.m_82450_().m_82557_(this.m_20182_()) > 3.0)) {
         BlockState state = this.m_9236_().m_8055_(hit.m_82425_());
         if (state.m_60734_() instanceof DoorBlock door && !(Boolean)state.m_61143_(DoorBlock.f_52727_)) {
            BlockPos bottom = state.m_61143_(DoorBlock.f_52730_) == DoubleBlockHalf.UPPER ? hit.m_82425_().m_7495_() : hit.m_82425_();
            if (!bottom.equals(this.waitingDoor)) {
               this.waitingDoor = bottom;
               this.doorWait = 0;
            }

            if (++this.doorWait < 30) {
               return true;
            } else {
               ArrayList<WorldEditJournal.Change> changes = new ArrayList<>();

               for (int i = 0; i < 2; i++) {
                  BlockPos pos = bottom.m_6630_(i);
                  BlockState part = this.m_9236_().m_8055_(pos);
                  if (part.m_60734_() instanceof DoorBlock) {
                     changes.add(new WorldEditJournal.Change(pos, (BlockState)part.m_61124_(DoorBlock.f_52727_, true), false));
                  }
               }

               if (WorldEditJournal.get((ServerLevel)this.m_9236_()).batch(player, changes, 240) > 0) {
                  HorrorNetwork.worldSound(player, door.m_278711_().f_271141_(), Vec3.m_82512_(bottom), 1.0F, 1.0F);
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
      if (player != null && player.f_8906_ != null && this.sourceId > 0) {
         HorrorNetwork.send(player, new HorrorMessage(1, this.sourceId, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
      }

      this.m_146870_();
   }

   private void chaseState(ServerPlayer player) {
      HorrorNetwork.send(
         player, new HorrorMessage(17, this.sourceId, 1, this.m_20185_(), this.m_20186_(), this.m_20189_(), 0.0F, 1.0F, Math.max(1, this.lifetime), 0L, 1.0F)
      );
   }
}
