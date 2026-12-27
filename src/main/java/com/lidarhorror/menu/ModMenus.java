package com.lidarhorror.menu;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenus {
   public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "lidar");
   public static final RegistryObject<MenuType<ScannerMenu>> SCANNER = MENUS.register("scanner", () -> IForgeMenuType.create(ScannerMenu::new));
}
