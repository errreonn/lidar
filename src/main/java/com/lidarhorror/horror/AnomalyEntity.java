/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientGamePacketListener
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntityDimensions
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.MoverType
 *  net.minecraft.world.entity.Pose
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.DoorBlock
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.properties.DoubleBlockHalf
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.network.NetworkHooks
 */
package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EncounterType;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.EventSounds;
import com.lidarhorror.horror.HitConsequences;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.TunnelNavigation;
import com.lidarhorror.horror.WorldEditJournal;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.story.CampaignData;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class AnomalyEntity
extends Entity {
    private UUID target;
    private int sourceId;
    private int lifetime = 320;
    private float bodyHeight = 4.65f;
    private boolean struck;
    private int stillTicks;
    private BlockPos waitingDoor;
    private int doorWait;
    private final TunnelNavigation navigation = new TunnelNavigation();

    public AnomalyEntity(EntityType<? extends AnomalyEntity> type, Level level) {
        super(type, level);
        this.setInvisible(true);
        this.setMaxUpStep(1.05f);
        this.refreshDimensions();
    }

    public void begin(ServerPlayer player, int source) {
        this.begin(player, source, true);
    }

    public void begin(ServerPlayer player, int source, boolean arrivalSound) {
        this.target = player.getUUID();
        this.sourceId = source;
        float fit = AnomalyPlacement.fitHeight((Level)player.serverLevel(), this.position(), 4.65);
        if (fit > 0.0f) {
            this.bodyHeight = fit;
            this.refreshDimensions();
        }
        if (arrivalSound) {
            EventSounds.play(player, source, EncounterType.PURSUIT, this.position(), source, 0.9f);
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

    public EntityDimensions lambda$addAdditionalSaveData$2(Pose pose) {
        return EntityDimensions.scalable((float)(this.bodyHeight >= 2.8f ? 1.12f : 0.6f), (float)Math.max(1.9f, this.bodyHeight));
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket((Entity)this);
    }

    public void lerpMotion() {
        ServerPlayer player;
        super.lerpMotion();
        if (this.level().isClientSide) {
            return;
        }
        ServerLevel level = (ServerLevel)this.level();
        ServerPlayer serverPlayer = player = this.target == null ? null : level.getServer().getPlayerList().lambda$placeNewPlayer$0(this.target);
        if (player == null || player.level() != level || !EntityDirector.eligible(player) || --this.lifetime <= 0 || this.getZ((Entity)player) > 2500.0) {
            this.finish(player);
            return;
        }
        Vec3 to = player.position().multiply(this.position());
        if (this.tickCount % 20 == 0) {
            this.chaseState(player);
        }
        double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
        int anger = CampaignData.anger(CampaignData.get(level.getServer()).day(level.getServer()));
        double speed = this.tickCount < 35 ? 0.065 : 0.185 + Math.min(0.09, (double)anger * 0.006);
        TunnelNavigation.Waypoint waypoint = this.navigation.next(level, this.position(), player.position(), this.tickCount);
        Vec3 toward = waypoint.feet().multiply(this.position());
        double length = Math.hypot(toward.x, toward.z);
        Vec3 chosen = length < 0.005 ? Vec3.ZERO : new Vec3(toward.x / length, 0.0, toward.z / length).lambda$static$1(Math.min(speed, length));
        boolean doorPause = this.door(player);
        if (doorPause) {
            chosen = Vec3.ZERO;
        }
        float fitted = AnomalyPlacement.fitHeight((Level)level, this.position(), 4.65);
        if (waypoint.height() > 0.0f) {
            float f = fitted = fitted == 0.0f ? waypoint.height() : Math.min(fitted, waypoint.height());
        }
        if (toward.y > 0.25 && length < 1.5) {
            fitted = Math.min(fitted, 1.9f);
        }
        if (fitted > 0.0f) {
            float next;
            float f = next = fitted < this.bodyHeight ? fitted : Math.min(fitted, this.bodyHeight + 0.08f);
            if ((double)Math.abs(next - this.bodyHeight) > 0.005) {
                this.bodyHeight = next;
                this.refreshDimensions();
            }
        }
        Vec3 before = this.position();
        double gravity = Math.max(-0.5, this.getDeltaMovement().y - 0.06);
        this.setIsInPowderSnow(chosen.x, gravity, chosen.z);
        this.lambda$updateAutoJump$0(MoverType.SELF, this.getDeltaMovement());
        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.0, 1.0));
        }
        this.stillTicks = !doorPause && this.position().lengthSqr(before) < 4.0E-4 ? ++this.stillTicks : 0;
        if (this.stillTicks > 65) {
            this.finish(player);
            return;
        }
        float yaw = AnomalyPlacement.facingYaw(this.position(), player.position());
        if (this.tickCount % 3 == 0) {
            EventSounds.move(player, this.sourceId, this.position().lambda$static$0(0.0, Math.min(1.3, (double)this.bodyHeight * 0.6), 0.0), 0.9f);
            Manifestation form = new Manifestation(this.sourceId, ManifestationForm.FIGURE, this.getX(), this.getY(), this.getZ(), yaw, this.bodyHeight, 16, this.sourceId, 1.0f);
            HorrorNetwork.send(player, HorrorMessage.manifestation(form));
        }
        if (!this.struck && this.tickCount > 40 && horizontal < 1.15 && Math.abs(to.y) < 1.8 && !player.isCreative() && player.getHealth() > 4.0f && AnomalyPlacement.clearRay(player, this.position().lambda$static$0(0.0, Math.min((double)this.bodyHeight * 0.65, 1.4), 0.0))) {
            float damage = (float)Math.min((Double)HorrorConfig.DAMAGE.get(), (double)Math.max(0.0f, player.getHealth() - 4.0f));
            if (damage > 0.0f && player.sendSystemMessage(level.damageSources().generic(), damage)) {
                HitConsequences.landed(player, this.position().lambda$static$0(0.0, (double)this.bodyHeight * 0.6, 0.0), 0.55f);
            }
            this.struck = true;
            this.lifetime = Math.min(this.lifetime, 12);
        }
    }

    private boolean door(ServerPlayer player) {
        BlockPos bottom;
        DoorBlock door;
        BlockState state;
        BlockHitResult hit;
        block9: {
            block8: {
                hit = this.level().lambda$isBlockInLine$0(new ClipContext(this.position().lambda$static$0(0.0, 0.9, 0.0), player.position().lambda$static$0(0.0, 0.9, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)this));
                if (hit.getType() != HitResult.Type.BLOCK || hit.getLocation().lengthSqr(this.position()) > 3.0) {
                    this.waitingDoor = null;
                    this.doorWait = 0;
                    return false;
                }
                state = this.level().getBlockState(hit.getBlockPos());
                Block block = state.getMenuProvider();
                if (!(block instanceof DoorBlock)) break block8;
                door = (DoorBlock)block;
                if (!((Boolean)state.makeNeighbourValues((Property)DoorBlock.OPEN)).booleanValue()) break block9;
            }
            this.waitingDoor = null;
            this.doorWait = 0;
            return false;
        }
        BlockPos blockPos = bottom = state.makeNeighbourValues((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? hit.getBlockPos().below() : hit.getBlockPos();
        if (!bottom.equals((Object)this.waitingDoor)) {
            this.waitingDoor = bottom;
            this.doorWait = 0;
        }
        if (++this.doorWait < 30) {
            return true;
        }
        ArrayList<WorldEditJournal.Change> changes = new ArrayList<WorldEditJournal.Change>();
        for (int i = 0; i < 2; ++i) {
            BlockPos pos = bottom.north(i);
            BlockState part = this.level().getBlockState(pos);
            if (!(part.getMenuProvider() instanceof DoorBlock)) continue;
            changes.add(new WorldEditJournal.Change(pos, (BlockState)part.lambda$codec$0((Property)DoorBlock.OPEN, (Comparable)Boolean.valueOf(true)), false));
        }
        if (WorldEditJournal.get((ServerLevel)this.level()).batch(player, changes, 240) > 0) {
            HorrorNetwork.worldSound(player, door.isWoodenDoor().doorOpen(), Vec3.lambda$static$0((Vec3i)bottom), 1.0f, 1.0f);
            this.navigation.invalidate();
        }
        this.waitingDoor = null;
        this.doorWait = 0;
        return false;
    }

    public void finish(ServerPlayer player) {
        if (player != null && player.connection != null && this.sourceId > 0) {
            HorrorNetwork.send(player, new HorrorMessage(1, this.sourceId, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f));
        }
        this.discard();
    }

    private void chaseState(ServerPlayer player) {
        HorrorNetwork.send(player, new HorrorMessage(17, this.sourceId, 1, this.getX(), this.getY(), this.getZ(), 0.0f, 1.0f, Math.max(1, this.lifetime), 0L, 1.0f));
    }
}

