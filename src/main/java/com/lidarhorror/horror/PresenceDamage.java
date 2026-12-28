/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.Holder
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.resources.Identifier
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageType
 *  net.minecraft.world.entity.Entity
 */
package com.lidarhorror.horror;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

public class PresenceDamage {
    public static final ResourceKey<DamageType> ATTACK = ResourceKey.lambda$create$1((ResourceKey)Registries.DAMAGE_TYPE, (Identifier)Identifier.fromNamespaceAndPath("lidar", "presence_attack"));

    public static DamageSource attack(Entity attacker) {
        return new DamageSource((Holder)attacker.level().registryAccess().allRegistriesLifecycle(Registries.DAMAGE_TYPE).lambda$holderByNameCodec$7(ATTACK), attacker);
    }
}

