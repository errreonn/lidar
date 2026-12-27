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
      super(Component.m_237110_("debugger.lidar.title", new Object[]{severity}));
      this.severity = severity;
   }

   protected void m_7856_() {
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.yes"), button -> DebuggerClient.INSTANCE.accept())
            .m_252987_(this.f_96543_ / 2 - 106, this.f_96544_ / 2 + 28, 100, 20)
            .m_253136_()
      );
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.no"), button -> DebuggerClient.INSTANCE.reject())
            .m_252987_(this.f_96543_ / 2 + 6, this.f_96544_ / 2 + 28, 100, 20)
            .m_253136_()
      );
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_7379_() {
      DebuggerClient.INSTANCE.reject();
   }

   public void m_7861_() {
      if (DebuggerClient.INSTANCE.phase() == DebuggerClient.Phase.PROMPT) {
         DebuggerClient.INSTANCE.reject();
      }
   }

   public void m_88315_(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
      this.m_280273_(graphics);
      graphics.m_280509_(this.f_96543_ / 2 - 170, this.f_96544_ / 2 - 63, this.f_96543_ / 2 + 170, this.f_96544_ / 2 + 61, -401598439);
      graphics.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, this.f_96544_ / 2 - 48, -936338);
      List<FormattedCharSequence> lines = this.f_96547_.m_92923_(Component.m_237115_("debugger.lidar.confirm_" + this.severity), 310);
      int y = this.f_96544_ / 2 - 24;

      for (FormattedCharSequence line : lines) {
         graphics.m_280364_(this.f_96547_, line, this.f_96543_ / 2, y, -1905434);
         y += 11;
      }

      super.m_88315_(graphics, mouseX, mouseY, partial);
   }
}
