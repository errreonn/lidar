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
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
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
    private static final KeyMapping PERCEPTION = new KeyMapping(
        "key.lidar.perception", InputConstants.Type.KEYBOARD, 297, CATEGORY
    );
    private static int perceptionMode;
    private static String detected = "No return";
    private static Boolean serverModeEnabled;
    private static int scanUpdateCooldown;
    private static List<ScanPoint> scanPoints = List.of();
    private static final LinkedHashMap<PointKey, StoredPoint> scanHistory = new LinkedHashMap<>();
    private static double scanRange = 48.0;
    private static int scanGridDimension = 1;
    private static ClientLevel particleLevel;
    private static long lastPointParticleTick = Long.MIN_VALUE;
    private static boolean scanWasDown;
    private static net.minecraft.client.resources.sounds.SimpleSoundInstance scanLoop;
    private static String activeScanLoop = "";

    private record ScanPoint(int column, int row, double distance, String label, int color,
                             double worldX, double worldY, double worldZ) { }
    private record PointKey(int x, int y, int z) { }
    private record StoredPoint(ScanPoint point, long tick) { }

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
        event.register(PERCEPTION);
    }

    public void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("lidarui")
            .executes(ctx -> {
                Minecraft.getInstance().gui.setScreen(new HelpScreen());
                return 1;
            }));
    }

    public void addOverlay(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().addBelow(ForgeLayeredDraw.PRE_SLEEP_STACK, Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scanner_backdrop"),
            ForgeLayeredDraw.CAMERA_OVERLAY, (graphics, delta) -> renderBackdrop(graphics));
        event.getLayeredDraw().add(OVERLAY_ID, (graphics, delta) -> render(graphics));
    }

    private static void renderBackdrop(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level != null && player != null && modeEnabled(minecraft)) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0xFF000000);
        }
    }

    public void tick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (HELP.consumeClick()) minecraft.gui.setScreen(new HelpScreen());
        var player = minecraft.player;
        if (player != null && minecraft.level != null && !minecraft.isPaused() && PERCEPTION.consumeClick()) {
            perceptionMode = (perceptionMode + 1) % 3;
        }
        boolean clearRequested = CLEAR.consumeClick();
        if (clearRequested && player != null
            && hasScannerInHand(player.getMainHandItem(), player.getOffhandItem())) clearScanReturns();
        if (minecraft.level == null || player == null || !modeEnabled(minecraft)) {
            detected = Component.translatable("hud.lidar.inactive").getString();
            scanUpdateCooldown = 0;
            scanPoints = List.of();
            stopScanLoop(minecraft);
            scanWasDown = false;
            return;
        }
        if (!hasScannerInHand(player.getMainHandItem(), player.getOffhandItem())) {
            detected = Component.translatable("hud.lidar.ready").getString();
            scanUpdateCooldown = 0;
            scanHistory.replaceAll((key, stored) -> new StoredPoint(stored.point(), stored.tick() + 1));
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
        int pattern = LidarCommands.scanPattern(player);
        updateScanLoop(minecraft, pattern);
        if (scanUpdateCooldown-- <= 0) {
            LidarNetwork.requestFrame();
            ItemStack scanner = player.getMainHandItem().is(LidarHorror.SCANNER.get())
                ? player.getMainHandItem() : player.getOffhandItem();
            int speed = ScannerStorage.upgradeLevel(scanner, minecraft.level.registryAccess(), UpgradeType.SPEED);
            scanUpdateCooldown = pattern == 2 ? 0 : Math.max(1, 8 - speed * 2) - 1;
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
        if (minecraft.level == null || player == null) return;
        boolean scannerHeld = hasScannerInHand(player.getMainHandItem(), player.getOffhandItem());
        boolean enabled = modeEnabled(minecraft);
        if (!scannerHeld) return;
        boolean charged = scannerHeld && hasBatteryCharge(minecraft, player.getMainHandItem(), player.getOffhandItem());
        String scannerState = !enabled ? "OFF" : !scannerHeld ? "STBY" : !charged ? "NO BATTERY" : SCAN.isDown() ? "SCAN" : "STBY";
        if (enabled && scannerHeld && charged) {
            renderScanPoints(graphics, minecraft);
        }
        renderScannerReadout(graphics, minecraft, scannerState);
    }

    private static void renderStatusBadge(GuiGraphicsExtractor graphics, Minecraft minecraft, String state) {
        int stateX = graphics.guiWidth() - minecraft.font.width(state) - 12;
        graphics.fill(stateX - 4, 8, graphics.guiWidth() - 7, 25, 0xE910151C);
        graphics.fill(stateX - 4, 8, graphics.guiWidth() - 7, 10, 0xFF81313A);
        graphics.text(minecraft.font, Component.literal(state), stateX, 13,
            state.equals("SCAN") ? 0xFFFF7777 : state.equals("OFF") || state.equals("NO BATTERY") ? 0xFFB7C7D6 : 0xFF72E6FF);
    }

    private static void renderScannerReadout(GuiGraphicsExtractor graphics, Minecraft minecraft, String state) {
        int width = graphics.guiWidth();
        int points = scanHistory.size();
        int memoryLimit = pointHistoryLimit(minecraft);
        int cone = switch (LidarCommands.scanPattern(minecraft.player)) {
            case 0 -> 10;
            case 1 -> 50;
            default -> 95;
        };
        ItemStack scanner = minecraft.player.getMainHandItem().is(LidarHorror.SCANNER.get())
            ? minecraft.player.getMainHandItem() : minecraft.player.getOffhandItem();
        cone = Math.min(115, cone + ScannerStorage.upgradeLevel(scanner,
            minecraft.level.registryAccess(), UpgradeType.SIZE) * 5);
        graphics.fill(6, 6, 198, 72, 0xE910151C);
        graphics.fill(6, 6, 198, 9, 0xFF81313A);
        graphics.text(minecraft.font, Component.literal("LiDAR / ОБЗОР"), 9, 11, 0xFF72E6FF);
        graphics.text(minecraft.font, Component.literal("СТАТУС  " + state), 9, 22,
            state.equals("SCAN") ? 0xFFFF7777 : 0xFFD8E1E8);
        graphics.text(minecraft.font, Component.literal("ПАМЯТЬ  " + points + " / " + memoryLimit), 9, 33, 0xFFD8E1E8);
        graphics.fill(9, 44, 191, 46, 0xFF26313A);
        graphics.fill(9, 44, 9 + Math.min(182, points * 182 / memoryLimit), 46, 0xFF57D6E8);
        graphics.text(minecraft.font, Component.literal("КОНУС " + cone + "°  ·  " + (state.equals("SCAN") ? "СКАНИРОВАНИЕ" : "ГОТОВ")), 9, 49, 0xFFB7C7D6);
        graphics.text(minecraft.font, Component.translatable("hud.lidar.perception." + perceptionMode), 9, 60, 0xFF72E6FF);
        renderStatusBadge(graphics, minecraft, state);
        int cx = width / 2;
        int cy = graphics.guiHeight() / 2;
        graphics.fill(cx - 3, cy, cx + 4, cy + 1, 0xFFE6F7FF);
        graphics.fill(cx, cy - 3, cx + 1, cy + 4, 0xFFE6F7FF);
    }

    public static void acceptServerFrame(LidarNetwork.ScanFrame frame) {
        if (frame.request()) return;
        scanGridDimension = Math.max(1, Math.min(15, frame.dimension()));
        scanRange = Math.max(1.0, frame.range() / 100.0);
        List<ScanPoint> points = new ArrayList<>(frame.points().size());
        for (LidarNetwork.ReturnPoint point : frame.points()) {
            points.add(new ScanPoint(point.column(), point.row(), point.distance() / 100.0,
                point.label(), 0xFFFFFFFF,
                frame.originX() + point.x() / 100.0,
                frame.originY() + point.y() / 100.0,
                frame.originZ() + point.z() / 100.0));
        }
        long now = Minecraft.getInstance().level.getGameTime();
        for (ScanPoint point : points) {
            PointKey key = new PointKey((int) Math.round(point.worldX() * 50.0),
                (int) Math.round(point.worldY() * 50.0), (int) Math.round(point.worldZ() * 50.0));
            scanHistory.remove(key);
            scanHistory.put(key, new StoredPoint(point, now));
        }
        scanHistory.values().removeIf(stored -> now - stored.tick() > 600L);
        int memoryLimit = pointHistoryLimit(Minecraft.getInstance());
        while (scanHistory.size() > memoryLimit) scanHistory.remove(scanHistory.keySet().iterator().next());
        scanPoints = scanHistory.values().stream().map(StoredPoint::point).toList();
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
            minecraft.level.addParticle(new DustParticleOptions(0xFFFFFF, 0.02f),
                point.worldX(), point.worldY(), point.worldZ(), 0.0, 0.0, 0.0);
        }
    }

    private static void renderScanPoints(GuiGraphicsExtractor graphics, Minecraft minecraft) {
        if (scanHistory.isEmpty() || minecraft.player == null) return;
        net.minecraft.world.phys.Vec3 eye = minecraft.player.getEyePosition();
        net.minecraft.world.phys.Vec3 forward = minecraft.player.getLookAngle().normalize();
        net.minecraft.world.phys.Vec3 right = forward.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
        if (right.lengthSqr() < 1.0e-5) right = new net.minecraft.world.phys.Vec3(1, 0, 0);
        net.minecraft.world.phys.Vec3 up = right.cross(forward).normalize();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        double focal = Math.min(width, height) * 0.7;
        double scanRadius = Math.min(width, height) * 0.22;
        double scanRadiusSquared = scanRadius * scanRadius;
        double centerX = width * 0.5;
        double centerY = height * 0.5;
        long now = minecraft.level.getGameTime();
        scanHistory.values().removeIf(stored -> now - stored.tick() > 600L);
        for (StoredPoint stored : scanHistory.values()) {
            ScanPoint point = stored.point();
            net.minecraft.world.phys.Vec3 offset = new net.minecraft.world.phys.Vec3(
                point.worldX(), point.worldY(), point.worldZ()).subtract(eye);
            double depth = offset.dot(forward);
            if (depth <= 0.1) continue;
            double sx = width * 0.5 + offset.dot(right) * focal / depth;
            double sy = height * 0.5 - offset.dot(up) * focal / depth;
            double dx = sx - centerX;
            double dy = sy - centerY;
            if (dx * dx + dy * dy > scanRadiusSquared) continue;
            int perception = ScannerStorage.upgradeLevel(
                minecraft.player.getMainHandItem().is(LidarHorror.SCANNER.get())
                    ? minecraft.player.getMainHandItem() : minecraft.player.getOffhandItem(),
                minecraft.level.registryAccess(), UpgradeType.PERCEPTION);
            boolean ore = isOreReturn(minecraft, point);
            int color = perceptionColor(minecraft, point, perception, ore);
            if (perceptionMode == 1) {
                graphics.fill((int) sx - 1, (int) sy - 1, (int) sx + 2, (int) sy + 2, 0x385AC8FF);
            } else if (perceptionMode == 2) {
                graphics.fill((int) sx - 2, (int) sy - 2, (int) sx + 3, (int) sy + 3, 0x5064D7FF);
            }
            graphics.fill((int) sx, (int) sy, (int) sx + 1, (int) sy + 1, color);
        }
        if (perceptionMode == 2) {
            for (int y = (int) (centerY - scanRadius); y < centerY + scanRadius; y += 3) {
                graphics.fill((int) (centerX - scanRadius), y, (int) (centerX + scanRadius), y + 1, 0x180C9AB2);
            }
        }
        int radius = (int) scanRadius;
        for (int degree = 0; degree < 360; degree += 2) {
            double angle = Math.toRadians(degree);
            int x = (int) Math.round(centerX + Math.cos(angle) * radius);
            int y = (int) Math.round(centerY + Math.sin(angle) * radius);
            graphics.fill(x, y, x + 1, y + 1, 0xA060C7DA);
        }
    }

    private static boolean isOreReturn(Minecraft minecraft, ScanPoint point) {
        if (minecraft.level == null || point.label().equals("peaceful") || point.label().equals("dangerous")) return false;
        var pos = net.minecraft.core.BlockPos.containing(point.worldX(), point.worldY(), point.worldZ());
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK
            .getKey(minecraft.level.getBlockState(pos).getBlock()).getPath();
        return path.endsWith("_ore") || path.equals("ancient_debris");
    }

    private static int perceptionColor(Minecraft minecraft, ScanPoint point, int tier, boolean ore) {
        if (tier <= 0) return 0xFFE6F7FF;
        if (point.label().equals("peaceful")) return tier == 1 ? 0xFF45D66B : 0xFF64B5F6;
        if (point.label().equals("dangerous")) return tier == 1 ? 0xFFFFCF38 : 0xFFF56868;
        if (ore) return tier == 1 ? 0xFFD59A4A : 0xFFFFB52E;
        var pos = net.minecraft.core.BlockPos.containing(point.worldX(), point.worldY(), point.worldZ());
        var block = minecraft.level.getBlockState(pos).getBlock();
        if (tier == 1) {
            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (path.contains("water")) return 0xFF4A9DFF;
            if (path.contains("lava")) return 0xFFFF7A32;
            return 0xFFB7C7D6;
        }
        int hash = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).hashCode();
        return 0xFF000000 | 0x606060 | ((hash & 0x7F7F7F) << 0);
    }

    private static int pointHistoryLimit(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) return 4096;
        ItemStack scanner = minecraft.player.getMainHandItem().is(LidarHorror.SCANNER.get())
            ? minecraft.player.getMainHandItem() : minecraft.player.getOffhandItem();
        int memory = ScannerStorage.upgradeLevel(scanner, minecraft.level.registryAccess(), UpgradeType.MEMORY);
        return Math.min(16384, 4096 + memory * 4096);
    }

    private static boolean hasBatteryCharge(Minecraft minecraft, ItemStack main, ItemStack offhand) {
        ItemStack scanner = main.is(LidarHorror.SCANNER.get()) ? main : offhand;
        return minecraft.level != null && ScannerStorage.batteryCharge(scanner, minecraft.level.registryAccess()) > 0;
    }

    public static void clearScanReturns() {
        scanHistory.clear();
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
