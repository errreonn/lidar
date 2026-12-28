/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.Tooltip
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
 *  net.minecraft.network.chat.Component
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.minecraft.world.inventory.Slot
 */
package com.lidarhorror.client;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.menu.ScannerMenu;
import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.UpgradeLevels;
import com.lidarhorror.scanner.UpgradeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

public class ScannerScreen
extends AbstractContainerScreen<ScannerMenu> {
    private Button resetButton;

    public ScannerScreen(ScannerMenu menu, Inventory inventory, Component title) {
        super((AbstractContainerMenu)menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 248;
        this.titleLabelX = 14;
        this.titleLabelY = 12;
        this.inventoryLabelX = 79;
        this.inventoryLabelY = 150;
    }

    protected void init() {
        super.init();
        this.resetButton = (Button)this.access$400((GuiEventListener)Button.lambda$static$0((Component)Component.translatable((String)"menu.lidar.reset"), button -> LidarClient.INSTANCE.clearMemory()).build(this.leftPos + 225, this.topPos + 7, 82, 18).build(Tooltip.splitTooltip((Component)Component.translatable((String)"menu.lidar.reset_hint"))).build());
    }

    public Button resetButton() {
        return this.resetButton;
    }

    protected void mouseScrolled(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Slot slot;
        int i;
        int x = this.leftPos;
        int y = this.topPos;
        graphics.lambda$renderItem$3(x, y, x + this.imageWidth, y + this.imageHeight, -15656674);
        graphics.lambda$renderItem$3(x + 1, y + 1, x + this.imageWidth - 1, y + 3, -10105154);
        graphics.lambda$renderItem$3(x + 10, y + 32, x + 213, y + 140, -15260886);
        graphics.lambda$renderItem$3(x + 219, y + 32, x + this.imageWidth - 10, y + 140, -15260886);
        for (i = 0; i < 15; ++i) {
            slot = (Slot)((ScannerMenu)this.menu).slots.get(i);
            int border = i >= 12 ? ScanFeature.values()[i - 12].color : (((ScannerMenu)this.menu).locked(i) ? -7902664 : UpgradeType.values()[i / 3].color);
            graphics.lambda$renderItem$3(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, border);
            graphics.lambda$renderItem$3(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, -15985896);
        }
        for (i = 15; i < ((ScannerMenu)this.menu).slots.size(); ++i) {
            slot = (Slot)((ScannerMenu)this.menu).slots.get(i);
            graphics.lambda$renderItem$3(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, -12431271);
            graphics.lambda$renderItem$3(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, -14669006);
        }
    }

    protected void access$100(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.lambda$renderItem$3(this.font, this.title, this.titleLabelX, this.titleLabelY, -1510417, false);
        graphics.lambda$renderItem$3(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -6639945, false);
        for (int i = 0; i < 3; ++i) {
            graphics.lambda$renderItem$3(this.font, (new String[]{"I", "II", "III"})[i], 145 + i * 26, 27, -4600365);
        }
        UpgradeLevels levels = ((ScannerMenu)this.menu).levels();
        Component[] descriptions = new Component[]{Component.score((String)(levels.memoryKiB() + " KB")), Component.translatable((String)levels.perceptionTranslationKey()), Component.score((String)("\u00d7" + levels.speedMultiplier())), Component.score((String)(Math.round(levels.maxConeDegrees()) + "\u00b0"))};
        for (int i = 0; i < 4; ++i) {
            UpgradeType type = UpgradeType.values()[i];
            graphics.lambda$renderItem$3(this.font, (Component)Component.translatable((String)type.translationKey()), 16, 42 + i * 26, type.color, false);
            graphics.lambda$renderItem$3(this.font, descriptions[i], 16, 53 + i * 26, -6508875, false);
        }
        graphics.lambda$renderItem$3(this.font, (Component)Component.translatable((String)"menu.lidar.scan_features"), 226, 35, -4600365, false);
        for (ScanFeature feature : ScanFeature.values()) {
            graphics.lambda$renderItem$3(this.font, (Component)Component.translatable((String)feature.translationKey()), 226, 53 + feature.ordinal() * 28, feature.color, false);
        }
    }

    public void getText(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.lambda$init$4(graphics);
        super.getText(graphics, mouseX, mouseY, partialTick);
        this.mouseScrolled(graphics, mouseX, mouseY);
        if (this.hoveredSlot != null && this.hoveredSlot.index < 12 && (this.hoveredSlot.set().lambda$expandBlockState$5() || ((ScannerMenu)this.menu).locked(this.hoveredSlot.index))) {
            graphics.lambda$renderItem$3(this.font, (Component)Component.translatable((String)(((ScannerMenu)this.menu).locked(this.hoveredSlot.index) ? "tooltip.lidar.card_locked" : "tooltip.lidar.card_order")), mouseX, mouseY);
        }
        if (this.hoveredSlot != null && this.hoveredSlot.index >= 12 && this.hoveredSlot.index < 15 && this.hoveredSlot.set().lambda$expandBlockState$5()) {
            graphics.lambda$renderItem$3(this.font, (Component)Component.translatable((String)("item.lidar." + ScanFeature.values()[this.hoveredSlot.index - 12].id + "_card")), mouseX, mouseY);
        }
    }
}

