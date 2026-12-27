package com.lidarhorror.client.scan;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.AnomalySurfaceCapture;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.NegativeSpace;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.memory.SurfaceEraser;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.horror.HitAftereffect;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

public class SurfaceSampler implements AutoCloseable {
   public static final int GEOMETRY_COLOR = -522133249;
   public static final int MAX_SAMPLES = 65536;
   private static final int OUTPUT_WIDTH = 8192;
   private static final int OUTPUT_HEIGHT = 8;
   private static ShaderInstance shader;
   private static ShaderInstance sphereShader;
   private final SphereCapture sphere = new SphereCapture();
   private final SurfaceAreaCapture sphereArea = new SurfaceAreaCapture();
   private boolean sphereAllocated;
   private final Matrix4f sphereHudProjection = new Matrix4f();
   private final Matrix4f inverseViewProjection = new Matrix4f();
   private final SurfaceSampler.Readback[] readbacks = new SurfaceSampler.Readback[]{
      new SurfaceSampler.Readback(), new SurfaceSampler.Readback(), new SurfaceSampler.Readback()
   };
   private final EntityMaskCapture entityMask = new EntityMaskCapture();
   private final AnomalySurfaceCapture anomalySurface = new AnomalySurfaceCapture();
   private FloatBuffer samples;
   private int framebuffer;
   private int texture;
   private int vao;
   private int vbo;
   private int head;
   private int queued;
   private long submittedSamples;
   private long acceptedSamples;
   private long submittedFrames;

   public Matrix4f sphereHudProjection() {
      return this.sphereHudProjection;
   }

   public SphereCapture sphereCapture() {
      return this.sphere;
   }

   public static void setShader(ShaderInstance loaded) {
      shader = loaded;
      PerceptionColors.reload();
      HiddenBlockColors.reload();
   }

   public static void setSphereShader(ShaderInstance loaded) {
      sphereShader = loaded;
   }

   public void capture(RenderLevelStageEvent event, Matrix4f view) {
      LidarClient client = LidarClient.INSTANCE;
      boolean deflected = HitAftermath.code() == HitAftereffect.WRONG_DIRECTION.code;
      boolean prepared = true;
      if (deflected) {
         try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
            prepared = this.sphere.prepareDeflected(event.getCamera().getPosition());
         }

         this.sphereAllocated = true;
      }

      prepared &= NegativeSpace.prepare();
      client.sensorPreparing(!prepared);
      boolean held = client.updateScanInput();
      if (!NegativeSpace.prepare()) {
         client.holdAcquisition();
         prepared = false;
      }

      this.poll(client.memory(), client.epoch(), held);
      HitAftermath.frame();
      NegativeSpace.apply();
      boolean redirect = HitAftermath.redirecting();
      if (!client.isSphereScan() && !deflected && this.sphereAllocated) {
         this.sphere.close();
         this.sphereArea.close();
         this.sphereAllocated = false;
      }

      if (client.sweepEmissionComplete() && this.queued == 0) {
         client.finishSweep();
      } else if (prepared && client.canEmit() && shader != null && this.queued != this.readbacks.length) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.getMainRenderTarget();

         try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
            if (this.samples == null) {
               this.initialize();
            }

            RenderTarget translucent = Minecraft.useShaderTransparency() ? event.getLevelRenderer().getTranslucentTarget() : null;
            RenderTarget items = Minecraft.useShaderTransparency() ? event.getLevelRenderer().getItemEntityTarget() : null;
            Vec3 origin = event.getCamera().getPosition();
            PerceptionColors.Frame colors = PerceptionColors.capture(client.upgrades(), event.getPartialTick(), origin, client.range());
            if (client.isSphereScan() || redirect) {
               this.sphereHudProjection.set(event.getProjectionMatrix()).mul(view);
               this.sphereAllocated = true;
               this.sphere.capture(origin, event.getPartialTick(), colors, 63);
               if (client.isSphereScan() && !this.sphereArea.ready(client.epoch())) {
                  client.sphereSurfaces(this.sphereArea.prepare(this.sphere, client.range(), client.epoch()));
                  client.spherePrepared();
               }

               int count = client.writeSamples(this.samples, event.getProjectionMatrix(), main.width, main.height);
               if (count == 0) {
                  return;
               }

               this.inverseViewProjection.set(event.getProjectionMatrix()).mul(view).invert();
               this.captureSphere(count, client, origin, colors, redirect);
               return;
            }

            int count = client.writeSamples(this.samples, event.getProjectionMatrix(), main.width, main.height);
            if (count == 0) {
               return;
            }

            boolean useEntityMask = colors.tier() == 1 || colors.tier() == 2;
            int maskTexture;
            if (useEntityMask) {
               maskTexture = this.entityMask.capture(colors, origin, view, event.getProjectionMatrix(), event.getPartialTick(), main, translucent, items);
            } else {
               this.entityMask.close();
               maskTexture = main.getColorTextureId();
            }

            int anomalyTexture = this.anomalySurface.capture(origin, view, event.getProjectionMatrix(), main.width, main.height, colors.tier());
            if (anomalyTexture == 0) {
               this.anomalySurface.releaseTarget();
            }

            BufferUploader.invalidate();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableScissor();
            RenderSystem.colorMask(true, true, true, true);
            GL11.glEnable(34370);
            GlStateManager._glBindFramebuffer(36160, this.framebuffer);
            RenderSystem.viewport(0, 0, 8192, 8);
            GlStateManager._glBindVertexArray(this.vao);
            GlStateManager._glBindBuffer(34962, this.vbo);
            GL15.glBufferData(34962, this.samples, 35040);
            this.inverseViewProjection.set(event.getProjectionMatrix()).mul(view).invert();
            shader.safeGetUniform("InverseViewProjection").set(this.inverseViewProjection);
            shader.safeGetUniform("InputSize").set((float)main.width, (float)main.height);
            shader.safeGetUniform("OutputWidth").set(8192.0F);
            shader.safeGetUniform("OutputHeight").set(8.0F);
            shader.safeGetUniform("MaxRange").set((float)client.range());
            shader.setSampler("SceneDepth", main.getDepthTextureId());
            shader.setSampler("TranslucentDepth", translucent == null ? main.getDepthTextureId() : translucent.getDepthTextureId());
            shader.setSampler("ItemDepth", items == null ? main.getDepthTextureId() : items.getDepthTextureId());
            shader.setSampler("SceneColor", main.getColorTextureId());
            shader.setSampler("TranslucentColor", translucent == null ? main.getColorTextureId() : translucent.getColorTextureId());
            shader.setSampler("ItemColor", items == null ? main.getColorTextureId() : items.getColorTextureId());
            shader.safeGetUniform("CaptureColor").set(colors.tier() == 3 ? 1 : 0);
            shader.setSampler("EntityMask", maskTexture);
            shader.safeGetUniform("EntityMaskEnabled").set(useEntityMask ? 1 : 0);
            shader.setSampler("AnomalySurface", anomalyTexture == 0 ? main.getColorTextureId() : anomalyTexture);
            shader.safeGetUniform("AnomalyEnabled").set(anomalyTexture == 0 ? 0 : 1);
            shader.apply();
            GL11.glDrawArrays(0, 0, count);
            shader.clear();
            SurfaceSampler.Readback slot = this.readbacks[(this.head + this.queued) % this.readbacks.length];
            GL15.glBindBuffer(35051, slot.pbo);
            GL11.glPixelStorei(3333, 1);
            GL11.glPixelStorei(3330, 0);
            GL11.glPixelStorei(3332, 0);
            GL11.glPixelStorei(3331, 0);
            readPixels(count);
            slot.fence = GL32.glFenceSync(37143, 0);
            slot.count = count;
            slot.epoch = client.epoch();
            slot.origin = origin;
            slot.shutterSeconds = client.memory().shutterSeconds();
            slot.colors = colors;
            slot.faces = this.anomalySurface.faceProjections();
            slot.negatives = HorrorClient.INSTANCE.negativeSources();
            slot.sphereStripe = Double.NaN;
            slot.deflectedSphere = false;
            slot.captureEffects();
            this.queued++;
            this.submittedSamples += count;
            this.submittedFrames++;
         }
      }
   }

   private void captureSphere(int count, LidarClient client, Vec3 origin, PerceptionColors.Frame colors, boolean redirect) {
      if (sphereShader == null) {
         throw new IllegalStateException("360 gather shader unavailable");
      } else {
         BufferUploader.invalidate();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.disableCull();
         RenderSystem.disableScissor();
         RenderSystem.colorMask(true, true, true, true);
         GL11.glEnable(34370);
         GlStateManager._glBindFramebuffer(36160, this.framebuffer);
         RenderSystem.viewport(0, 0, 8192, 8);
         GlStateManager._glBindVertexArray(this.vao);
         GlStateManager._glBindBuffer(34962, this.vbo);
         GL15.glBufferData(34962, this.samples, 35040);
         sphereShader.setSampler("SphereScene", this.sphere.sceneTexture());
         sphereShader.setSampler("SphereHidden", this.sphere.hiddenTexture());
         sphereShader.setSampler("SphereWeights", client.isSphereScan() ? this.sphereArea.texture() : this.sphere.factorTexture());
         sphereShader.safeGetUniform("Weighted").set(client.isSphereScan() && this.sphereArea.weighted() ? 1 : 0);
         sphereShader.safeGetUniform("ScreenSamples").set(client.isSphereScan() ? 0 : 1);
         sphereShader.safeGetUniform("InverseViewProjection").set(this.inverseViewProjection);
         RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
         sphereShader.safeGetUniform("InputSize").set((float)main.width, (float)main.height);
         HitAftermath.redirectUniforms(sphereShader, origin);
         sphereShader.safeGetUniform("OutputWidth").set(8192.0F);
         sphereShader.safeGetUniform("OutputHeight").set(8.0F);
         sphereShader.safeGetUniform("MaxRange").set((float)client.range());
         sphereShader.apply();
         GL11.glDrawArrays(0, 0, count);
         sphereShader.clear();
         SurfaceSampler.Readback slot = this.readbacks[(this.head + this.queued) % this.readbacks.length];
         GL15.glBindBuffer(35051, slot.pbo);
         GL11.glPixelStorei(3333, 1);
         GL11.glPixelStorei(3330, 0);
         GL11.glPixelStorei(3332, 0);
         GL11.glPixelStorei(3331, 0);
         readPixels(count);
         slot.fence = GL32.glFenceSync(37143, 0);
         slot.count = count;
         slot.epoch = client.epoch();
         slot.origin = origin;
         slot.shutterSeconds = client.memory().shutterSeconds();
         slot.colors = colors;
         slot.faces = this.sphere.faces();
         slot.negatives = HorrorClient.INSTANCE.negativeSources();
         slot.sphereStripe = client.isSphereScan() ? client.sphereStripeY() : Double.NaN;
         slot.deflectedSphere = redirect && client.isSphereScan();
         slot.captureEffects();
         this.queued++;
         this.submittedSamples += count;
         this.submittedFrames++;
      }
   }

   private static void readPixels(int count) {
      GL11.glReadPixels(0, 0, Math.min(count, 8192), (count + 8192 - 1) / 8192, 6408, 5126, 0L);
   }

   private void initialize() {
      this.samples = MemoryUtil.memAllocFloat(196608);
      this.framebuffer = GL30.glGenFramebuffers();
      this.texture = GlStateManager._genTexture();
      RenderSystem.bindTexture(this.texture);
      GL11.glTexImage2D(3553, 0, 34836, 8192, 8, 0, 6408, 5126, 0L);
      GL11.glTexParameteri(3553, 10241, 9728);
      GL11.glTexParameteri(3553, 10240, 9728);
      GlStateManager._glBindFramebuffer(36160, this.framebuffer);
      GL30.glFramebufferTexture2D(36160, 36064, 3553, this.texture, 0);
      GL11.glDrawBuffer(36064);
      GL11.glReadBuffer(36064);
      if (GL30.glCheckFramebufferStatus(36160) != 36053) {
         throw new IllegalStateException("LIDAR surface sampler framebuffer is incomplete");
      } else {
         this.vao = GL30.glGenVertexArrays();
         this.vbo = GL15.glGenBuffers();
         GlStateManager._glBindVertexArray(this.vao);
         GlStateManager._glBindBuffer(34962, this.vbo);
         DefaultVertexFormat.POSITION.setupBufferState();

         for (SurfaceSampler.Readback slot : this.readbacks) {
            slot.pbo = GL15.glGenBuffers();
            GL15.glBindBuffer(35051, slot.pbo);
            GL15.glBufferData(35051, 1048576L, 35041);
         }
      }
   }

   private void poll(PointMemory memory, long epoch, boolean held) {
      if (this.queued != 0) {
         int oldPackBuffer = GL11.glGetInteger(35053);

         try {
            while (this.queued > 0) {
               SurfaceSampler.Readback slot = this.readbacks[this.head];
               int status = GL32.glClientWaitSync(slot.fence, 0, 0L);
               if (status == 37147) {
                  break;
               }

               if (status == 37149) {
                  throw new IllegalStateException("LIDAR GPU readback fence failed");
               }

               if (held && epoch == slot.epoch && (!HitAftermath.reversing() || slot.eraser != null)) {
                  if (Double.isFinite(slot.sphereStripe)) {
                     LidarClient.INSTANCE.sphereStripeRead(slot.sphereStripe);
                  }

                  GL15.glBindBuffer(35051, slot.pbo);
                  ByteBuffer bytes = GL30.glMapBufferRange(35051, 0L, slot.count * 16L, 1);
                  if (bytes == null) {
                     throw new IllegalStateException("LIDAR GPU readback mapping failed");
                  }

                  try {
                     bytes.order(ByteOrder.nativeOrder());
                     long acceptedBefore = this.acceptedSamples;
                     double directionSum = 0.0;
                     int directionCount = 0;

                     for (int i = 0; i < slot.count; i++) {
                        float x = bytes.getFloat();
                        float y = bytes.getFloat();
                        float z = bytes.getFloat();
                        float valid = bytes.getFloat();
                        if (valid != 0.0F && Float.isFinite(valid) && Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z)) {
                           if (slot.deflectedSphere) {
                              directionSum += y / Math.sqrt(x * x + y * y + z * z);
                              directionCount++;
                           }

                           int dropout = i * -1640531527 + slot.effectSeed;
                           dropout ^= dropout >>> 16;
                           if (!(slot.dropRate > 0.0F) || !((dropout & 65535) / 65536.0F < slot.dropRate)) {
                              double worldX = slot.origin.x + x;
                              double worldY = slot.origin.y + y;
                              double worldZ = slot.origin.z + z;
                              if (slot.eraser != null) {
                                 slot.eraser.hit(worldX, worldY, worldZ);
                              } else if (valid < -8000000.0F) {
                                 int source = (int)(-valid) - 8000000;
                                 HorrorClient horror = HorrorClient.INSTANCE;
                                 if (horror.allowCaptured(source)) {
                                    AnomalyFaceColors.Projection face = slot.faces.get(source);
                                    int color = face == null ? horror.sourceColor(source) : face.color(worldX, worldY, worldZ, horror.sourceColor(source));
                                    if (slot.negatives.contains(source)) {
                                       NegativeSpace.hit(source, slot.origin, worldX, worldY, worldZ);
                                    } else {
                                       memory.addTagged(worldX, worldY, worldZ, color, slot.shutterSeconds, source);
                                       horror.recordHit(source);
                                       this.acceptedSamples++;
                                    }
                                 }
                              } else if (valid < -4000000.0F) {
                                 int code = (int)(-valid) - 4000000;
                                 MemoryEffects.capture(
                                    memory,
                                    slot.origin,
                                    worldX,
                                    worldY,
                                    worldZ,
                                    HiddenBlockColors.resolve(code, slot.colors.tier(), worldX, worldY, worldZ),
                                    slot.shutterSeconds
                                 );
                                 this.acceptedSamples++;
                              } else {
                                 int color = valid < 0.0F
                                    ? PerceptionColors.entityColor(slot.colors, (int)(-valid))
                                    : PerceptionColors.resolve(slot.colors, slot.origin, worldX, worldY, worldZ, (int)valid - 1);
                                 MemoryEffects.capture(memory, slot.origin, worldX, worldY, worldZ, color, slot.shutterSeconds);
                                 this.acceptedSamples++;
                              }
                           }
                        }
                     }

                     if (slot.deflectedSphere && directionCount > 0) {
                        clientStripe(directionSum / directionCount);
                     }

                     HitAftermath.samples(slot.effectSource, (int)(this.acceptedSamples - acceptedBefore));
                  } finally {
                     GL15.glUnmapBuffer(35051);
                  }
               }

               GL32.glDeleteSync(slot.fence);
               slot.fence = 0L;
               slot.origin = null;
               slot.colors = null;
               slot.faces = Map.of();
               if (slot.eraser != null) {
                  slot.eraser.release();
               }

               slot.eraser = null;
               this.head = (this.head + 1) % this.readbacks.length;
               this.queued--;
            }
         } finally {
            GL15.glBindBuffer(35051, oldPackBuffer);
         }
      }
   }

   private static void clientStripe(double y) {
      LidarClient.INSTANCE.sphereStripeRead(y);
   }

   public long submittedSamples() {
      return this.submittedSamples;
   }

   public long acceptedSamples() {
      return this.acceptedSamples;
   }

   public long submittedFrames() {
      return this.submittedFrames;
   }

   @Override
   public void close() {
      this.sphere.close();
      this.sphereArea.close();
      this.sphereAllocated = false;
      this.anomalySurface.close();
      this.entityMask.close();

      for (SurfaceSampler.Readback slot : this.readbacks) {
         if (slot.fence != 0L) {
            GL32.glDeleteSync(slot.fence);
         }

         if (slot.pbo != 0) {
            GL15.glDeleteBuffers(slot.pbo);
         }

         slot.fence = 0L;
         slot.pbo = 0;
         slot.origin = null;
         slot.colors = null;
         slot.faces = Map.of();
         if (slot.eraser != null) {
            slot.eraser.release();
         }

         slot.eraser = null;
      }

      if (this.vbo != 0) {
         GL15.glDeleteBuffers(this.vbo);
      }

      if (this.vao != 0) {
         GL30.glDeleteVertexArrays(this.vao);
      }

      if (this.texture != 0) {
         GlStateManager._deleteTexture(this.texture);
      }

      if (this.framebuffer != 0) {
         GL30.glDeleteFramebuffers(this.framebuffer);
      }

      if (this.samples != null) {
         MemoryUtil.memFree(this.samples);
      }

      this.samples = null;
      this.framebuffer = this.texture = this.vao = this.vbo = this.head = this.queued = 0;
      this.submittedSamples = this.acceptedSamples = this.submittedFrames = 0L;
   }

   private static final class Readback {
      SurfaceEraser eraser;
      int effectSource;
      int effectSeed;
      float dropRate;
      boolean deflectedSphere;
      int pbo;
      int count;
      long fence;
      long epoch;
      double shutterSeconds;
      double sphereStripe = Double.NaN;
      Vec3 origin;
      PerceptionColors.Frame colors;
      Map<Integer, AnomalyFaceColors.Projection> faces = Map.of();
      Set<Integer> negatives = Set.of();

      void captureEffects() {
         this.eraser = HitAftermath.eraser();
         if (this.eraser != null) {
            this.eraser.retain();
         }

         this.effectSource = HitAftermath.source();
         this.dropRate = HitAftermath.dropRate();
         this.effectSeed = (int)(this.epoch * 12345L + Minecraft.getInstance().level.getGameTime());
      }
   }
}
