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
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;

import java.lang.invoke.MethodHandles;

public final class ClientHooks {
    private static final String MODE_OBJECTIVE = "lidar_mode";
    private static final Identifier OVERLAY_ID = Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scanner_status");
    private static final KeyMapping SCAN = new KeyMapping(
        "key.lidar.scan", InputConstants.Type.KEYBOARD, 82,
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "main"))
    );
    private static String detected = "No return";

    public ClientHooks(BusGroup modBus) {
        modBus.register(MethodHandles.lookup(), this);
        BusGroup.DEFAULT.register(MethodHandles.lookup(), this);
    }

    @SubscribeEvent
    public void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SCAN);
    }

    @SubscribeEvent
    public void addOverlay(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(OVERLAY_ID, (graphics, delta) -> render(graphics));
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)) {
            detected = "Scanner idle";
            return;
        }
        if (!SCAN.isDown()) {
            detected = "Hold R to scan";
            return;
        }
        HitResult hit = player.pick(48.0, 0.0f, false);
        if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult blockHit) {
            detected = minecraft.level.getBlockState(blockHit.getBlockPos()).getBlock().getName().getString();
        } else if (hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult entityHit) {
            detected = entityHit.getEntity().getName().getString();
        } else {
            detected = "No return";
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
        return score == null || score.value() != 0;
    }

    private static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level == null || player == null || !hasScannerInHand(player.getMainHandItem(), player.getOffhandItem()) || !modeEnabled(minecraft)) return;
        int x = graphics.guiWidth() / 2 + 12;
        int y = graphics.guiHeight() / 2 + 10;
        graphics.text(minecraft.font, Component.literal("LiDAR"), x, y, 0xFF72E6FF);
        graphics.text(minecraft.font, Component.literal(detected), x, y + 10, 0xFFE6F7FF);
    }
}
