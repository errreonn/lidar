package com.lidarhorror.client.scan;

import com.lidarhorror.client.render.RenderStateSnapshot;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public class SurfaceAreaCapture implements AutoCloseable {
   private static ShaderInstance shader;
   private RenderTarget target;
   private int vao;
   private int vbo;
   private long epoch = Long.MIN_VALUE;
   private SurfaceDistribution distribution;

   public static void setShader(ShaderInstance loaded) {
      shader = loaded;
   }

   public boolean ready(long epoch) {
      return this.target != null && this.epoch == epoch;
   }

   public int texture() {
      return this.target.m_83975_();
   }

   public boolean weighted() {
      return this.distribution != null && !this.distribution.empty();
   }

   public SurfaceDistribution prepare(SphereCapture sphere, double range, long epoch) {
      if (shader == null) {
         throw new IllegalStateException("Surface area shader unavailable");
      } else {
         SurfaceDistribution var8;
         try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
            if (this.target == null) {
               this.target = new TextureTarget(1024, 512, false, Minecraft.f_91002_);
               RenderSystem.bindTexture(this.target.m_83975_());
               GL11.glTexImage2D(3553, 0, 33326, this.target.f_83915_, this.target.f_83916_, 0, 6403, 5126, 0L);
               GL11.glTexParameteri(3553, 33085, 2);
               GL11.glTexParameteri(3553, 10241, 9984);
               this.vao = GL30.glGenVertexArrays();
               this.vbo = GL15.glGenBuffers();
               GlStateManager._glBindVertexArray(this.vao);
               GlStateManager._glBindBuffer(34962, this.vbo);
               DefaultVertexFormat.f_85814_.m_166912_();
               FloatBuffer vertices = MemoryUtil.memAllocFloat(9);

               try {
                  vertices.put(new float[]{-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F}).flip();
                  GL15.glBufferData(34962, vertices, 35044);
               } finally {
                  MemoryUtil.memFree(vertices);
               }
            }

            BufferUploader.m_231208_();
            this.target.m_83947_(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableScissor();
            RenderSystem.colorMask(true, true, true, true);
            GlStateManager._glBindVertexArray(this.vao);
            shader.m_173350_("SphereScene", sphere.sceneTexture());
            shader.m_173350_("SphereHidden", sphere.hiddenTexture());
            shader.m_173350_("SphereFactors", sphere.factorTexture());
            shader.m_173356_("MaxRange").m_5985_((float)range);
            shader.m_173363_();
            GL11.glDrawArrays(4, 0, 3);
            shader.m_173362_();
            RenderSystem.bindTexture(this.target.m_83975_());
            GL30.glGenerateMipmap(3553);
            GL15.glBindBuffer(35051, 0);
            GL11.glPixelStorei(3333, 1);
            GL11.glPixelStorei(3330, 0);
            GL11.glPixelStorei(3332, 0);
            GL11.glPixelStorei(3331, 0);
            FloatBuffer coarse = MemoryUtil.memAllocFloat(32768);

            try {
               GL11.glGetTexImage(3553, 2, 6403, 5126, coarse);
               this.distribution = new SurfaceDistribution(coarse);
            } finally {
               MemoryUtil.memFree(coarse);
            }

            this.epoch = epoch;
            var8 = this.distribution;
         }

         return var8;
      }
   }

   @Override
   public void close() {
      if (this.target != null) {
         this.target.m_83930_();
      }

      this.target = null;
      if (this.vao != 0) {
         GL30.glDeleteVertexArrays(this.vao);
      }

      if (this.vbo != 0) {
         GL15.glDeleteBuffers(this.vbo);
      }

      this.vao = this.vbo = 0;
      this.distribution = null;
      this.epoch = Long.MIN_VALUE;
   }
}
