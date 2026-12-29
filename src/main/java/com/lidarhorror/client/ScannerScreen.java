package com.lidarhorror.client;

import com.lidarhorror.BatteryItem;
import com.lidarhorror.menu.ScannerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ScannerScreen extends AbstractContainerScreen<ScannerMenu> {
    public ScannerScreen(ScannerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 320, 248);
        this.inventoryLabelY = 150;
        this.titleLabelX = 10;
        this.titleLabelY = 8;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xEE10151C);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 3, 0xFF7D252B);
        graphics.fill(leftPos + 10, topPos + 32, leftPos + 213, topPos + 140, 0xFF1B242D);
        graphics.fill(leftPos + 219, topPos + 32, leftPos + 310, topPos + 140, 0xFF1B242D);
        graphics.fill(leftPos + 10, topPos + 32, leftPos + 213, topPos + 33, 0xFF81313A);
        graphics.fill(leftPos + 219, topPos + 32, leftPos + 310, topPos + 33, 0xFF81313A);
        graphics.text(font, Component.translatable("screen.lidar.cards"), leftPos + 16, topPos + 18, 0xFF72E6FF);
        graphics.text(font, Component.translatable("screen.lidar.battery"), leftPos + 226, topPos + 35, 0xFF72E6FF);
        graphics.text(font, Component.literal("I"), leftPos + 144, topPos + 21, 0xFFB7C7D6);
        graphics.text(font, Component.literal("II"), leftPos + 169, topPos + 21, 0xFFB7C7D6);
        graphics.text(font, Component.literal("III"), leftPos + 194, topPos + 21, 0xFFB7C7D6);
        String[] groups = {"screen.lidar.memory", "screen.lidar.perception", "screen.lidar.speed", "screen.lidar.size"};
        for (int i = 0; i < groups.length; i++) {
            int rowY = topPos + 43 + i * 26;
            graphics.text(font, Component.translatable(groups[i]), leftPos + 16, rowY, 0xFFB8C6D2);
            graphics.text(font, Component.translatable("screen.lidar.card_family_hint." + i), leftPos + 16, rowY + 11, 0xFF74818C);
        }
        graphics.fill(leftPos + 280, topPos + 46, leftPos + 302, topPos + 70, 0xFF263746);
        int charge = menu.batteryCharge();
        String chargeText = charge <= 0 ? "—" : String.format(java.util.Locale.ROOT, "%.1f%%", charge * 100.0 / BatteryItem.CAPACITY);
        graphics.text(font, Component.literal(chargeText), leftPos + 226, topPos + 79, charge <= 0 ? 0xFF9BA7B1 : 0xFF7CFFB2);
        graphics.text(font, Component.translatable("screen.lidar.battery_hint"), leftPos + 226, topPos + 94, 0xFF74818C);
        super.extractRenderState(graphics);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
