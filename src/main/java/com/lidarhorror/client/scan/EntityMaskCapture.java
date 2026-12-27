package com.lidarhorror.client.scan;

import com.lidarhorror.client.render.RenderStateSnapshot;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public class EntityMaskCapture implements AutoCloseable {
   private static ShaderInstance shader;
   private final Map<RenderType, EntityMaskCapture.Batch> batches = new LinkedHashMap<>();
   private RenderTarget target;
   private VertexBuffer vertices;
   private static final VertexConsumer DROP = new EntityMaskCapture.MaskVertex(null, 0);

   public static void setShader(ShaderInstance loaded) {
      shader = loaded;
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public int capture(
      PerceptionColors.Frame frame,
      Vec3 origin,
      Matrix4f view,
      Matrix4f projection,
      float partialTick,
      RenderTarget main,
      RenderTarget translucent,
      RenderTarget items
   ) {
      if (shader == null) {
         throw new IllegalStateException("Entity ownership shader is not loaded");
      } else {
         Minecraft mc = Minecraft.getInstance();
         ShaderInstance previousShader = RenderSystem.getShader();
         int[] previousTextures = new int[3];

         for (int i = 0; i < previousTextures.length; i++) {
            previousTextures[i] = RenderSystem.getShaderTexture(i);
         }

         float[] previousColor = (float[])RenderSystem.getShaderColor().clone();
         Matrix4f previousTextureMatrix = new Matrix4f(RenderSystem.getTextureMatrix());
         boolean dither = GL11.glIsEnabled(3024);
         boolean var31 = false /* VF: Semaphore variable */;

         int var43;
         try {
            var31 = true;

            try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
               if (this.target == null) {
                  this.target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                  this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                  this.target.setFilterMode(9728);
               } else if (this.target.width != main.width || this.target.height != main.height) {
                  this.target.resize(main.width, main.height, Minecraft.ON_OSX);
                  this.target.setFilterMode(9728);
               }

               RenderSystem.disableScissor();
               RenderSystem.colorMask(true, true, true, true);
               RenderSystem.depthMask(true);
               this.target.clear(Minecraft.ON_OSX);
               this.target.bindWrite(true);
               GL11.glDisable(3024);

               for (EntityMaskCapture.Batch batch : this.batches.values()) {
                  batch.used = false;
               }

               for (int i = 0; i < frame.entities().size(); i++) {
                  Entity entity = frame.entities().get(i).entity();
                  EntityRenderer<? super Entity> renderer = mc.getEntityRenderDispatcher().getRenderer(entity);
                  Vec3 position = entity.getPosition(partialTick).subtract(origin).add(renderer.getRenderOffset(entity, partialTick));
                  PoseStack poses = new PoseStack();
                  poses.mulPoseMatrix(view);
                  poses.translate(position.x, position.y, position.z);
                  int id = i + 1;
                  MultiBufferSource output = typex -> {
                     if (typex.format() != DefaultVertexFormat.NEW_ENTITY && typex.format() != DefaultVertexFormat.BLOCK) {
                        return DROP;
                     } else {
                        EntityMaskCapture.Batch batchx = this.batches.computeIfAbsent(typex, key -> new EntityMaskCapture.Batch());
                        if (!batchx.used) {
                           batchx.builder.begin(typex.mode(), DefaultVertexFormat.POSITION_COLOR_TEX);
                           batchx.used = true;
                        }

                        return new EntityMaskCapture.MaskVertex(batchx.builder, id);
                     }
                  };
                  renderer.render(
                     entity,
                     Mth.lerp(partialTick, entity.yRotO, entity.getYRot()),
                     partialTick,
                     poses,
                     output,
                     mc.getEntityRenderDispatcher().getPackedLightCoords(entity, partialTick)
                  );
               }

               this.target.clear(Minecraft.ON_OSX);
               if (this.vertices == null) {
                  this.vertices = new VertexBuffer(Usage.DYNAMIC);
               }

               for (Entry<RenderType, EntityMaskCapture.Batch> entry : this.batches.entrySet()) {
                  EntityMaskCapture.Batch batch = entry.getValue();
                  if (batch.used) {
                     RenderedBuffer data = batch.builder.endOrDiscardIfEmpty();
                     if (data != null) {
                        RenderType type = entry.getKey();
                        type.setupRenderState();

                        try {
                           int texture = RenderSystem.getShaderTexture(0);
                           this.target.bindWrite(true);
                           RenderSystem.disableBlend();
                           RenderSystem.blendEquation(32774);
                           RenderSystem.enableDepthTest();
                           RenderSystem.depthFunc(515);
                           RenderSystem.depthMask(true);
                           RenderSystem.disableScissor();
                           RenderSystem.colorMask(true, true, true, true);
                           shader.setSampler("Sampler0", texture);
                           shader.setSampler("SceneDepth", main.getDepthTextureId());
                           shader.setSampler("TranslucentDepth", translucent == null ? main.getDepthTextureId() : translucent.getDepthTextureId());
                           shader.setSampler("ItemDepth", items == null ? main.getDepthTextureId() : items.getDepthTextureId());
                           shader.PROJECTION_MATRIX.set(projection);
                           shader.safeGetUniform("TextureMat").set(RenderSystem.getTextureMatrix());
                           this.vertices.bind();
                           this.vertices.upload(data);
                           shader.apply();
                           this.vertices.draw();
                           shader.clear();
                           VertexBuffer.unbind();
                        } finally {
                           type.clearRenderState();
                        }
                     }
                  }
               }

               var43 = this.target.getColorTextureId();
            }

            var31 = false;
         } finally {
            if (var31) {
               RenderSystem.setShader(() -> previousShader);

               for (int i = 0; i < previousTextures.length; i++) {
                  RenderSystem.setShaderTexture(i, previousTextures[i]);
               }

               RenderSystem.setShaderColor(previousColor[0], previousColor[1], previousColor[2], previousColor[3]);
               RenderSystem.setTextureMatrix(previousTextureMatrix);
               if (dither) {
                  GL11.glEnable(3024);
               } else {
                  GL11.glDisable(3024);
               }

               Iterator var53 = this.batches.values().iterator();

               while (true) {
                  if (!var53.hasNext()) {
                     ;
                  } else {
                     EntityMaskCapture.Batch batch = (EntityMaskCapture.Batch)var53.next();
                     if (batch.builder.building()) {
                        batch.builder.discard();
                     }
                  }
               }
            }
         }

         RenderSystem.setShader(() -> previousShader);

         for (int i = 0; i < previousTextures.length; i++) {
            RenderSystem.setShaderTexture(i, previousTextures[i]);
         }

         RenderSystem.setShaderColor(previousColor[0], previousColor[1], previousColor[2], previousColor[3]);
         RenderSystem.setTextureMatrix(previousTextureMatrix);
         if (dither) {
            GL11.glEnable(3024);
         } else {
            GL11.glDisable(3024);
         }

         for (EntityMaskCapture.Batch batch : this.batches.values()) {
            if (batch.builder.building()) {
               batch.builder.discard();
            }
         }

         return var43;
      }
   }

   @Override
   public void close() {
      if (this.target != null) {
         this.target.destroyBuffers();
      }

      if (this.vertices != null) {
         this.vertices.close();
      }

      this.target = null;
      this.vertices = null;

      for (EntityMaskCapture.Batch batch : this.batches.values()) {
         batch.builder.discard();
      }

      this.batches.clear();
   }

   private static final class Batch {
      final BufferBuilder builder = new BufferBuilder(16384);
      boolean used;
   }

   private static final class MaskVertex implements VertexConsumer {
      private final BufferBuilder output;
      private final int id;
      private double x;
      private double y;
      private double z;
      private float u;
      private float v;
      private int alpha = 255;

      MaskVertex(BufferBuilder output, int id) {
         this.output = output;
         this.id = id;
      }

      public VertexConsumer vertex(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         this.alpha = a;
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         this.u = u;
         this.v = v;
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         return this;
      }

      public void endVertex() {
         if (this.output != null) {
            this.output
               .vertex(this.x, this.y, this.z)
               .color(this.id >> 16 & 0xFF, this.id >> 8 & 0xFF, this.id & 0xFF, this.alpha)
               .uv(this.u, this.v)
               .endVertex();
         }

         this.alpha = 255;
      }

      public void defaultColor(int r, int g, int b, int a) {
         this.alpha = a;
      }

      public void unsetDefaultColor() {
         this.alpha = 255;
      }
   }
}
