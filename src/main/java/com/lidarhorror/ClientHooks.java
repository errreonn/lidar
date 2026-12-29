package com.lidarhorror;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import com.lidarhorror.scanner.UpgradeType;
import java.util.ArrayList;
import java.util.List;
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
    private static final KeyMapping CLEAR = new KeyMapping(
        "key.lidar.clear", InputConstants.Type.KEYBOARD, 67, CATEGORY
    );
    private static String detected = "No return";
    private static Boolean serverModeEnabled;
    private static int scanUpdateCooldown;
    private static List<ScanPoint> scanPoints = List.of();
    private static double scanRange = 48.0;
    private static int scanGridDimension = 1;
    private static ClientLevel particleLevel;
    private static long lastPointParticleTick = Long.MIN_VALUE;
    private static boolean scanWasDown;
    private static net.minecraft.client.resources.sounds.SimpleSoundInstance scanLoop;
    private static String activeScanLoop = "";

    private record ScanPoint(int column, int row, double distance, String label, int color,
                             double worldX, double worldY, double worldZ) { }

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
        event.register(CLEAR);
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
        boolean clearRequested = CLEAR.consumeClick();
        if (clearRequested && player != null
            && hasScannerInHand(player.getMainHandItem(), player.getOffhandItem())) clearScanReturns();
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)) {
            detected = Component.translatable("hud.lidar.inactive").getString();
            scanUpdateCooldown = 0;
            scanPoints = List.of();
            stopScanLoop(minecraft);
            scanWasDown = false;
            return;
        }
        if (!hasBatteryCharge(minecraft, player.getMainHandItem(), player.getOffhandItem())) {
            detected = Component.translatable("hud.lidar.no_battery").getString();
            scanUpdateCooldown = 0;
            scanPoints = List.of();
            stopScanLoop(minecraft);
            scanWasDown = false;
            return;
        }
        if (!SCAN.isDown()) {
            detected = Component.translatable("hud.lidar.ready").getString();
            scanUpdateCooldown = 0;
            stopScanLoop(minecraft);
            if (scanWasDown) minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(LidarHorror.SCAN_COMPLETE.get()), 1.0f, 0.8f));
            scanWasDown = false;
            return;
        }
        if (!scanWasDown) minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(LidarHorror.SCAN_START.get()), 1.0f, 0.8f));
        scanWasDown = true;
        updateScanLoop(minecraft, LidarCommands.scanPattern(player));
        if (scanUpdateCooldown-- <= 0) {
            LidarNetwork.requestFrame();
            ItemStack scanner = player.getMainHandItem().is(LidarHorror.SCANNER.get())
                ? player.getMainHandItem() : player.getOffhandItem();
            int speed = ScannerStorage.upgradeLevel(scanner, minecraft.level.registryAccess(), UpgradeType.SPEED);
            scanUpdateCooldown = Math.max(1, 8 - speed * 2) - 1;
        }
    }

    private static boolean hasScannerInHand(ItemStack main, ItemStack offhand) {
        return main.is(LidarHorror.SCANNER.get()) || offhand.is(LidarHorror.SCANNER.get());
    }

    private static void updateScanLoop(Minecraft minecraft, int pattern) {
        String sound = pattern == 2 ? "scan_sweep_loop" : "scan_local_loop";
        if (sound.equals(activeScanLoop) && scanLoop != null && minecraft.getSoundManager().isActive(scanLoop)) return;
        stopScanLoop(minecraft);
        var id = Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, sound);
        scanLoop = new net.minecraft.client.resources.sounds.SimpleSoundInstance(id,
            net.minecraft.sounds.SoundSource.PLAYERS, 0.14f, 1.0f,
            net.minecraft.util.RandomSource.create(), true, 0,
            net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
            0.0, 0.0, 0.0, true);
        activeScanLoop = sound;
        minecraft.getSoundManager().play(scanLoop);
    }

    private static void stopScanLoop(Minecraft minecraft) {
        if (scanLoop != null) minecraft.getSoundManager().stop(scanLoop);
        scanLoop = null;
        activeScanLoop = "";
    }

    public static void updateModeState(boolean enabled) {
        serverModeEnabled = enabled;
    }

    private static boolean modeEnabled(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) return false;
        if (serverModeEnabled != null) return serverModeEnabled;
        if (!LidarBuild.DEVKIT && !LidarCommands.isAuthorized(minecraft.player)) return false;
        Objective objective = minecraft.level.getScoreboard().getObjective(MODE_OBJECTIVE);
        if (objective == null) return false;
        ReadOnlyScoreInfo score = minecraft.level.getScoreboard().getPlayerScoreInfo(minecraft.player, objective);
        return score != null && score.value() != 0;
    }

    private static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem())) return;
        boolean enabled = modeEnabled(minecraft);
        boolean charged = hasBatteryCharge(minecraft, player.getMainHandItem(), player.getOffhandItem());
        String scannerState = !enabled ? "OFF" : !charged ? "NO BATTERY" : SCAN.isDown() ? "SCAN" : "STBY";
        int stateX = graphics.guiWidth() - minecraft.font.width(scannerState) - 12;
        graphics.fill(stateX - 4, 8, graphics.guiWidth() - 7, 24, 0xA910151C);
        graphics.fill(stateX - 4, 8, graphics.guiWidth() - 7, 9, 0xFF81313A);
        graphics.text(minecraft.font, Component.literal(scannerState), stateX, 12, scannerState.equals("SCAN") ? 0xFFFF7777 : 0xFFB7C7D6);
        if (!enabled || !charged) return;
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
        renderScanPoints(graphics, minecraft, x, y + 43);
    }

    public static void acceptServerFrame(LidarNetwork.ScanFrame frame) {
        if (frame.request()) return;
        scanGridDimension = Math.max(1, Math.min(15, frame.dimension()));
        scanRange = Math.max(1.0, frame.range() / 10.0);
        List<ScanPoint> points = new ArrayList<>(frame.points().size());
        for (LidarNetwork.ReturnPoint point : frame.points()) {
            points.add(new ScanPoint(point.column(), point.row(), point.distance() / 10.0,
                point.label(), point.kind() == 1 ? 0xFFFF7777 : 0xFF72E6FF,
                frame.originX() + point.x() / 10.0,
                frame.originY() + point.y() / 10.0,
                frame.originZ() + point.z() / 10.0));
        }
        scanPoints = List.copyOf(points);
        detected = scanPoints.isEmpty()
            ? Component.translatable("hud.lidar.no_return").getString()
            : scanPoints.get(scanPoints.size() / 2).label();
        renderWorldReturns(points);
    }

    private static void renderWorldReturns(List<ScanPoint> points) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || points.isEmpty()) return;
        if (particleLevel != minecraft.level) {
            particleLevel = minecraft.level;
            lastPointParticleTick = Long.MIN_VALUE;
        }
        long now = minecraft.level.getGameTime();
        if (lastPointParticleTick != Long.MIN_VALUE && now - lastPointParticleTick < 4) return;
        lastPointParticleTick = now;
        int stride = Math.max(1, (points.size() + 23) / 24);
        for (int i = 0; i < points.size(); i += stride) {
            ScanPoint point = points.get(i);
            int rgb = point.color() == 0xFFFF7777 ? 0xE33C42 : 0x5DD9EE;
            minecraft.level.addParticle(new DustParticleOptions(rgb, 0.25f),
                point.worldX(), point.worldY(), point.worldZ(), 0.0, 0.0, 0.0);
        }
    }

    private static void renderScanPoints(GuiGraphicsExtractor graphics, Minecraft minecraft, int x, int y) {
        if (scanPoints.isEmpty()) return;
        int panelWidth = 72;
        int panelHeight = 48;
        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xB9000000);
        graphics.fill(x, y, x + panelWidth, y + 1, 0xFF8A2227);
        graphics.fill(x, y + panelHeight - 1, x + panelWidth, y + panelHeight, 0xFF8A2227);
        graphics.fill(x, y, x + 1, y + panelHeight, 0xFF8A2227);
        graphics.fill(x + panelWidth - 1, y, x + panelWidth, y + panelHeight, 0xFF8A2227);
        graphics.text(minecraft.font, Component.translatable("hud.lidar.points", scanPoints.size()), x + 4, y + 3, 0xFFD8D1C9);
        for (ScanPoint point : scanPoints) {
            double columnProgress = scanGridDimension <= 1 ? 0.5 : (double) point.column() / (scanGridDimension - 1);
            double rowProgress = scanGridDimension <= 1 ? 0.0 : (double) point.row() / (scanGridDimension - 1);
            int px = x + 7 + (int) Math.round((panelWidth - 14.0) * columnProgress);
            int py = y + 15 + (int) Math.round((panelHeight - 19.0) * (0.65 * rowProgress + 0.35 * Math.min(1.0, point.distance() / scanRange)));
            graphics.fill(px, py, px + 2, py + 2, point.color());
        }
    }

    private static boolean hasBatteryCharge(Minecraft minecraft, ItemStack main, ItemStack offhand) {
        ItemStack scanner = main.is(LidarHorror.SCANNER.get()) ? main : offhand;
        return minecraft.level != null && ScannerStorage.batteryCharge(scanner, minecraft.level.registryAccess()) > 0;
    }

    public static void clearScanReturns() {
        scanPoints = List.of();
        detected = Component.translatable("hud.lidar.no_return").getString();
        scanUpdateCooldown = 0;
    }

    public static void playPresenceAlert(int cue) {
        var sound = switch (cue) {
            case 3 -> LidarHorror.PRESENCE_APPROACH.get();
            case 2 -> LidarHorror.PRESENCE_NEAR.get();
            default -> LidarHorror.PRESENCE_ALERT.get();
        };
        Minecraft.getInstance().getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.core.Holder.direct(sound), 0.85f, 0.9f));
    }

    public static void playModeSwitchCue() {
        Minecraft.getInstance().getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.core.Holder.direct(LidarHorror.MODE_SWITCH.get()), 1.0f, 0.4f));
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
