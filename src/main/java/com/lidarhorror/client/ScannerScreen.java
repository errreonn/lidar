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
        String[] groups = {"screen.lidar.memory", "screen.lidar.perception", "screen.lidar.speed", "screen.lidar.size"};
        for (int i = 0; i < groups.length; i++) {
            int rowY = topPos + 43 + i * 26;
            graphics.text(font, Component.translatable(groups[i]), leftPos + 16, rowY, 0xFFB8C6D2);
            graphics.text(font, Component.translatable("screen.lidar.card_family_hint." + i), leftPos + 16, rowY + 11, 0xFF74818C);
        }
        int[] familyColors = {0xFF38A5B8, 0xFF4A78B8, 0xFF5C9B65, 0xFFB8783A};
        for (int row = 0; row < 4; row++) {
            for (int tier = 0; tier < 3; tier++) {
                int slotX = leftPos + 136 + tier * 26;
                int slotY = topPos + 41 + row * 26;
                graphics.fill(slotX, slotY, slotX + 18, slotY + 18, familyColors[row]);
                graphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, 0xFF171D24);
            }
        }
        graphics.fill(leftPos + 280, topPos + 46, leftPos + 302, topPos + 70, 0xFF263746);
        graphics.fill(leftPos + 281, topPos + 47, leftPos + 299, topPos + 65, 0xFF8A343B);
        graphics.fill(leftPos + 282, topPos + 48, leftPos + 298, topPos + 64, 0xFF171D24);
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
