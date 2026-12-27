package com.lidarhorror.client.render;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.scan.SurfaceSampler;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.horror.HitAftereffect;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryUtil;

public class LidarRenderer implements AutoCloseable {
   private static ShaderInstance shader;
   private final SurfaceSampler surfaceSampler = new SurfaceSampler();
   private final VhsPostProcessor vhs = new VhsPostProcessor();
   private final Matrix4f worldView = new Matrix4f();
   private final Matrix4f pageView = new Matrix4f();
   private GpuPointPage[] pages = new GpuPointPage[0];
   private ByteBuffer staging;
   private long memoryGeneration = -1L;
   private boolean capturedView;
   private int drawnPoints;
   private int drawnPages;
   private int uploadedPages;

   public static void setShader(ShaderInstance loadedShader) {
      shader = loadedShader;
   }

   public void onRenderStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         this.worldView.set(event.getPoseStack().last().pose());
         this.capturedView = true;
      } else if (event.getStage() == Stage.AFTER_TRIPWIRE_BLOCKS && this.capturedView) {
         DebuggerClient.INSTANCE.frame(event, this.worldView);
         this.surfaceSampler.capture(event, this.worldView);
      } else if (event.getStage() == Stage.AFTER_LEVEL) {
         Minecraft mc = Minecraft.getInstance();
         mc.getProfiler().push("lidar_render");

         try {
            mc.getMainRenderTarget().bindWrite(false);
            if (LidarClient.INSTANCE.isDark()) {
               RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
               RenderSystem.clear(16384, Minecraft.ON_OSX);
            }

            boolean showMemory = !MemoryEffects.disarmed() && (LidarClient.INSTANCE.isActive() || MemoryEffects.forceDark());
            if (!showMemory) {
               this.drawnPoints = this.drawnPages = this.uploadedPages = 0;
            }

            if (shader != null && this.capturedView && showMemory) {
               if (LidarClient.INSTANCE.isDark() && this.vhs.isAvailable()) {
                  float time = ((float)(mc.level.getGameTime() % 120000L) + event.getPartialTick()) / 20.0F;
                  this.vhs.render(mc.getMainRenderTarget(), time, scale -> this.render(event, (float)scale));
               } else {
                  this.vhs.close();
                  mc.getMainRenderTarget().bindWrite(false);
                  this.render(event, 1.0F);
               }
            }

            if (this.capturedView && showMemory) {
               WorldImprints.render(this.worldView, event.getProjectionMatrix(), event.getCamera().getPosition());
            }
         } finally {
            this.capturedView = false;
            mc.getProfiler().pop();
         }
      }
   }

   private void render(RenderLevelStageEvent event, float pointScale) {
      PointMemory memory = LidarClient.INSTANCE.memory();
      if (this.memoryGeneration != memory.generation()) {
         this.closePages();
         this.pages = new GpuPointPage[memory.pageCount()];

         for (int i = 0; i < this.pages.length; i++) {
            this.pages[i] = new GpuPointPage();
         }

         this.staging = MemoryUtil.memAlloc(131072);
         this.memoryGeneration = memory.generation();
      }

      if (this.pages.length < memory.pageCount()) {
         int previous = this.pages.length;
         this.pages = Arrays.copyOf(this.pages, memory.pageCount());

         for (int i = previous; i < this.pages.length; i++) {
            this.pages[i] = new GpuPointPage();
         }
      }

      this.drawnPoints = this.drawnPages = this.uploadedPages = 0;

      for (int i = 0; i < this.pages.length; i++) {
         if (memory.isDirty(i)) {
            this.pages[i].upload(memory, i, this.staging);
            memory.markUploaded(i);
            this.uploadedPages++;
         }
      }

      if (memory.size() != 0) {
         boolean hadDepth = GL11.glIsEnabled(2929);
         boolean hadBlend = GL11.glIsEnabled(3042);
         boolean hadPointSize = GL11.glIsEnabled(34370);
         boolean oldDepthMask = GL11.glGetBoolean(2930);
         int oldDepthFunc = GL11.glGetInteger(2932);
         int oldProgram = GL11.glGetInteger(35725);
         int blendRgb = GL11.glGetInteger(32777);
         int blendAlpha = GL11.glGetInteger(34877);
         int srcRgb = GL11.glGetInteger(32969);
         int dstRgb = GL11.glGetInteger(32968);
         int srcAlpha = GL11.glGetInteger(32971);
         int dstAlpha = GL11.glGetInteger(32970);
         Vec3 camera = event.getCamera().getPosition();
         double range = (Double)LidarConfig.VISIBLE_DISTANCE.get();
         boolean inside = HitAftermath.code() == HitAftereffect.INSIDE_ENTITY.code;
         if (inside) {
            range = Math.min(range, 1.15);
         }

         try {
            BufferUploader.invalidate();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            GL11.glEnable(34370);
            shader.PROJECTION_MATRIX.set(event.getProjectionMatrix());
            shader.safeGetUniform("PointSize").set(((Double)LidarConfig.POINT_SIZE.get()).floatValue() * (inside ? 0.18F : 1.0F));
            shader.safeGetUniform("PixelScale").set(PointPresentation.viewportScale(Minecraft.getInstance().getMainRenderTarget().height) * pointScale);
            shader.safeGetUniform("MaxDistance").set((float)range);
            shader.safeGetUniform("PointHalo").set(((Double)LidarConfig.POINT_HALO.get()).floatValue());

            for (GpuPointPage page : this.pages) {
               if (!page.isEmpty() && page.withinRange(camera, range * range) && event.getFrustum().isVisible(page.bounds())) {
                  this.pageView
                     .set(this.worldView)
                     .translate((float)(page.originX - camera.x), (float)(page.originY - camera.y), (float)(page.originZ - camera.z));
                  shader.MODEL_VIEW_MATRIX.set(this.pageView);
                  shader.apply();
                  if (this.drawnPages == 0) {
                     RenderSystem.enableBlend();
                     RenderSystem.blendEquation(32774);
                     RenderSystem.blendFuncSeparate(770, 771, 1, 771);
                  }

                  page.draw();
                  this.drawnPages++;
                  this.drawnPoints = this.drawnPoints + page.count();
               }
            }
         } finally {
            shader.clear();
            GlStateManager._glUseProgram(oldProgram);
            GlStateManager._glBindVertexArray(0);
            BufferUploader.invalidate();
            if (!hadPointSize) {
               GL11.glDisable(34370);
            }

            RenderSystem.depthMask(oldDepthMask);
            RenderSystem.depthFunc(oldDepthFunc);
            GL20.glBlendEquationSeparate(blendRgb, blendAlpha);
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (hadDepth) {
               RenderSystem.enableDepthTest();
            } else {
               RenderSystem.disableDepthTest();
            }

            if (hadBlend) {
               RenderSystem.enableBlend();
            } else {
               RenderSystem.disableBlend();
            }
         }
      }
   }

   public int drawnPoints() {
      return this.drawnPoints;
   }

   public int drawnPages() {
      return this.drawnPages;
   }

   public int uploadedPages() {
      return this.uploadedPages;
   }

   public SurfaceSampler surfaceSampler() {
      return this.surfaceSampler;
   }

   public VhsPostProcessor vhs() {
      return this.vhs;
   }

   @Override
   public void close() {
      this.closePages();
      WorldImprints.closeRenderer();
      this.surfaceSampler.close();
      this.vhs.close();
   }

   private void closePages() {
      for (GpuPointPage page : this.pages) {
         page.close();
      }

      this.pages = new GpuPointPage[0];
      if (this.staging != null) {
         MemoryUtil.memFree(this.staging);
      }

      this.staging = null;
      this.memoryGeneration = -1L;
      this.drawnPoints = this.drawnPages = this.uploadedPages = 0;
   }
}
