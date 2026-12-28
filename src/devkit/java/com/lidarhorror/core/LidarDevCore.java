package com.lidarhorror.core;

import com.lidarhorror.Hooks;
import com.lidarhorror.item.ModItems;
import net.neoforged.fml.common.Mod;

/** Local-only core for testing LiDAR in an integrated single-player world. */
@Mod("lidarcore")
public final class LidarDevCore {
    public LidarDevCore() {
        Hooks.localDev = true;
        HorrorGame.register();
        Hooks.modeScanner = (player, mode) -> {
            if (HorrorGame.lidarEnabled()
                    && (player.getMainHandItem().is(ModItems.SCANNER.get())
                    || player.getOffhandItem().is(ModItems.SCANNER.get()))) {
                Scans.scan(player, mode);
            }
        };
        Hooks.scanner = player -> Hooks.modeScanner.accept(player, 0);
    }
}
