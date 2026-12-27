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
      int width = output.width;
      int height = output.height;

      try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
         RenderSystem.disableScissor();
         RenderSystem.colorMask(true, true, true, true);
         boolean fresh = this.cloud == null || this.cloud.width != width || this.cloud.height != height;
         if (this.cloud == null) {
            this.cloud = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            this.floatStorage(width, height);
            this.cloud.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
            this.cloud.setFilterMode(9729);
         } else if (this.cloud.width != width || this.cloud.height != height) {
            this.cloud.resize(width, height, Minecraft.ON_OSX);
            this.floatStorage(width, height);
            this.cloud.setFilterMode(9729);
         }

         int requestedHit = HitAftermath.snapshotSource();
         if (requestedHit != 0 && requestedHit != this.capturedHit && !fresh) {
            this.captureHitFrame(width, height);
            this.capturedHit = requestedHit;
         }

         if (!fresh) {
            WorldImprints.captureCloud(this.cloud);
         }

         this.cloud.clear(Minecraft.ON_OSX);
         this.cloud.bindWrite(true);
         drawCloud.accept((double)height / output.height);
         if (fresh) {
            WorldImprints.captureCloud(this.cloud);
         }

         if (requestedHit != 0 && requestedHit != this.capturedHit) {
            this.captureHitFrame(width, height);
            this.capturedHit = requestedHit;
         }

         output.bindWrite(true);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.disableCull();
         RenderSystem.disableScissor();
         RenderSystem.colorMask(true, true, true, true);
         BufferUploader.invalidate();
         if (this.triangleVao == 0) {
            this.triangleVao = GL30.glGenVertexArrays();
         }

         GlStateManager._glBindVertexArray(this.triangleVao);
         shader.setSampler("CloudSampler", this.cloud.getColorTextureId());
         shader.setSampler("HistorySampler", this.hitFrame == null ? this.cloud.getColorTextureId() : this.hitFrame.getColorTextureId());
         shader.safeGetUniform("HitKind").set(HitAftermath.code());
         shader.safeGetUniform("HitProgress").set(HitAftermath.progress());
         shader.safeGetUniform("HitStrength").set(HitAftermath.strength());
         shader.safeGetUniform("HitRecovery").set(HitAftermath.recovery());
         shader.safeGetUniform("HitShift").set(HitAftermath.shiftX(), HitAftermath.shiftY());
         shader.safeGetUniform("SourceSize").set((float)width, (float)height);
         shader.safeGetUniform("DisplaySize").set((float)output.width, (float)output.height);
         shader.safeGetUniform("PixelScale").set(PointPresentation.viewportScale(output.height));
         shader.safeGetUniform("Time").set(time);
         shader.safeGetUniform("Strength").set(strength);
         shader.safeGetUniform("Softness").set(softness);
         shader.safeGetUniform("AnomalyNoise").set(HorrorClient.INSTANCE.interference());

         try {
            shader.apply();
            GL11.glDrawArrays(4, 0, 3);
            this.extraDraws = 1;
         } finally {
            shader.clear();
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
      if (this.hitFrame != null && (this.hitFrame.width != width || this.hitFrame.height != height)) {
         this.hitFrame.destroyBuffers();
         this.hitFrame = null;
      }

      if (this.hitFrame == null) {
         this.hitFrame = new TextureTarget(width, height, false, Minecraft.ON_OSX);
         this.hitFrame.setFilterMode(9729);
         RenderSystem.bindTexture(this.hitFrame.getColorTextureId());
         GL11.glTexImage2D(3553, 0, 34842, width, height, 0, 6408, 5126, 0L);
      }

      GlStateManager._glBindFramebuffer(36008, this.cloud.frameBufferId);
      GlStateManager._glBindFramebuffer(36009, this.hitFrame.frameBufferId);
      GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, 16384, 9728);
   }

   private void floatStorage(int width, int height) {
      RenderSystem.bindTexture(this.cloud.getColorTextureId());
      GL11.glTexImage2D(3553, 0, 34842, width, height, 0, 6408, 5126, 0L);
   }

   @Override
   public void close() {
      if (this.hitFrame != null) {
         this.hitFrame.destroyBuffers();
         this.hitFrame = null;
      }

      this.capturedHit = 0;
      if (this.cloud != null) {
         this.cloud.destroyBuffers();
         this.cloud = null;
      }

      if (this.triangleVao != 0) {
         GL30.glDeleteVertexArrays(this.triangleVao);
      }

      this.triangleVao = this.extraDraws = 0;
   }
}
