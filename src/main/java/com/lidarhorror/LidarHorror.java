package com.lidarhorror;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import com.lidarhorror.menu.ModMenus;
import com.lidarhorror.scanner.UpgradeType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

@Mod(LidarHorror.MOD_ID)
public final class LidarHorror {
    public static final String MOD_ID = "lidar";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    public static final RegistryObject<SoundEvent> SCAN_START = SOUNDS.register("scan_start",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "scan_start")));
    public static final RegistryObject<SoundEvent> SCAN_COMPLETE = SOUNDS.register("scan_complete",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "scan_complete")));
    public static final RegistryObject<SoundEvent> PRESENCE_ALERT = SOUNDS.register("presence_alert",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "presence_alert")));
    public static final RegistryObject<SoundEvent> PRESENCE_NEAR = SOUNDS.register("presence_near",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "presence_near")));
    public static final RegistryObject<SoundEvent> PRESENCE_APPROACH = SOUNDS.register("presence_approach",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "presence_approach")));
    public static final RegistryObject<SoundEvent> SCAN_LOCAL_LOOP = SOUNDS.register("scan_local_loop",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "scan_local_loop")));
    public static final RegistryObject<SoundEvent> SCAN_SWEEP_LOOP = SOUNDS.register("scan_sweep_loop",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "scan_sweep_loop")));
    public static final RegistryObject<SoundEvent> MODE_SWITCH = SOUNDS.register("mode_switch",
        () -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "mode_switch")));
    public static final RegistryObject<Item> SCANNER = ITEMS.register("scanner", ScannerItem::new);
    public static final RegistryObject<Item> BATTERY = ITEMS.register("battery", BatteryItem::new);
    public static final RegistryObject<Item> FULL_SCAN_CARD = ITEMS.register("full_scan_card", FullScanCardItem::new);
    public static final List<RegistryObject<Item>> UPGRADE_CARDS = registerCards();

    private static List<RegistryObject<Item>> registerCards() {
        List<RegistryObject<Item>> cards = new ArrayList<>();
        for (UpgradeType type : UpgradeType.values()) {
            for (int tier = 1; tier <= 3; tier++) {
                UpgradeType cardType = type;
                int cardTier = tier;
                cards.add(ITEMS.register(type.id() + "_card_" + tier,
                    () -> new UpgradeCardItem(cardType, cardTier)));
            }
        }
        return List.copyOf(cards);
    }

    public LidarHorror(FMLJavaModLoadingContext context) {
        ITEMS.register(context.getModBusGroup());
        SOUNDS.register(context.getModBusGroup());
        ModMenus.MENUS.register(context.getModBusGroup());
        LidarNetwork.initialize();
        BuildCreativeModeTabContentsEvent.BUS.addListener(this::addCreativeItem);
        LidarCommands commands = new LidarCommands();
        net.minecraftforge.event.RegisterCommandsEvent.BUS.addListener(commands::register);
        net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent.BUS.addListener(commands::onLogin);
        net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(ScannerRuntime::onLogout);
        net.minecraftforge.event.entity.living.LivingDeathEvent.BUS.addListener(ScannerRecovery::onDeath);
        net.minecraftforge.event.entity.living.LivingDropsEvent.BUS.addListener(ScannerRecovery::onDrops);
        net.minecraftforge.event.entity.player.PlayerEvent.Clone.BUS.addListener(ScannerRecovery::onClone);
        net.minecraftforge.event.TickEvent.PlayerTickEvent.Post.BUS.addListener(ScannerBattery::tick);
        AttackEntityEvent.BUS.addListener((java.util.function.Predicate<AttackEntityEvent>) event -> event.getEntity().getMainHandItem().is(SCANNER.get()));
        PlayerInteractEvent.LeftClickBlock.BUS.addListener((java.util.function.Predicate<PlayerInteractEvent.LeftClickBlock>) event -> event.getItemStack().is(SCANNER.get()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            new ClientHooks(context.getModBusGroup());
        }
    }

    public void addCreativeItem(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SCANNER);
            event.accept(BATTERY);
            UPGRADE_CARDS.forEach(event::accept);
            event.accept(FULL_SCAN_CARD);
        }
    }
}
