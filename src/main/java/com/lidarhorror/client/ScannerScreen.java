package com.lidarhorror.client;

import com.lidarhorror.BatteryItem;
import com.lidarhorror.ClientHooks;
import com.lidarhorror.menu.ScannerMenu;
import net.minecraft.client.gui.components.Button;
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
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("menu.lidar.reset"), button -> ClientHooks.clearScanReturns())
            .bounds(leftPos + 225, topPos + 7, 82, 18)
            .build());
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
        String[] groups = {"screen.lidar.memory", "screen.lidar.perception", "screen.lidar.speed"};
        for (int i = 0; i < groups.length; i++) {
            int rowY = topPos + 43 + i * 26;
            graphics.text(font, Component.translatable(groups[i]), leftPos + 16, rowY, 0xFFB8C6D2);
            graphics.text(font, Component.translatable("screen.lidar.card_family_hint." + i), leftPos + 16, rowY + 11, 0xFF74818C);
        }
        int[] familyColors = {0xFF18C7E0, 0xFF4F86F7, 0xFF57CF6A};
        for (int row = 0; row < 3; row++) {
            for (int tier = 0; tier < 3; tier++) {
                int slotX = leftPos + 136 + tier * 26;
                int slotY = topPos + 41 + row * 26;
                graphics.fill(slotX, slotY, slotX + 18, slotY + 18, familyColors[row]);
                graphics.fill(slotX + 2, slotY + 2, slotX + 16, slotY + 16, 0xFF171D24);
            }
        }
        graphics.text(font, Component.translatable("screen.lidar.full_scan"), leftPos + 16, topPos + 121, 0xFFD59A4A);
        graphics.text(font, Component.translatable("screen.lidar.full_scan_hint"), leftPos + 16, topPos + 133, 0xFF74818C);
        graphics.fill(leftPos + 136, topPos + 119, leftPos + 155, topPos + 138, 0xFFD59A4A);
        graphics.fill(leftPos + 138, topPos + 121, leftPos + 153, topPos + 136, 0xFF171D24);
        graphics.fill(leftPos + 253, topPos + 46, leftPos + 275, topPos + 70, 0xFF263746);
        graphics.fill(leftPos + 254, topPos + 47, leftPos + 272, topPos + 65, 0xFF8A343B);
        graphics.fill(leftPos + 255, topPos + 48, leftPos + 271, topPos + 64, 0xFF171D24);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawInventorySlot(graphics, leftPos + 78 + column * 18, topPos + 161 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            drawInventorySlot(graphics, leftPos + 78 + column * 18, topPos + 219);
        }
        int charge = menu.batteryCharge();
        String chargeText = charge <= 0 ? "—" : String.format(java.util.Locale.ROOT, "%.1f%%", charge * 100.0 / BatteryItem.CAPACITY);
        graphics.text(font, Component.literal(chargeText), leftPos + 226, topPos + 79, charge <= 0 ? 0xFF9BA7B1 : 0xFF7CFFB2);
        graphics.text(font, Component.translatable("screen.lidar.battery_hint"), leftPos + 226, topPos + 94, 0xFF74818C);
        super.extractRenderState(graphics);
    }

    private static void drawInventorySlot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF3A4652);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF141A20);
        graphics.fill(x + 1, y + 1, x + 17, y + 2, 0xFF56616C);
        graphics.fill(x + 1, y + 1, x + 2, y + 17, 0xFF56616C);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
