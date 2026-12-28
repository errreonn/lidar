package com.lidarhorror;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import java.lang.invoke.MethodHandles;

@Mod(LidarHorror.MOD_ID)
public final class LidarHorror {
    public static final String MOD_ID = "lidar";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    public static final RegistryObject<Item> SCANNER = ITEMS.register("scanner", ScannerItem::new);

    public LidarHorror(FMLJavaModLoadingContext context) {
        ITEMS.register(context.getModBusGroup());
        context.getModBusGroup().register(MethodHandles.lookup(), this);
        BusGroup.DEFAULT.register(MethodHandles.lookup(), new LidarCommands());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            new ClientHooks(context.getModBusGroup());
        }
    }

    @SubscribeEvent
    public void addCreativeItem(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SCANNER);
        }
    }
}
