/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.EntityType
 *  net.minecraftforge.eventbus.api.IEventBus
 *  net.minecraftforge.fml.ModLoadingContext
 *  net.minecraftforge.fml.common.Mod
 *  net.minecraftforge.fml.config.IConfigSpec
 *  net.minecraftforge.fml.config.ModConfig$Type
 *  net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext
 */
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
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(value="lidar")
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
        bus.addListener(ModItems::addCreativeItems);
        bus.addListener(event -> event.put((EntityType)ModAnomalies.BOSS.get(), PresenceBossEntity.attributes().lambda$create$0()));
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, (IConfigSpec)LidarConfig.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, (IConfigSpec)LidarConfig.CLIENT_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, (IConfigSpec)HorrorConfig.SPEC, "lidar-presence.toml");
    }
}

