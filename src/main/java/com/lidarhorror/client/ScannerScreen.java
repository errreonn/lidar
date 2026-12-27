package com.lidarhorror.client;

import com.lidarhorror.menu.ScannerMenu;
import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.UpgradeLevels;
import com.lidarhorror.scanner.UpgradeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class ScannerScreen extends AbstractContainerScreen<ScannerMenu> {
   private Button resetButton;

   public ScannerScreen(ScannerMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 320;
      this.imageHeight = 248;
      this.titleLabelX = 14;
      this.titleLabelY = 12;
      this.inventoryLabelX = 79;
      this.inventoryLabelY = 150;
   }

   protected void init() {
      super.init();
      this.addRenderableWidget(Button.builder(Component.literal("? Гайд"), button -> this.minecraft.setScreen(new GuideScreen(this)))
         .bounds(this.leftPos + 165, this.topPos + 7, 56, 18)
         .build());
      this.resetButton = (Button)this.addRenderableWidget(
         Button.builder(Component.translatable("menu.lidar.reset"), button -> LidarClient.INSTANCE.clearMemory())
            .bounds(this.leftPos + 225, this.topPos + 7, 82, 18)
            .tooltip(Tooltip.create(Component.translatable("menu.lidar.reset_hint")))
            .build()
      );
   }

   public Button resetButton() {
      return this.resetButton;
   }

   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      int x = this.leftPos;
      int y = this.topPos;
      graphics.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, 0xFF23485A);
      graphics.fillGradient(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF0D161E, 0xFF070B10);
      graphics.fill(x + 1, y + 1, x + this.imageWidth - 1, y + 3, -10105154);
      graphics.fill(x + 10, y + 32, x + 213, y + 140, -15260886);
      graphics.fill(x + 219, y + 32, x + this.imageWidth - 10, y + 140, -15260886);

      for (int i = 0; i < 15; i++) {
         if (i == 13) {
            continue;
         }
         Slot slot = (Slot)((ScannerMenu)this.menu).slots.get(i);
         int border = i >= 12 ? (i == 12 ? ScanFeature.FULL : ScanFeature.SPHERE).color : (((ScannerMenu)this.menu).locked(i) ? -7902664 : UpgradeType.values()[i / 3].color);
         graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, border);
         graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, -15985896);
      }

      for (int i = 15; i < ((ScannerMenu)this.menu).slots.size(); i++) {
         Slot slot = (Slot)((ScannerMenu)this.menu).slots.get(i);
         graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, -12431271);
         graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, -14669006);
      }
   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
      graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -1510417, false);
      graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -6639945, false);

      for (int i = 0; i < 3; i++) {
         graphics.drawCenteredString(this.font, new String[]{"I", "II", "III"}[i], 145 + i * 26, 27, -4600365);
      }

      UpgradeLevels levels = ((ScannerMenu)this.menu).levels();
      Component[] descriptions = new Component[]{
         Component.literal(levels.memoryKiB() + " KB"),
         Component.translatable(levels.perceptionTranslationKey()),
         Component.literal("×" + levels.speedMultiplier()),
         Component.literal(Math.round(levels.maxConeDegrees()) + "°")
      };

      for (int i = 0; i < 4; i++) {
         UpgradeType type = UpgradeType.values()[i];
         graphics.drawString(this.font, Component.translatable(type.translationKey()), 16, 42 + i * 26, type.color, false);
         graphics.drawString(this.font, descriptions[i], 16, 53 + i * 26, -6508875, false);
      }

      graphics.drawString(this.font, Component.translatable("menu.lidar.scan_features"), 226, 35, -4600365, false);

      for (ScanFeature feature : ScanFeature.values()) {
         graphics.drawString(this.font, Component.translatable(feature.translationKey()), 226, 53 + feature.ordinal() * 28, feature.color, false);
      }
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(graphics);
      super.render(graphics, mouseX, mouseY, partialTick);
      this.renderTooltip(graphics, mouseX, mouseY);
      if (this.hoveredSlot != null
         && this.hoveredSlot.index < 12
         && (this.hoveredSlot.getItem().isEmpty() || ((ScannerMenu)this.menu).locked(this.hoveredSlot.index))) {
         graphics.renderTooltip(
            this.font,
            Component.translatable(((ScannerMenu)this.menu).locked(this.hoveredSlot.index) ? "tooltip.lidar.card_locked" : "tooltip.lidar.card_order"),
            mouseX,
            mouseY
         );
      }

      if (this.hoveredSlot != null && (this.hoveredSlot.index == 12 || this.hoveredSlot.index == 14) && this.hoveredSlot.getItem().isEmpty()) {
         graphics.renderTooltip(this.font, Component.translatable("item.lidar." + (this.hoveredSlot.index == 12 ? ScanFeature.FULL : ScanFeature.SPHERE).id + "_card"), mouseX, mouseY);
      }
   }
}
