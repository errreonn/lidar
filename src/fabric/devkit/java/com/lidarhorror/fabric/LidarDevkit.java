package com.lidarhorror.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class LidarDevkit implements ModInitializer {
    @Override
    public void onInitialize() {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            CoreHooks.enabled = true;
            CoreHooks.localDev = true;
            LoggerFactory.getLogger("lidar-devkit").info("Local LiDAR devkit enabled");
        }
    }
}
