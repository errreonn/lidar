package com.lidarhorror.horror;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

public class PresenceDamage {
   public static final ResourceKey<DamageType> ATTACK = ResourceKey.m_135785_(Registries.f_268580_, new ResourceLocation("lidar", "presence_attack"));

   public static DamageSource attack(Entity attacker) {
      return new DamageSource(attacker.m_9236_().m_9598_().m_175515_(Registries.f_268580_).m_246971_(ATTACK), attacker);
   }
}
