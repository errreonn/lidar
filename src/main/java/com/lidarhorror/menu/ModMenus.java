package com.lidarhorror.menu;

import com.lidarhorror.LidarHorror;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final Identifier SCANNER_ID = Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scanner");
    public static final ResourceKey<MenuType<?>> SCANNER_KEY = ResourceKey.create(Registries.MENU, SCANNER_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, LidarHorror.MOD_ID);
    public static final RegistryObject<MenuType<ScannerMenu>> SCANNER = MENUS.register("scanner",
        () -> IForgeMenuType.create((id, inventory, data) -> new ScannerMenu(id, inventory)));

    private ModMenus() { }
}
