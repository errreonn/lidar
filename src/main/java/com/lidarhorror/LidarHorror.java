package com.lidarhorror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.horror.ModAnomalies;
import com.lidarhorror.horror.ReturnedBlockLoot;
import com.lidarhorror.item.ModItems;
import com.lidarhorror.menu.ModMenus;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.sound.ModSounds;
import com.lidarhorror.story.PresenceBossEntity;
import com.lidarhorror.world.ModGhostBlocks;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("lidar")
public class LidarHorror {
   public static final String MOD_ID = "lidar";

   public LidarHorror() {
      IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
      ModGhostBlocks.initialize();
      ModItems.ITEMS.register(bus);
      ModItems.TABS.register(bus);
      ModSounds.SOUNDS.register(bus);
      ModMenus.MENUS.register(bus);
      ModAnomalies.ENTITIES.register(bus);
      ModAnomalies.BLOCKS.register(bus);
      ReturnedBlockLoot.REGISTRY.register(bus);
      HorrorNetwork.register();
      com.lidarhorror.link.LinkNetwork.register();
      bus.addListener(ModItems::addCreativeItems);
      bus.addListener((net.minecraftforge.event.entity.EntityAttributeCreationEvent event) -> event.put(ModAnomalies.BOSS.get(), PresenceBossEntity.attributes().build()));
      ModLoadingContext.get().registerConfig(Type.SERVER, LidarConfig.SERVER_SPEC);
      ModLoadingContext.get().registerConfig(Type.CLIENT, LidarConfig.CLIENT_SPEC);
      ModLoadingContext.get().registerConfig(Type.SERVER, HorrorConfig.SPEC, "lidar-presence.toml");
   }
}
