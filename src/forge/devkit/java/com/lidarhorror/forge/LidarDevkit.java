package com.lidarhorror.devkit;

import com.lidarhorror.forge.CoreHooks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.LoggerFactory;

@Mod("lidardevkit")
public final class LidarDevkit {
    public LidarDevkit() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CoreHooks.enabled = true;
            CoreHooks.localDev = true;
            LoggerFactory.getLogger("lidar-devkit").info("Local LiDAR devkit enabled");
        }
    }
}
