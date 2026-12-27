package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.scan.HiddenBlockSurface;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import com.lidarhorror.world.GhostMaterial;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public class AnomalySurfaceCapture implements AutoCloseable {
   private static ShaderInstance shader;
   private RenderTarget target;
   private int vao;
   private int vbo;
   private FloatBuffer staging;
   private int stagingSize;
   private final HiddenBlockSurface hiddenBlocks = new HiddenBlockSurface();
   private final Map<AnomalySurfaceCapture.Key, AnomalyGeometry.Mesh> cache = new LinkedHashMap<AnomalySurfaceCapture.Key, AnomalyGeometry.Mesh>(
      16, 0.75F, true
   ) {
      @Override
      protected boolean removeEldestEntry(Entry<AnomalySurfaceCapture.Key, AnomalyGeometry.Mesh> item) {
         return this.size() > 32;
      }
   };
   private Map<Integer, AnomalyFaceColors.Projection> faceProjections = Map.of();

   public static void setShader(ShaderInstance loaded) {
      shader = loaded;
      AnomalyFaceColors.reload();
   }

   public boolean available() {
      return shader != null;
   }

   public boolean hasTarget() {
      return this.target != null;
   }

   public Map<Integer, AnomalyFaceColors.Projection> faceProjections() {
      return this.faceProjections;
   }

   public int capture(Vec3 origin, Matrix4f view, Matrix4f projection, int width, int height, int perception) {
      this.faceProjections = Map.of();
      Minecraft mc = Minecraft.getInstance();
      if (shader != null && mc.level != null) {
         HiddenBlockSurface.Mesh blocks = this.hiddenBlocks.prepare(mc.level, origin, LidarClient.INSTANCE.range());
         List<HitAftermath.ScanMesh> aftermath = HitAftermath.meshes(origin);
         if (!HorrorClient.INSTANCE.hasManifestations() && blocks.materials().isEmpty() && aftermath.isEmpty()) {
            return 0;
         } else {
            boolean reference = perception == 3 && AnomalyFaceColors.available();
            HashMap<Integer, AnomalyFaceColors.Projection> projections = new HashMap<>();
            if (this.target == null || this.target.width != width || this.target.height != height) {
               if (this.target != null) {
                  this.target.destroyBuffers();
               }

               this.target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
               RenderSystem.bindTexture(this.target.getColorTextureId());
               GL11.glTexImage2D(3553, 0, 34836, width, height, 0, 6408, 5126, 0L);
               this.target.setFilterMode(9728);
               this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            }

            RenderSystem.disableScissor();
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(true);
            this.target.clear(Minecraft.ON_OSX);
            this.target.bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.disableCull();
            RenderSystem.disableBlend();
            BufferUploader.invalidate();
            if (this.vao == 0) {
               this.vao = GL30.glGenVertexArrays();
               this.vbo = GL15.glGenBuffers();
               GlStateManager._glBindVertexArray(this.vao);
               GlStateManager._glBindBuffer(34962, this.vbo);
               DefaultVertexFormat.POSITION.setupBufferState();
            } else {
               GlStateManager._glBindVertexArray(this.vao);
               GlStateManager._glBindBuffer(34962, this.vbo);
            }

            shader.MODEL_VIEW_MATRIX.set(view);
            shader.PROJECTION_MATRIX.set(projection);

            for (Entry<Integer, float[]> part : blocks.materials().entrySet()) {
               float[] vertices = part.getValue();
               this.prepareStaging(vertices.length);

               for (int i = 0; i < vertices.length; i += 3) {
                  this.staging
                     .put((float)(vertices[i] + blocks.origin().x - origin.x))
                     .put((float)(vertices[i + 1] + blocks.origin().y - origin.y))
                     .put((float)(vertices[i + 2] + blocks.origin().z - origin.z));
               }

               this.staging.flip();
               GL15.glBufferData(34962, this.staging, 35040);
               shader.safeGetUniform("SourceId").set((float)(-part.getKey()));
               shader.safeGetUniform("Density").set(part.getKey() % 64 == GhostMaterial.GLASS.code ? 0.28F : 1.0F);
               shader.safeGetUniform("ClipBottom").set(-1000000.0F);
               shader.safeGetUniform("ClipTop").set(1000000.0F);
               shader.apply();
               RenderSystem.disableBlend();
               GL11.glDrawArrays(4, 0, vertices.length / 3);
               shader.clear();
            }

            for (Manifestation form : HorrorClient.INSTANCE.visible()) {
               boolean referencePart = reference && HorrorClient.INSTANCE.sourceColor(form.id()) == -16776961;
               AnomalySurfaceCapture.Key key = new AnomalySurfaceCapture.Key(form.form(), form.meshHeight(), form.seed(), referencePart);
               AnomalyGeometry.Mesh mesh = this.cache.computeIfAbsent(key, k -> AnomalyGeometry.build(k.form, k.height, k.seed, 0.0F, k.reference));
               if (referencePart && mesh.face() != null) {
                  projections.put(form.id(), AnomalyFaceColors.Projection.of(form, mesh.face()));
               }

               float[] vertices = mesh.vertices();
               this.prepareStaging(vertices.length);
               double yaw = Math.toRadians(form.yaw());
               double cos = Math.cos(yaw);
               double sin = Math.sin(yaw);
               double x = form.x() - origin.x;
               double y = form.y() + form.modelOffsetY() - origin.y;
               double z = form.z() - origin.z;

               for (int i = 0; i < vertices.length; i += 3) {
                  this.staging.put((float)(x + vertices[i] * cos - vertices[i + 2] * sin));
                  this.staging.put((float)(y + vertices[i + 1]));
                  this.staging.put((float)(z + vertices[i] * sin + vertices[i + 2] * cos));
               }

               this.staging.flip();
               GL15.glBufferData(34962, this.staging, 35040);
               shader.safeGetUniform("SourceId").set((float)form.id());
               shader.safeGetUniform("Density").set(form.density());
               shader.safeGetUniform("ClipBottom").set((float)(form.clipBottom() - origin.y));
               shader.safeGetUniform("ClipTop").set((float)(form.clipTop() - origin.y));
               shader.apply();
               RenderSystem.disableBlend();
               GL11.glDrawArrays(4, 0, vertices.length / 3);
               shader.clear();
            }

            for (HitAftermath.ScanMesh part : aftermath) {
               float[] vertices = part.mesh().vertices();
               this.prepareStaging(vertices.length);
               double yaw = Math.toRadians(part.yaw());
               double cos = Math.cos(yaw);
               double sin = Math.sin(yaw);
               Vec3 at = part.position().subtract(origin);

               for (int i = 0; i < vertices.length; i += 3) {
                  this.staging
                     .put((float)(at.x + vertices[i] * cos - vertices[i + 2] * sin))
                     .put((float)(at.y + vertices[i + 1]))
                     .put((float)(at.z + vertices[i] * sin + vertices[i + 2] * cos));
               }

               this.staging.flip();
               GL15.glBufferData(34962, this.staging, 35040);
               shader.safeGetUniform("SourceId").set((float)part.source());
               shader.safeGetUniform("Density").set(1.0F);
               shader.safeGetUniform("ClipBottom").set((float)(part.bottom() - origin.y));
               shader.safeGetUniform("ClipTop").set((float)(part.top() - origin.y));
               shader.apply();
               RenderSystem.disableBlend();
               GL11.glDrawArrays(4, 0, vertices.length / 3);
               shader.clear();
            }

            this.faceProjections = Map.copyOf(projections);
            return this.target.getColorTextureId();
         }
      } else {
         return 0;
      }
   }

   private void prepareStaging(int size) {
      if (this.stagingSize < size) {
         if (this.staging != null) {
            MemoryUtil.memFree(this.staging);
         }

         this.staging = MemoryUtil.memAllocFloat(size);
         this.stagingSize = size;
      }

      this.staging.clear();
   }

   public void releaseTarget() {
      if (this.target != null) {
         this.target.destroyBuffers();
      }

      this.target = null;
   }

   @Override
   public void close() {
      this.releaseTarget();
      this.hiddenBlocks.clear();
      if (this.vao != 0) {
         GL30.glDeleteVertexArrays(this.vao);
      }

      if (this.vbo != 0) {
         GL15.glDeleteBuffers(this.vbo);
      }

      this.vao = this.vbo = 0;
      if (this.staging != null) {
         MemoryUtil.memFree(this.staging);
      }

      this.staging = null;
      this.stagingSize = 0;
      this.cache.clear();
      this.faceProjections = Map.of();
   }

   private record Key(ManifestationForm form, float height, long seed, boolean reference) {
   }
}
