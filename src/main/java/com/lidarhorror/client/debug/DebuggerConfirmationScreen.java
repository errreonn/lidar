/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.util.FormattedCharSequence
 */
package com.lidarhorror.client.debug;

import com.lidarhorror.client.debug.DebuggerClient;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

public class DebuggerConfirmationScreen
extends Screen {
    private final int severity;

    public DebuggerConfirmationScreen(int severity) {
        super((Component)Component.lambda$getString$0((String)"debugger.lidar.title", (Object[])new Object[]{severity}));
        this.severity = severity;
    }

    protected void init() {
        this.access$400((GuiEventListener)Button.lambda$static$0((Component)Component.translatable((String)"gui.yes"), button -> DebuggerClient.INSTANCE.accept()).build(this.width / 2 - 106, this.height / 2 + 28, 100, 20).build());
        this.access$400((GuiEventListener)Button.lambda$static$0((Component)Component.translatable((String)"gui.no"), button -> DebuggerClient.INSTANCE.reject()).build(this.width / 2 + 6, this.height / 2 + 28, 100, 20).build());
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

    public void getText(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        this.lambda$init$4(graphics);
        graphics.lambda$renderItem$3(this.width / 2 - 170, this.height / 2 - 63, this.width / 2 + 170, this.height / 2 + 61, -401598439);
        graphics.lambda$renderItem$3(this.font, this.title, this.width / 2, this.height / 2 - 48, -936338);
        List lines = this.font.split((FormattedText)Component.translatable((String)("debugger.lidar.confirm_" + this.severity)), 310);
        int y = this.height / 2 - 24;
        for (FormattedCharSequence line : lines) {
            graphics.lambda$renderItem$3(this.font, line, this.width / 2, y, -1905434);
            y += 11;
        }
        super.getText(graphics, mouseX, mouseY, partial);
    }
}

