package com.lidarhorror.horror;

import com.lidarhorror.story.PresenceBossEntity;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.GhostMaterial;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModAnomalies {
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "lidar");
   public static final RegistryObject<EntityType<AnomalyEntity>> ENTITY = ENTITIES.register(
      "entity",
      () -> Builder.m_20704_(AnomalyEntity::new, MobCategory.MISC)
         .m_20699_(0.92F, 4.65F)
         .m_20702_(6)
         .m_20717_(2)
         .m_20716_()
         .m_20719_()
         .m_20712_("lidar:entity")
   );
   public static final RegistryObject<EntityType<PresenceBossEntity>> BOSS = ENTITIES.register(
      "presence_boss",
      () -> Builder.m_20704_(PresenceBossEntity::new, MobCategory.MISC)
         .m_20699_(1.12F, 4.65F)
         .m_20702_(6)
         .m_20717_(2)
         .m_20716_()
         .m_20719_()
         .m_20712_("lidar:presence_boss")
   );
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "lidar");
   public static final RegistryObject<Block> RESIDUE = BLOCKS.register("residue", () -> new GhostBlock(GhostMaterial.BRITTLE, 0.35F));
}
