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
         Minecraft mc = Minecraft.m_91087_();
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
                  this.target = new TextureTarget(main.f_83915_, main.f_83916_, true, Minecraft.f_91002_);
                  this.target.m_83931_(0.0F, 0.0F, 0.0F, 0.0F);
                  this.target.m_83936_(9728);
               } else if (this.target.f_83915_ != main.f_83915_ || this.target.f_83916_ != main.f_83916_) {
                  this.target.m_83941_(main.f_83915_, main.f_83916_, Minecraft.f_91002_);
                  this.target.m_83936_(9728);
               }

               RenderSystem.disableScissor();
               RenderSystem.colorMask(true, true, true, true);
               RenderSystem.depthMask(true);
               this.target.m_83954_(Minecraft.f_91002_);
               this.target.m_83947_(true);
               GL11.glDisable(3024);

               for (EntityMaskCapture.Batch batch : this.batches.values()) {
                  batch.used = false;
               }

               for (int i = 0; i < frame.entities().size(); i++) {
                  Entity entity = frame.entities().get(i).entity();
                  EntityRenderer<Entity> renderer = mc.m_91290_().m_114382_(entity);
                  Vec3 position = entity.m_20318_(partialTick).m_82546_(origin).m_82549_(renderer.m_7860_(entity, partialTick));
                  PoseStack poses = new PoseStack();
                  poses.m_252931_(view);
                  poses.m_85837_(position.f_82479_, position.f_82480_, position.f_82481_);
                  int id = i + 1;
                  MultiBufferSource output = typex -> {
                     if (typex.m_110508_() != DefaultVertexFormat.f_85812_ && typex.m_110508_() != DefaultVertexFormat.f_85811_) {
                        return DROP;
                     } else {
                        EntityMaskCapture.Batch batchx = this.batches.computeIfAbsent(typex, key -> new EntityMaskCapture.Batch());
                        if (!batchx.used) {
                           batchx.builder.m_166779_(typex.m_173186_(), DefaultVertexFormat.f_85818_);
                           batchx.used = true;
                        }

                        return new EntityMaskCapture.MaskVertex(batchx.builder, id);
                     }
                  };
                  renderer.m_7392_(
                     entity,
                     Mth.m_14179_(partialTick, entity.f_19859_, entity.m_146908_()),
                     partialTick,
                     poses,
                     output,
                     mc.m_91290_().m_114394_(entity, partialTick)
                  );
               }

               this.target.m_83954_(Minecraft.f_91002_);
               if (this.vertices == null) {
                  this.vertices = new VertexBuffer(Usage.DYNAMIC);
               }

               for (Entry<RenderType, EntityMaskCapture.Batch> entry : this.batches.entrySet()) {
                  EntityMaskCapture.Batch batch = entry.getValue();
                  if (batch.used) {
                     RenderedBuffer data = batch.builder.m_231168_();
                     if (data != null) {
                        RenderType type = entry.getKey();
                        type.m_110185_();

                        try {
                           int texture = RenderSystem.getShaderTexture(0);
                           this.target.m_83947_(true);
                           RenderSystem.disableBlend();
                           RenderSystem.blendEquation(32774);
                           RenderSystem.enableDepthTest();
                           RenderSystem.depthFunc(515);
                           RenderSystem.depthMask(true);
                           RenderSystem.disableScissor();
                           RenderSystem.colorMask(true, true, true, true);
                           shader.m_173350_("Sampler0", texture);
                           shader.m_173350_("SceneDepth", main.m_83980_());
                           shader.m_173350_("TranslucentDepth", translucent == null ? main.m_83980_() : translucent.m_83980_());
                           shader.m_173350_("ItemDepth", items == null ? main.m_83980_() : items.m_83980_());
                           shader.f_173309_.m_5679_(projection);
                           shader.m_173356_("TextureMat").m_5679_(RenderSystem.getTextureMatrix());
                           this.vertices.m_85921_();
                           this.vertices.m_231221_(data);
                           shader.m_173363_();
                           this.vertices.m_166882_();
                           shader.m_173362_();
                           VertexBuffer.m_85931_();
                        } finally {
                           type.m_110188_();
                        }
                     }
                  }
               }

               var43 = this.target.m_83975_();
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
                     if (batch.builder.m_85732_()) {
                        batch.builder.m_85730_();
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
            if (batch.builder.m_85732_()) {
               batch.builder.m_85730_();
            }
         }

         return var43;
      }
   }

   @Override
   public void close() {
      if (this.target != null) {
         this.target.m_83930_();
      }

      if (this.vertices != null) {
         this.vertices.close();
      }

      this.target = null;
      this.vertices = null;

      for (EntityMaskCapture.Batch batch : this.batches.values()) {
         batch.builder.m_85730_();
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

      public VertexConsumer m_5483_(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public VertexConsumer m_6122_(int r, int g, int b, int a) {
         this.alpha = a;
         return this;
      }

      public VertexConsumer m_7421_(float u, float v) {
         this.u = u;
         this.v = v;
         return this;
      }

      public VertexConsumer m_7122_(int u, int v) {
         return this;
      }

      public VertexConsumer m_7120_(int u, int v) {
         return this;
      }

      public VertexConsumer m_5601_(float x, float y, float z) {
         return this;
      }

      public void m_5752_() {
         if (this.output != null) {
            this.output
               .m_5483_(this.x, this.y, this.z)
               .m_6122_(this.id >> 16 & 0xFF, this.id >> 8 & 0xFF, this.id & 0xFF, this.alpha)
               .m_7421_(this.u, this.v)
               .m_5752_();
         }

         this.alpha = 255;
      }

      public void m_7404_(int r, int g, int b, int a) {
         this.alpha = a;
      }

      public void m_141991_() {
         this.alpha = 255;
      }
   }
}
