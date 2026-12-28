/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL15
 *  org.lwjgl.opengl.GL20
 *  org.lwjgl.system.MemoryStack
 */
package com.lidarhorror.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryStack;

public class RenderStateSnapshot
implements AutoCloseable {
    private final int read = GL11.glGetInteger((int)36010);
    private final int draw = GL11.glGetInteger((int)36006);
    private final int program = GL11.glGetInteger((int)35725);
    private final int vao = GL11.glGetInteger((int)34229);
    private final int vbo = GL11.glGetInteger((int)34964);
    private final int pack = GL11.glGetInteger((int)35053);
    private final int alignment = GL11.glGetInteger((int)3333);
    private final int rowLength = GL11.glGetInteger((int)3330);
    private final int skipPixels = GL11.glGetInteger((int)3332);
    private final int skipRows = GL11.glGetInteger((int)3331);
    private final int activeTexture = GL11.glGetInteger((int)34016);
    private final int[] textures = new int[8];
    private final int[] viewport = new int[4];
    private final boolean[] mask = new boolean[4];
    private final boolean depth = GL11.glIsEnabled((int)2929);
    private final boolean blend = GL11.glIsEnabled((int)3042);
    private final boolean cull = GL11.glIsEnabled((int)2884);
    private final boolean scissor = GL11.glIsEnabled((int)3089);
    private final boolean pointSize = GL11.glIsEnabled((int)34370);
    private final boolean depthMask = GL11.glGetBoolean((int)2930);
    private final int depthFunc = GL11.glGetInteger((int)2932);
    private final int blendRgb = GL11.glGetInteger((int)32777);
    private final int blendAlpha = GL11.glGetInteger((int)34877);
    private final int srcRgb = GL11.glGetInteger((int)32969);
    private final int dstRgb = GL11.glGetInteger((int)32968);
    private final int srcAlpha = GL11.glGetInteger((int)32971);
    private final int dstAlpha = GL11.glGetInteger((int)32970);

    public RenderStateSnapshot() {
        GL11.glGetIntegerv((int)2978, (int[])this.viewport);
        try (MemoryStack stack = MemoryStack.stackPush();){
            ByteBuffer colors = stack.malloc(4);
            GL11.glGetBooleanv((int)3107, (ByteBuffer)colors);
            for (int i = 0; i < 4; ++i) {
                this.mask[i] = colors.get(i) != 0;
            }
        }
        for (int i = 0; i < this.textures.length; ++i) {
            RenderSystem.activeTexture((int)(33984 + i));
            this.textures[i] = GL11.glGetInteger((int)32873);
        }
        RenderSystem.activeTexture((int)this.activeTexture);
    }

    @Override
    public void close() {
        GlStateManager._glUseProgram((int)this.program);
        GlStateManager._glBindVertexArray((int)this.vao);
        GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
        GL15.glBindBuffer((int)35051, (int)this.pack);
        GL11.glPixelStorei((int)3333, (int)this.alignment);
        GL11.glPixelStorei((int)3330, (int)this.rowLength);
        GL11.glPixelStorei((int)3332, (int)this.skipPixels);
        GL11.glPixelStorei((int)3331, (int)this.skipRows);
        for (int i = 0; i < this.textures.length; ++i) {
            RenderSystem.activeTexture((int)(33984 + i));
            RenderSystem.bindTexture((int)this.textures[i]);
        }
        RenderSystem.activeTexture((int)this.activeTexture);
        GlStateManager._glBindFramebuffer((int)36008, (int)this.read);
        GlStateManager._glBindFramebuffer((int)36009, (int)this.draw);
        RenderSystem.viewport((int)this.viewport[0], (int)this.viewport[1], (int)this.viewport[2], (int)this.viewport[3]);
        RenderSystem.colorMask((boolean)this.mask[0], (boolean)this.mask[1], (boolean)this.mask[2], (boolean)this.mask[3]);
        RenderSystem.depthMask((boolean)this.depthMask);
        RenderSystem.depthFunc((int)this.depthFunc);
        GL20.glBlendEquationSeparate((int)this.blendRgb, (int)this.blendAlpha);
        RenderSystem.blendFuncSeparate((int)this.srcRgb, (int)this.dstRgb, (int)this.srcAlpha, (int)this.dstAlpha);
        if (this.depth) {
            RenderSystem.enableDepthTest();
        } else {
            RenderSystem.disableDepthTest();
        }
        if (this.blend) {
            RenderSystem.enableBlend();
        } else {
            RenderSystem.disableBlend();
        }
        if (this.cull) {
            RenderSystem.enableCull();
        } else {
            RenderSystem.disableCull();
        }
        if (this.scissor) {
            GlStateManager._enableScissorTest();
        } else {
            RenderSystem.disableScissor();
        }
        if (this.pointSize) {
            GL11.glEnable((int)34370);
        } else {
            GL11.glDisable((int)34370);
        }
        BufferUploader.draw();
    }
}

