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
      this.f_97726_ = 320;
      this.f_97727_ = 248;
      this.f_97728_ = 14;
      this.f_97729_ = 12;
      this.f_97730_ = 79;
      this.f_97731_ = 150;
   }

   protected void m_7856_() {
      super.m_7856_();
      this.resetButton = (Button)this.m_142416_(
         Button.m_253074_(Component.m_237115_("menu.lidar.reset"), button -> LidarClient.INSTANCE.clearMemory())
            .m_252987_(this.f_97735_ + 225, this.f_97736_ + 7, 82, 18)
            .m_257505_(Tooltip.m_257550_(Component.m_237115_("menu.lidar.reset_hint")))
            .m_253136_()
      );
   }

   public Button resetButton() {
      return this.resetButton;
   }

   protected void m_7286_(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      int x = this.f_97735_;
      int y = this.f_97736_;
      graphics.m_280509_(x, y, x + this.f_97726_, y + this.f_97727_, -15656674);
      graphics.m_280509_(x + 1, y + 1, x + this.f_97726_ - 1, y + 3, -10105154);
      graphics.m_280509_(x + 10, y + 32, x + 213, y + 140, -15260886);
      graphics.m_280509_(x + 219, y + 32, x + this.f_97726_ - 10, y + 140, -15260886);

      for (int i = 0; i < 15; i++) {
         Slot slot = (Slot)((ScannerMenu)this.f_97732_).f_38839_.get(i);
         int border = i >= 12 ? ScanFeature.values()[i - 12].color : (((ScannerMenu)this.f_97732_).locked(i) ? -7902664 : UpgradeType.values()[i / 3].color);
         graphics.m_280509_(x + slot.f_40220_ - 1, y + slot.f_40221_ - 1, x + slot.f_40220_ + 17, y + slot.f_40221_ + 17, border);
         graphics.m_280509_(x + slot.f_40220_, y + slot.f_40221_, x + slot.f_40220_ + 16, y + slot.f_40221_ + 16, -15985896);
      }

      for (int i = 15; i < ((ScannerMenu)this.f_97732_).f_38839_.size(); i++) {
         Slot slot = (Slot)((ScannerMenu)this.f_97732_).f_38839_.get(i);
         graphics.m_280509_(x + slot.f_40220_ - 1, y + slot.f_40221_ - 1, x + slot.f_40220_ + 17, y + slot.f_40221_ + 17, -12431271);
         graphics.m_280509_(x + slot.f_40220_, y + slot.f_40221_, x + slot.f_40220_ + 16, y + slot.f_40221_ + 16, -14669006);
      }
   }

   protected void m_280003_(GuiGraphics graphics, int mouseX, int mouseY) {
      graphics.m_280614_(this.f_96547_, this.f_96539_, this.f_97728_, this.f_97729_, -1510417, false);
      graphics.m_280614_(this.f_96547_, this.f_169604_, this.f_97730_, this.f_97731_, -6639945, false);

      for (int i = 0; i < 3; i++) {
         graphics.m_280137_(this.f_96547_, new String[]{"I", "II", "III"}[i], 145 + i * 26, 27, -4600365);
      }

      UpgradeLevels levels = ((ScannerMenu)this.f_97732_).levels();
      Component[] descriptions = new Component[]{
         Component.m_237113_(levels.memoryKiB() + " KB"),
         Component.m_237115_(levels.perceptionTranslationKey()),
         Component.m_237113_("×" + levels.speedMultiplier()),
         Component.m_237113_(Math.round(levels.maxConeDegrees()) + "°")
      };

      for (int i = 0; i < 4; i++) {
         UpgradeType type = UpgradeType.values()[i];
         graphics.m_280614_(this.f_96547_, Component.m_237115_(type.translationKey()), 16, 42 + i * 26, type.color, false);
         graphics.m_280614_(this.f_96547_, descriptions[i], 16, 53 + i * 26, -6508875, false);
      }

      graphics.m_280614_(this.f_96547_, Component.m_237115_("menu.lidar.scan_features"), 226, 35, -4600365, false);

      for (ScanFeature feature : ScanFeature.values()) {
         graphics.m_280614_(this.f_96547_, Component.m_237115_(feature.translationKey()), 226, 53 + feature.ordinal() * 28, feature.color, false);
      }
   }

   public void m_88315_(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.m_280273_(graphics);
      super.m_88315_(graphics, mouseX, mouseY, partialTick);
      this.m_280072_(graphics, mouseX, mouseY);
      if (this.f_97734_ != null
         && this.f_97734_.f_40219_ < 12
         && (this.f_97734_.m_7993_().m_41619_() || ((ScannerMenu)this.f_97732_).locked(this.f_97734_.f_40219_))) {
         graphics.m_280557_(
            this.f_96547_,
            Component.m_237115_(((ScannerMenu)this.f_97732_).locked(this.f_97734_.f_40219_) ? "tooltip.lidar.card_locked" : "tooltip.lidar.card_order"),
            mouseX,
            mouseY
         );
      }

      if (this.f_97734_ != null && this.f_97734_.f_40219_ >= 12 && this.f_97734_.f_40219_ < 15 && this.f_97734_.m_7993_().m_41619_()) {
         graphics.m_280557_(this.f_96547_, Component.m_237115_("item.lidar." + ScanFeature.values()[this.f_97734_.f_40219_ - 12].id + "_card"), mouseX, mouseY);
      }
   }
}
