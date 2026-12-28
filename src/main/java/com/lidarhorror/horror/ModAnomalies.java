/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.EntityType$Builder
 *  net.minecraft.world.entity.MobCategory
 *  net.minecraft.world.level.block.Block
 *  net.minecraftforge.registries.DeferredRegister
 *  net.minecraftforge.registries.ForgeRegistries
 *  net.minecraftforge.registries.IForgeRegistry
 *  net.minecraftforge.registries.RegistryObject
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.AnomalyEntity;
import com.lidarhorror.story.PresenceBossEntity;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.GhostMaterial;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModAnomalies {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ENTITY_TYPES, (String)"lidar");
    public static final RegistryObject<EntityType<AnomalyEntity>> ENTITY = ENTITIES.register("entity", () -> EntityType.Builder.lambda$createNothing$0(AnomalyEntity::new, (MobCategory)MobCategory.MISC).lambda$createNothing$0(0.92f, 4.65f).lambda$createNothing$0(6).updateInterval(2).updateInterval().fireImmune().lambda$createNothing$0("lidar:entity"));
    public static final RegistryObject<EntityType<PresenceBossEntity>> BOSS = ENTITIES.register("presence_boss", () -> EntityType.Builder.lambda$createNothing$0(PresenceBossEntity::new, (MobCategory)MobCategory.MISC).lambda$createNothing$0(1.12f, 4.65f).lambda$createNothing$0(6).updateInterval(2).updateInterval().fireImmune().lambda$createNothing$0("lidar:presence_boss"));
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"lidar");
    public static final RegistryObject<Block> RESIDUE = BLOCKS.register("residue", () -> new GhostBlock(GhostMaterial.BRITTLE, 0.35f));
}

