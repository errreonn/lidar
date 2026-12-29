package com.lidarhorror;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import com.lidarhorror.client.ScannerScreen;
import com.lidarhorror.menu.ModMenus;

public final class ClientHooks {
    private static final String MODE_OBJECTIVE = "lidar_mode";
    private static final Identifier OVERLAY_ID = Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scanner_status");
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "main")
    );
    private static final KeyMapping SCAN = new KeyMapping(
        "key.lidar.scan", InputConstants.Type.KEYBOARD, 82, CATEGORY
    );
    private static final KeyMapping HELP = new KeyMapping(
        "key.lidar.help", InputConstants.Type.KEYBOARD, 72, CATEGORY
    );
    private static String detected = "No return";
    private static int scanSignalCooldown;

    public ClientHooks(BusGroup modBusGroup) {
        RegisterKeyMappingsEvent.BUS.addListener(this::registerKeys);
        RegisterClientCommandsEvent.BUS.addListener(this::registerClientCommands);
        AddGuiOverlayLayersEvent.BUS.addListener(this::addOverlay);
        TickEvent.ClientTickEvent.Post.BUS.addListener(this::tick);
        RegisterEvent.getBus(modBusGroup).addListener(event -> {
            if (event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) {
                net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<com.lidarhorror.menu.ScannerMenu, ScannerScreen> screenFactory = ScannerScreen::new;
                event.register(ClientRegistries.MENU_SCREEN, ModMenus.SCANNER_ID, () -> screenFactory);
            }
        });
    }

    public void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SCAN);
        event.register(HELP);
    }

    public void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("lidarui")
            .executes(ctx -> {
                Minecraft.getInstance().gui.setScreen(new HelpScreen());
                return 1;
            }));
    }

    public void addOverlay(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(OVERLAY_ID, (graphics, delta) -> render(graphics));
    }

    public void tick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (HELP.consumeClick()) minecraft.gui.setScreen(new HelpScreen());
        var player = minecraft.player;
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)) {
            detected = Component.translatable("hud.lidar.inactive").getString();
            scanSignalCooldown = 0;
            return;
        }
        if (!hasBatteryCharge(minecraft, player.getMainHandItem(), player.getOffhandItem())) {
            detected = Component.translatable("hud.lidar.no_battery").getString();
            scanSignalCooldown = 0;
            return;
        }
        if (!SCAN.isDown()) {
            detected = Component.translatable("hud.lidar.ready").getString();
            scanSignalCooldown = 0;
            return;
        }
        if (scanSignalCooldown <= 0 && minecraft.gameMode != null) {
            InteractionHand scanHand = player.getMainHandItem().is(LidarHorror.SCANNER.get())
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            minecraft.gameMode.useItem(player, scanHand);
            scanSignalCooldown = 20;
        } else {
            scanSignalCooldown--;
        }
        HitResult hit = player.pick(48.0, 0.0f, false);
        int scanMode = LidarCommands.scanMode(player);
        if (scanMode != 1 && hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult blockHit) {
            detected = minecraft.level.getBlockState(blockHit.getBlockPos()).getBlock().getName().getString();
        } else if (scanMode != 0 && hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult entityHit) {
            detected = entityHit.getEntity().getName().getString();
        } else if (scanMode == 0) {
            detected = Component.translatable("hud.lidar.no_block").getString();
        } else if (scanMode == 1) {
            detected = Component.translatable("hud.lidar.no_entity").getString();
        } else {
            detected = Component.translatable("hud.lidar.no_return").getString();
        }
    }

    private static boolean hasScannerInHand(ItemStack main, ItemStack offhand) {
        return main.is(LidarHorror.SCANNER.get()) || offhand.is(LidarHorror.SCANNER.get());
    }

    private static boolean modeEnabled(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) return false;
        if (!LidarBuild.DEVKIT && !LidarCommands.isAuthorized(minecraft.player)) return false;
        Objective objective = minecraft.level.getScoreboard().getObjective(MODE_OBJECTIVE);
        if (objective == null) return false;
        ReadOnlyScoreInfo score = minecraft.level.getScoreboard().getPlayerScoreInfo(minecraft.player, objective);
        return score != null && score.value() != 0;
    }

    private static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)
            || !hasBatteryCharge(minecraft, player.getMainHandItem(), player.getOffhandItem())) return;
        int x = graphics.guiWidth() / 2 + 12;
        int y = graphics.guiHeight() / 2 + 10;
        graphics.text(minecraft.font, Component.translatable("hud.lidar.title"), x, y, 0xFF72E6FF);
        graphics.text(minecraft.font, Component.literal(detected), x, y + 10, 0xFFE6F7FF);
        String mode = switch (LidarCommands.scanMode(player)) {
            case 0 -> "blocks";
            case 1 -> "entities";
            default -> "all";
        };
        graphics.text(minecraft.font, Component.translatable("hud.lidar.mode", Component.translatable("hud.lidar.mode." + mode)), x, y + 20, 0xFFB7C7D6);
        ItemStack scanner = player.getMainHandItem().is(LidarHorror.SCANNER.get()) ? player.getMainHandItem() : player.getOffhandItem();
        int charge = ScannerStorage.batteryCharge(scanner, minecraft.level.registryAccess());
        graphics.text(minecraft.font, Component.translatable("hud.lidar.battery", String.format(java.util.Locale.ROOT, "%.1f%%", charge * 100.0 / BatteryItem.CAPACITY)), x, y + 30, 0xFF7CFFB2);
    }

    private static boolean hasBatteryCharge(Minecraft minecraft, ItemStack main, ItemStack offhand) {
        ItemStack scanner = main.is(LidarHorror.SCANNER.get()) ? main : offhand;
        return minecraft.level != null && ScannerStorage.batteryCharge(scanner, minecraft.level.registryAccess()) > 0;
    }

    private static final class HelpScreen extends Screen {
        private HelpScreen() {
            super(Component.translatable("screen.lidar.help.title"));
        }

        @Override
        protected void init() {
            int width = 150;
            int left = (this.width - width) / 2;
            int top = (this.height - 20) / 2 + 64;
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(
                Component.translatable("gui.back"), button -> onClose())
                .bounds(left, top, width, 20).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics) {
            int center = this.width / 2;
            int top = Math.max(24, (this.height - 130) / 2);
            graphics.fill(0, 0, this.width, this.height, 0xB8000000);
            graphics.fill(center - 150, top - 12, center + 150, top + 132, 0xE817202A);
            graphics.text(this.font, Component.translatable("screen.lidar.help.title"), center - 140, top, 0xFF72E6FF);
            String[] lines = {"screen.lidar.help.hold", "screen.lidar.help.enable", "screen.lidar.help.scan", "screen.lidar.help.modes", "screen.lidar.help.server", "screen.lidar.help.close"};
            for (int i = 0; i < lines.length; i++) {
                graphics.text(this.font, Component.translatable(lines[i]), center - 140, top + 22 + i * 15, 0xFFE6F7FF);
            }
            super.extractRenderState(graphics);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
