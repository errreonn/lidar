package com.lidarhorror;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

public final class ClientHooks {
    private static final String MODE_OBJECTIVE = "lidar_mode";
    private static final Identifier OVERLAY_ID = Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scanner_status");
    private static final KeyMapping SCAN = new KeyMapping(
        "key.lidar.scan", InputConstants.Type.KEYBOARD, 82,
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "main"))
    );
    private static String detected = "No return";

    public ClientHooks() {
        RegisterKeyMappingsEvent.BUS.addListener(this::registerKeys);
        AddGuiOverlayLayersEvent.BUS.addListener(this::addOverlay);
        TickEvent.ClientTickEvent.Post.BUS.addListener(this::tick);
    }

    public void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SCAN);
    }

    public void addOverlay(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(OVERLAY_ID, (graphics, delta) -> render(graphics));
    }

    public void tick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)) {
            detected = Component.translatable("hud.lidar.inactive").getString();
            return;
        }
        if (!SCAN.isDown()) {
            detected = Component.translatable("hud.lidar.ready").getString();
            return;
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
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)) return;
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
    }
}
