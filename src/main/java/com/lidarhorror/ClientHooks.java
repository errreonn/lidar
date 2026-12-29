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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ClipContext;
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
    private static int scanSignalCooldown;
    private static int scanUpdateCooldown;
    private static List<ScanPoint> scanPoints = List.of();
    private static double scanRange = 48.0;
    private static int scanGridDimension = 1;

    private record ScanPoint(int column, int row, double distance, String label, int color) { }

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
            scanSignalCooldown = 0;
            scanUpdateCooldown = 0;
            scanPoints = List.of();
            return;
        }
        if (!hasBatteryCharge(minecraft, player.getMainHandItem(), player.getOffhandItem())) {
            detected = Component.translatable("hud.lidar.no_battery").getString();
            scanSignalCooldown = 0;
            scanPoints = List.of();
            return;
        }
        if (!SCAN.isDown()) {
            detected = Component.translatable("hud.lidar.ready").getString();
            scanSignalCooldown = 0;
            scanUpdateCooldown = 0;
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
        ItemStack scanner = player.getMainHandItem().is(LidarHorror.SCANNER.get()) ? player.getMainHandItem() : player.getOffhandItem();
        int speed = ScannerStorage.upgradeLevels(scanner, minecraft.level.registryAccess())[UpgradeType.SPEED.ordinal()];
        int pattern = LidarCommands.scanPattern(player);
        if (scanUpdateCooldown-- <= 0) {
            updateScanFrame(minecraft, player, scanner);
            scanUpdateCooldown = Math.max(0, (pattern == 2 ? 1 : 3) - speed);
        }
        HitResult hit = player.pick(scanRange, 0.0f, false);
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

    private static void updateScanFrame(Minecraft minecraft, net.minecraft.client.player.LocalPlayer player, ItemStack scanner) {
        int[] upgrades = ScannerStorage.upgradeLevels(scanner, minecraft.level.registryAccess());
        int size = upgrades[UpgradeType.SIZE.ordinal()];
        int perception = upgrades[UpgradeType.PERCEPTION.ordinal()];
        int memory = upgrades[UpgradeType.MEMORY.ordinal()];
        int pattern = LidarCommands.scanPattern(player);
        int baseDimension = pattern == 0 ? 1 : pattern == 1 ? 3 : 5;
        int dimension = baseDimension + size * 2;
        scanGridDimension = dimension;
        int capacity = baseDimension * baseDimension + memory * 16;
        scanRange = Math.min(96.0, 48.0 + perception * 16.0);
        double halfCone = Math.toRadians((pattern == 0 ? 2.0 : pattern == 1 ? 10.0 : 20.0) + size * 5.0);
        double sweepOffset = pattern == 2
            ? Math.sin((minecraft.level.getGameTime() % 80L) * Math.PI / 40.0) * Math.tan(halfCone) * 0.6
            : 0.0;
        Vec3 origin = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        if (right.lengthSqr() < 1.0e-5) right = new Vec3(1.0, 0.0, 0.0);
        Vec3 up = right.cross(forward).normalize();
        List<ScanPoint> points = new ArrayList<>(Math.min(capacity, dimension * dimension));
        int mode = LidarCommands.scanMode(player);
        int middle = dimension / 2;
        int totalRays = dimension * dimension;
        int sampleCount = Math.min(capacity, totalRays);
        for (int sample = 0; sample < sampleCount; sample++) {
            int linear = sampleCount == 1 ? totalRays / 2 : sample * (totalRays - 1) / (sampleCount - 1);
            int row = linear / dimension;
            int column = linear % dimension;
            double horizontal = (dimension == 1 ? 0.0 : (column - middle) * Math.tan(halfCone) / middle) + sweepOffset;
            double vertical = dimension == 1 ? 0.0 : (middle - row) * Math.tan(halfCone) / middle;
            Vec3 direction = forward.add(right.scale(horizontal)).add(up.scale(vertical)).normalize();
            Vec3 end = origin.add(direction.scale(scanRange));
            HitResult blockResult = minecraft.level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            double blockDistance = blockResult.getType() == HitResult.Type.BLOCK ? Math.sqrt(blockResult.getLocation().distanceToSqr(origin)) : scanRange;
            Entity bestEntity = null;
            double entityDistance = blockDistance;
            if (mode != 0) {
                AABB search = player.getBoundingBox().expandTowards(direction.scale(scanRange)).inflate(0.5);
                for (Entity entity : minecraft.level.getEntities(player, search, candidate -> candidate.isAlive() && candidate.isPickable())) {
                    var intersection = entity.getBoundingBox().inflate(0.15).clip(origin, end);
                    if (intersection.isEmpty()) continue;
                    double distance = Math.sqrt(intersection.get().distanceToSqr(origin));
                    if (distance < entityDistance) {
                        entityDistance = distance;
                        bestEntity = entity;
                    }
                }
            }
            if (bestEntity != null) {
                points.add(new ScanPoint(column, row, entityDistance, bestEntity.getName().getString(), 0xFFFF7777));
            } else if (mode != 1 && blockResult.getType() == HitResult.Type.BLOCK) {
                String name = minecraft.level.getBlockState(((BlockHitResult) blockResult).getBlockPos()).getBlock().getName().getString();
                points.add(new ScanPoint(column, row, blockDistance, name, 0xFF72E6FF));
            }
        }
        scanPoints = List.copyOf(points);
        if (!scanPoints.isEmpty()) detected = scanPoints.get(scanPoints.size() / 2).label();
        else detected = Component.translatable("hud.lidar.no_return").getString();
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
