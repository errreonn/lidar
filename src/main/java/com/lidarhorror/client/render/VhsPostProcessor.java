package com.lidarhorror.client.render;

import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.config.LidarConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class VhsPostProcessor implements AutoCloseable {
   private static ShaderInstance shader;
   private RenderTarget cloud;
   private RenderTarget hitFrame;
   private int capturedHit;
   private int triangleVao;
   private int extraDraws;

   public static void setShader(ShaderInstance loaded) {
      shader = loaded;
   }

   public boolean isAvailable() {
      return shader != null;
   }

   public boolean isEnabled() {
      return shader != null
         && (Boolean)LidarConfig.VHS_ENABLED.get()
         && ((Double)LidarConfig.VHS_STRENGTH.get() > 0.0 || (Double)LidarConfig.VHS_SOFTNESS.get() > 0.0);
   }

   public void render(RenderTarget output, float time, DoubleConsumer drawCloud) {
      float strength = this.isEnabled() ? ((Double)LidarConfig.VHS_STRENGTH.get()).floatValue() : 0.0F;
      float softness = this.isEnabled() ? ((Double)LidarConfig.VHS_SOFTNESS.get()).floatValue() : 0.0F;
      strength = Math.max(strength, HorrorClient.INSTANCE.interference() * 0.7F);
      int width = output.f_83915_;
      int height = output.f_83916_;

      try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
         RenderSystem.disableScissor();
         RenderSystem.colorMask(true, true, true, true);
         boolean fresh = this.cloud == null || this.cloud.f_83915_ != width || this.cloud.f_83916_ != height;
         if (this.cloud == null) {
            this.cloud = new TextureTarget(width, height, false, Minecraft.f_91002_);
            this.floatStorage(width, height);
            this.cloud.m_83931_(0.0F, 0.0F, 0.0F, 1.0F);
            this.cloud.m_83936_(9729);
         } else if (this.cloud.f_83915_ != width || this.cloud.f_83916_ != height) {
            this.cloud.m_83941_(width, height, Minecraft.f_91002_);
            this.floatStorage(width, height);
            this.cloud.m_83936_(9729);
         }

         int requestedHit = HitAftermath.snapshotSource();
         if (requestedHit != 0 && requestedHit != this.capturedHit && !fresh) {
            this.captureHitFrame(width, height);
            this.capturedHit = requestedHit;
         }

         if (!fresh) {
            WorldImprints.captureCloud(this.cloud);
         }

         this.cloud.m_83954_(Minecraft.f_91002_);
         this.cloud.m_83947_(true);
         drawCloud.accept((double)height / output.f_83916_);
         if (fresh) {
            WorldImprints.captureCloud(this.cloud);
         }

         if (requestedHit != 0 && requestedHit != this.capturedHit) {
            this.captureHitFrame(width, height);
            this.capturedHit = requestedHit;
         }

         output.m_83947_(true);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.disableCull();
         RenderSystem.disableScissor();
         RenderSystem.colorMask(true, true, true, true);
         BufferUploader.m_231208_();
         if (this.triangleVao == 0) {
            this.triangleVao = GL30.glGenVertexArrays();
         }

         GlStateManager._glBindVertexArray(this.triangleVao);
         shader.m_173350_("CloudSampler", this.cloud.m_83975_());
         shader.m_173350_("HistorySampler", this.hitFrame == null ? this.cloud.m_83975_() : this.hitFrame.m_83975_());
         shader.m_173356_("HitKind").m_142617_(HitAftermath.code());
         shader.m_173356_("HitProgress").m_5985_(HitAftermath.progress());
         shader.m_173356_("HitStrength").m_5985_(HitAftermath.strength());
         shader.m_173356_("HitRecovery").m_5985_(HitAftermath.recovery());
         shader.m_173356_("HitShift").m_7971_(HitAftermath.shiftX(), HitAftermath.shiftY());
         shader.m_173356_("SourceSize").m_7971_(width, height);
         shader.m_173356_("DisplaySize").m_7971_(output.f_83915_, output.f_83916_);
         shader.m_173356_("PixelScale").m_5985_(PointPresentation.viewportScale(output.f_83916_));
         shader.m_173356_("Time").m_5985_(time);
         shader.m_173356_("Strength").m_5985_(strength);
         shader.m_173356_("Softness").m_5985_(softness);
         shader.m_173356_("AnomalyNoise").m_5985_(HorrorClient.INSTANCE.interference());

         try {
            shader.m_173363_();
            GL11.glDrawArrays(4, 0, 3);
            this.extraDraws = 1;
         } finally {
            shader.m_173362_();
         }
      }
   }

   public int extraDraws() {
      return this.extraDraws;
   }

   public boolean hasTarget() {
      return this.cloud != null;
   }

   private void captureHitFrame(int width, int height) {
      if (this.hitFrame != null && (this.hitFrame.f_83915_ != width || this.hitFrame.f_83916_ != height)) {
         this.hitFrame.m_83930_();
         this.hitFrame = null;
      }

      if (this.hitFrame == null) {
         this.hitFrame = new TextureTarget(width, height, false, Minecraft.f_91002_);
         this.hitFrame.m_83936_(9729);
         RenderSystem.bindTexture(this.hitFrame.m_83975_());
         GL11.glTexImage2D(3553, 0, 34842, width, height, 0, 6408, 5126, 0L);
      }

      GlStateManager._glBindFramebuffer(36008, this.cloud.f_83920_);
      GlStateManager._glBindFramebuffer(36009, this.hitFrame.f_83920_);
      GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, 16384, 9728);
   }

   private void floatStorage(int width, int height) {
      RenderSystem.bindTexture(this.cloud.m_83975_());
      GL11.glTexImage2D(3553, 0, 34842, width, height, 0, 6408, 5126, 0L);
   }

   @Override
   public void close() {
      if (this.hitFrame != null) {
         this.hitFrame.m_83930_();
         this.hitFrame = null;
      }

      this.capturedHit = 0;
      if (this.cloud != null) {
         this.cloud.m_83930_();
         this.cloud = null;
      }

      if (this.triangleVao != 0) {
         GL30.glDeleteVertexArrays(this.triangleVao);
      }

      this.triangleVao = this.extraDraws = 0;
   }
}
