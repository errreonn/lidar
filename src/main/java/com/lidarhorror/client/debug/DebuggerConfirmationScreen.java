package com.lidarhorror.client.debug;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class DebuggerConfirmationScreen extends Screen {
   private final int severity;

   public DebuggerConfirmationScreen(int severity) {
      super(Component.translatable("debugger.lidar.title", new Object[]{severity}));
      this.severity = severity;
   }

   protected void init() {
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.yes"), button -> DebuggerClient.INSTANCE.accept())
            .bounds(this.width / 2 - 106, this.height / 2 + 28, 100, 20)
            .build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.no"), button -> DebuggerClient.INSTANCE.reject())
            .bounds(this.width / 2 + 6, this.height / 2 + 28, 100, 20)
            .build()
      );
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      DebuggerClient.INSTANCE.reject();
   }

   public void removed() {
      if (DebuggerClient.INSTANCE.phase() == DebuggerClient.Phase.PROMPT) {
         DebuggerClient.INSTANCE.reject();
      }
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
      this.renderBackground(graphics);
      graphics.fill(this.width / 2 - 170, this.height / 2 - 63, this.width / 2 + 170, this.height / 2 + 61, -401598439);
      graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 48, -936338);
      List<FormattedCharSequence> lines = this.font.split(Component.translatable("debugger.lidar.confirm_" + this.severity), 310);
      int y = this.height / 2 - 24;

      for (FormattedCharSequence line : lines) {
         graphics.drawCenteredString(this.font, line, this.width / 2, y, -1905434);
         y += 11;
      }

      super.render(graphics, mouseX, mouseY, partial);
   }
}
