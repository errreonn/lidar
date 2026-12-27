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
      () -> Builder.of(AnomalyEntity::new, MobCategory.MISC)
         .sized(0.92F, 4.65F)
         .clientTrackingRange(6)
         .updateInterval(2)
         .noSave()
         .fireImmune()
         .build("lidar:entity")
   );
   public static final RegistryObject<EntityType<PresenceBossEntity>> BOSS = ENTITIES.register(
      "presence_boss",
      () -> Builder.of(PresenceBossEntity::new, MobCategory.MISC)
         .sized(1.12F, 4.65F)
         .clientTrackingRange(6)
         .updateInterval(2)
         .noSave()
         .fireImmune()
         .build("lidar:presence_boss")
   );
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "lidar");
   public static final RegistryObject<Block> RESIDUE = BLOCKS.register("residue", () -> new GhostBlock(GhostMaterial.BRITTLE, 0.35F));
}
