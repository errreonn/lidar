package com.lidarhorror.client;

import com.lidarhorror.BatteryItem;
import com.lidarhorror.menu.ScannerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ScannerScreen extends AbstractContainerScreen<ScannerMenu> {
    public ScannerScreen(ScannerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 222);
        this.inventoryLabelY = 118;
        this.titleLabelX = 8;
        this.titleLabelY = 7;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xEE111923);
        graphics.fill(leftPos + 5, topPos + 22, leftPos + imageWidth - 5, topPos + 110, 0xFF1D2B39);
        graphics.fill(leftPos + 137, topPos + 42, leftPos + 173, topPos + 78, 0xFF263746);
        graphics.text(font, Component.translatable("screen.lidar.cards"), leftPos + 8, topPos + 24, 0xFF72E6FF);
        graphics.text(font, Component.translatable("screen.lidar.battery"), leftPos + 137, topPos + 30, 0xFF72E6FF);
        int charge = menu.batteryCharge();
        String chargeText = charge <= 0 ? "—" : String.format(java.util.Locale.ROOT, "%.1f%%", charge * 100.0 / BatteryItem.CAPACITY);
        graphics.text(font, Component.literal(chargeText), leftPos + 137, topPos + 82, charge <= 0 ? 0xFF9BA7B1 : 0xFF7CFFB2);
        super.extractRenderState(graphics);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
