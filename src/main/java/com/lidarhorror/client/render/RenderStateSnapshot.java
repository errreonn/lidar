package com.lidarhorror.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryStack;

public class RenderStateSnapshot implements AutoCloseable {
   private final int read = GL11.glGetInteger(36010);
   private final int draw = GL11.glGetInteger(36006);
   private final int program = GL11.glGetInteger(35725);
   private final int vao = GL11.glGetInteger(34229);
   private final int vbo = GL11.glGetInteger(34964);
   private final int pack = GL11.glGetInteger(35053);
   private final int alignment = GL11.glGetInteger(3333);
   private final int rowLength = GL11.glGetInteger(3330);
   private final int skipPixels = GL11.glGetInteger(3332);
   private final int skipRows = GL11.glGetInteger(3331);
   private final int activeTexture = GL11.glGetInteger(34016);
   private final int[] textures = new int[8];
   private final int[] viewport = new int[4];
   private final boolean[] mask = new boolean[4];
   private final boolean depth = GL11.glIsEnabled(2929);
   private final boolean blend = GL11.glIsEnabled(3042);
   private final boolean cull = GL11.glIsEnabled(2884);
   private final boolean scissor = GL11.glIsEnabled(3089);
   private final boolean pointSize = GL11.glIsEnabled(34370);
   private final boolean depthMask = GL11.glGetBoolean(2930);
   private final int depthFunc = GL11.glGetInteger(2932);
   private final int blendRgb = GL11.glGetInteger(32777);
   private final int blendAlpha = GL11.glGetInteger(34877);
   private final int srcRgb = GL11.glGetInteger(32969);
   private final int dstRgb = GL11.glGetInteger(32968);
   private final int srcAlpha = GL11.glGetInteger(32971);
   private final int dstAlpha = GL11.glGetInteger(32970);

   public RenderStateSnapshot() {
      GL11.glGetIntegerv(2978, this.viewport);
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer colors = stack.malloc(4);
         GL11.glGetBooleanv(3107, colors);

         for (int i = 0; i < 4; i++) {
            this.mask[i] = colors.get(i) != 0;
         }
      } catch (Throwable var5) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (stack != null) {
         stack.close();
      }

      for (int i = 0; i < this.textures.length; i++) {
         RenderSystem.activeTexture(33984 + i);
         this.textures[i] = GL11.glGetInteger(32873);
      }

      RenderSystem.activeTexture(this.activeTexture);
   }

   @Override
   public void close() {
      GlStateManager._glUseProgram(this.program);
      GlStateManager._glBindVertexArray(this.vao);
      GlStateManager._glBindBuffer(34962, this.vbo);
      GL15.glBindBuffer(35051, this.pack);
      GL11.glPixelStorei(3333, this.alignment);
      GL11.glPixelStorei(3330, this.rowLength);
      GL11.glPixelStorei(3332, this.skipPixels);
      GL11.glPixelStorei(3331, this.skipRows);

      for (int i = 0; i < this.textures.length; i++) {
         RenderSystem.activeTexture(33984 + i);
         RenderSystem.bindTexture(this.textures[i]);
      }

      RenderSystem.activeTexture(this.activeTexture);
      GlStateManager._glBindFramebuffer(36008, this.read);
      GlStateManager._glBindFramebuffer(36009, this.draw);
      RenderSystem.viewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
      RenderSystem.colorMask(this.mask[0], this.mask[1], this.mask[2], this.mask[3]);
      RenderSystem.depthMask(this.depthMask);
      RenderSystem.depthFunc(this.depthFunc);
      GL20.glBlendEquationSeparate(this.blendRgb, this.blendAlpha);
      RenderSystem.blendFuncSeparate(this.srcRgb, this.dstRgb, this.srcAlpha, this.dstAlpha);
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
         GL11.glEnable(34370);
      } else {
         GL11.glDisable(34370);
      }

      BufferUploader.invalidate();
   }
}
