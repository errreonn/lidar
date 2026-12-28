/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientGamePacketListener
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder
 *  net.minecraft.world.entity.ai.attributes.Attributes
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.network.NetworkHooks
 */
package com.lidarhorror.story;

import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.story.EndArena;
import java.util.UUID;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class PresenceBossEntity
extends Mob {
    public UUID owner;
    public int ringSource;
    public int beaconSource;
    public int beamSource;
    public int decoyA;
    public int decoyB;
    public int voiceSource;
    public int combatAge;
    public int lastPhase = -1;
    public int teleports;
    public int dives;
    public int phasePasses;
    public int beamShots;
    public int hitsAttempted;
    public int hitsLanded;
    public int waves;
    public int sectors;
    public int decoys;
    public Vec3 waveCenter = Vec3.ZERO;
    public ManifestationForm combatPose = ManifestationForm.FIGURE;
    public Vec3 beamStart = Vec3.ZERO;
    public Vec3 beamEnd = Vec3.ZERO;
    public long lastScan = -100L;
    public Vec3 marked = Vec3.ZERO;
    public boolean struck;

    public PresenceBossEntity(EntityType<? extends PresenceBossEntity> type, Level level) {
        super(type, level);
        this.setNoAi(true);
        this.lambda$move$0(true);
        this.setInvisible(true);
        this.setMaxUpStep(1.1f);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().lambda$create$0(Attributes.MAX_HEALTH, 3000.0).lambda$create$0(Attributes.MOVEMENT_SPEED, 0.25).lambda$create$0(Attributes.ATTACK_DAMAGE, 12.0);
    }

    public void lerpMotion() {
        super.lerpMotion();
        if (!this.level().isClientSide) {
            EndArena.fightTick(this);
        }
    }

    public boolean sendSystemMessage(DamageSource source, float amount) {
        return false;
    }

    public boolean isPickable() {
        return false;
    }

    public boolean shouldBeSaved() {
        return false;
    }

    public boolean canChangeDimensions() {
        return false;
    }

    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket((Entity)this);
    }
}

