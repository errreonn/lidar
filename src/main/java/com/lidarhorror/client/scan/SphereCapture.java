package com.lidarhorror.client.scan;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.AnomalySurfaceCapture;
import com.lidarhorror.client.horror.HitAftermath;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public class SphereCapture implements AutoCloseable {
   public static final int FACE_SIZE = 512;
   private static ShaderInstance shader;
   private static final float[][] DIRECTIONS = new float[][]{
      {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, -1.0F}
   };
   private final List<SphereCapture.Batch> terrain = new ArrayList<>();
   private final List<BlockPos> blockEntities = new ArrayList<>();
   private final Map<SphereCapture.Key, SphereCapture.Batch> moving = new LinkedHashMap<>();
   private final AnomalySurfaceCapture anomalies = new AnomalySurfaceCapture();
   private RenderTarget scene;
   private RenderTarget hidden;
   private RenderTarget factors;
   private Vec3 terrainOrigin = Vec3.f_82478_;
   private Iterator<BlockPos> buildingPositions;
   private final Map<SphereCapture.Key, SphereCapture.Batch> buildingBatches = new LinkedHashMap<>();
   private final List<BlockPos> buildingBlockEntities = new ArrayList<>();
   private Vec3 buildingOrigin;
   private int buildingRadius;
   private boolean terrainReady;
   private int deflectedBuilds;
   private long maxPreparationNanos;
   private long epoch = Long.MIN_VALUE;
   private Map<Integer, AnomalyFaceColors.Projection> faces = Map.of();

   public int deflectedBuilds() {
      return this.deflectedBuilds;
   }

   public double maxPreparationMillis() {
      return this.maxPreparationNanos / 1000000.0;
   }

   public static void setShader(ShaderInstance loaded) {
      shader = loaded;
   }

   public int sceneTexture() {
      return this.scene.m_83975_();
   }

   public int hiddenTexture() {
      return this.hidden.m_83975_();
   }

   public int factorTexture() {
      return this.factors.m_83975_();
   }

   public Map<Integer, AnomalyFaceColors.Projection> faces() {
      return this.faces;
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void capture(Vec3 origin, float partialTick, PerceptionColors.Frame colors, int faceMask) {
      if (shader == null) {
         throw new IllegalStateException("360 scene shader unavailable");
      } else {
         Minecraft mc = Minecraft.m_91087_();
         ShaderInstance oldShader = RenderSystem.getShader();
         int[] oldTextures = new int[12];

         for (int i = 0; i < oldTextures.length; i++) {
            oldTextures[i] = RenderSystem.getShaderTexture(i);
         }

         float[] oldColor = (float[])RenderSystem.getShaderColor().clone();
         Matrix4f oldTextureMatrix = new Matrix4f(RenderSystem.getTextureMatrix());
         boolean var26 = false /* VF: Semaphore variable */;

         try {
            var26 = true;

            try (RenderStateSnapshot i = new RenderStateSnapshot()) {
               if (this.scene == null) {
                  this.scene = target(true);
                  this.hidden = target(false);
                  this.factors = target(true);
                  RenderSystem.bindTexture(this.factors.m_83975_());
                  GL11.glTexImage2D(3553, 0, 33326, this.factors.f_83915_, this.factors.f_83916_, 0, 6403, 5126, 0L);
               }

               boolean preparing = this.epoch != LidarClient.INSTANCE.epoch();
               if (preparing) {
                  if (!HitAftermath.redirecting()) {
                     this.buildTerrain(origin);
                  }

                  this.epoch = LidarClient.INSTANCE.epoch();
               }

               this.buildMoving(origin, partialTick, colors);
               RenderSystem.disableScissor();
               RenderSystem.depthMask(true);
               RenderSystem.colorMask(true, true, true, true);
               this.scene.m_83954_(Minecraft.f_91002_);
               this.hidden.m_83954_(Minecraft.f_91002_);
               if (preparing) {
                  this.factors.m_83954_(Minecraft.f_91002_);
               }

               Matrix4f projection = new Matrix4f().perspective((float) (Math.PI / 2), 1.0F, 0.02F, (float)LidarClient.INSTANCE.range() + 2.0F);
               HashMap<Integer, AnomalyFaceColors.Projection> faceColors = new HashMap<>();

               for (int face = 0; face < 6; face++) {
                  if ((faceMask & 1 << face) != 0) {
                     float[] d = DIRECTIONS[face];
                     Matrix4f view = new Matrix4f()
                        .lookAt(0.0F, 0.0F, 0.0F, d[0], d[1], d[2], 0.0F, face != 2 && face != 3 ? 1.0F : 0.0F, face == 2 ? -1.0F : (face == 3 ? 1.0F : 0.0F));
                     int x = face % 3 * 512;
                     int y = face / 3 * 512;

                     for (SphereCapture.Batch batch : this.terrain) {
                        this.draw(batch, view, projection, this.terrainOrigin.m_82546_(origin), colors.tier(), x, y, false);
                     }

                     for (SphereCapture.Batch batch : this.moving.values()) {
                        if (batch.used) {
                           this.draw(batch, view, projection, Vec3.f_82478_, colors.tier(), x, y, false);
                        }
                     }

                     if (preparing) {
                        for (SphereCapture.Batch batchx : this.terrain) {
                           this.draw(batchx, view, projection, this.terrainOrigin.m_82546_(origin), colors.tier(), x, y, true);
                        }

                        for (SphereCapture.Batch batchx : this.moving.values()) {
                           if (batchx.used) {
                              this.draw(batchx, view, projection, Vec3.f_82478_, colors.tier(), x, y, true);
                           }
                        }
                     }

                     int hiddenTexture = this.anomalies.capture(origin, view, projection, 512, 512, colors.tier());
                     if (hiddenTexture != 0) {
                        faceColors.putAll(this.anomalies.faceProjections());
                        RenderSystem.bindTexture(this.hidden.m_83975_());
                        GL11.glCopyTexSubImage2D(3553, 0, x, y, 0, 0, 512, 512);
                     }
                  }
               }

               this.faces = Map.copyOf(faceColors);
            }

            var26 = false;
         } finally {
            if (var26) {
               RenderSystem.setShader(() -> oldShader);

               for (int i = 0; i < oldTextures.length; i++) {
                  RenderSystem.setShaderTexture(i, oldTextures[i]);
               }

               RenderSystem.setShaderColor(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
               RenderSystem.setTextureMatrix(oldTextureMatrix);
            }
         }

         RenderSystem.setShader(() -> oldShader);

         for (int i = 0; i < oldTextures.length; i++) {
            RenderSystem.setShaderTexture(i, oldTextures[i]);
         }

         RenderSystem.setShaderColor(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
         RenderSystem.setTextureMatrix(oldTextureMatrix);
      }
   }

   private static RenderTarget target(boolean depth) {
      TextureTarget target = new TextureTarget(1536, 1024, depth, Minecraft.f_91002_);
      RenderSystem.bindTexture(target.m_83975_());
      GL11.glTexImage2D(3553, 0, 34836, target.f_83915_, target.f_83916_, 0, 6408, 5126, 0L);
      target.m_83936_(9728);
      target.m_83931_(0.0F, 0.0F, 0.0F, 0.0F);
      return target;
   }

   public boolean prepareDeflected(Vec3 origin) {
      if (this.terrainReady && this.terrainOrigin.m_82557_(origin) < 16.0) {
         return true;
      } else {
         if (this.buildingPositions == null) {
            this.beginTerrain(origin);
            this.deflectedBuilds++;
         }

         long start = System.nanoTime();
         this.stepTerrain(start + 2000000L);
         this.maxPreparationNanos = Math.max(this.maxPreparationNanos, System.nanoTime() - start);
         return this.terrainReady;
      }
   }

   private void beginTerrain(Vec3 origin) {
      this.buildingOrigin = origin;
      this.buildingRadius = Mth.m_14165_(LidarClient.INSTANCE.range()) + 1;
      BlockPos center = BlockPos.m_274446_(origin);
      this.buildingPositions = BlockPos.m_121940_(
            center.m_7918_(-this.buildingRadius, -this.buildingRadius, -this.buildingRadius),
            center.m_7918_(this.buildingRadius, this.buildingRadius, this.buildingRadius)
         )
         .iterator();
   }

   private void buildTerrain(Vec3 origin) {
      if (this.buildingPositions != null) {
         this.buildingBatches.values().forEach(SphereCapture.Batch::close);
         this.buildingBatches.clear();
         this.buildingBlockEntities.clear();
      }

      this.beginTerrain(origin);
      this.stepTerrain(Long.MAX_VALUE);
   }

   private void stepTerrain(long deadline) {
      Minecraft mc = Minecraft.m_91087_();
      ClientLevel level = mc.f_91073_;
      BlockRenderDispatcher dispatcher = mc.m_91289_();
      Vec3 origin = this.buildingOrigin;
      int radius = this.buildingRadius;
      RandomSource random = RandomSource.m_216327_();
      ModelBlockRenderer.m_111000_();

      try {
         int count = 0;

         while (this.buildingPositions.hasNext()) {
            if ((count++ & 63) == 0 && System.nanoTime() >= deadline) {
               return;
            }

            BlockPos pos = this.buildingPositions.next();
            if (pos.m_123342_() >= level.m_141937_()
               && pos.m_123342_() < level.m_151558_()
               && level.m_46805_(pos)
               && !(pos.m_203198_(origin.f_82479_, origin.f_82480_, origin.f_82481_) > (radius + 1.0) * (radius + 1.0))) {
               BlockState state = level.m_8055_(pos);
               if (!state.m_60795_()) {
                  if (state.m_155947_()) {
                     this.buildingBlockEntities.add(pos.m_7949_());
                  }

                  if (state.m_60799_() == RenderShape.MODEL) {
                     BakedModel model = dispatcher.m_110910_(state);
                     ModelData data = level.getModelDataManager().getAt(pos);
                     if (data == null) {
                        data = ModelData.EMPTY;
                     }

                     data = model.getModelData(level, pos, state, data);
                     if (data == null) {
                        data = ModelData.EMPTY;
                     }

                     random.m_188584_(state.m_60726_(pos));

                     for (RenderType type : model.getRenderTypes(state, random, data)) {
                        SphereCapture.Batch batch = batch(this.buildingBatches, type, 0);
                        PoseStack poses = new PoseStack();
                        poses.m_85837_(pos.m_123341_() - origin.f_82479_, pos.m_123342_() - origin.f_82480_, pos.m_123343_() - origin.f_82481_);
                        dispatcher.renderBatched(
                           state, pos, level, poses, new SphereCapture.CaptureVertex(batch.builder, Vec3.f_82478_), true, random, data, type
                        );
                     }
                  }

                  FluidState fluid = state.m_60819_();
                  if (!fluid.m_76178_()) {
                     SphereCapture.Batch batch = batch(this.buildingBatches, ItemBlockRenderTypes.m_109287_(fluid), 0);
                     Vec3 offset = new Vec3(
                        (pos.m_123341_() >> 4) * 16 - origin.f_82479_,
                        (pos.m_123342_() >> 4) * 16 - origin.f_82480_,
                        (pos.m_123343_() >> 4) * 16 - origin.f_82481_
                     );
                     dispatcher.m_234363_(pos, level, new SphereCapture.CaptureVertex(batch.builder, offset), state, fluid);
                  }
               }
            }
         }

         for (SphereCapture.Batch batch : this.terrain) {
            batch.close();
         }

         this.terrain.clear();

         for (SphereCapture.Batch batch : this.buildingBatches.values()) {
            batch.upload();
            this.terrain.add(batch);
         }

         this.buildingBatches.clear();
         this.blockEntities.clear();
         this.blockEntities.addAll(this.buildingBlockEntities);
         this.buildingBlockEntities.clear();
         this.terrainOrigin = this.buildingOrigin;
         this.buildingPositions = null;
         this.terrainReady = true;
      } finally {
         ModelBlockRenderer.m_111077_();
      }
   }

   private void buildMoving(Vec3 origin, float partial, PerceptionColors.Frame colors) {
      Minecraft mc = Minecraft.m_91087_();

      for (SphereCapture.Batch batch : this.moving.values()) {
         batch.used = false;
      }

      for (int i = 0; i < colors.entities().size(); i++) {
         Entity entity = colors.entities().get(i).entity();
         EntityRenderer<Entity> renderer = mc.m_91290_().m_114382_(entity);
         Vec3 at = entity.m_20318_(partial).m_82546_(origin).m_82549_(renderer.m_7860_(entity, partial));
         PoseStack poses = new PoseStack();
         poses.m_85837_(at.f_82479_, at.f_82480_, at.f_82481_);
         int source = i + 1;
         renderer.m_7392_(entity, Mth.m_14179_(partial, entity.f_19859_, entity.m_146908_()), partial, poses, type -> this.consumer(type, source), 15728880);
      }

      for (BlockPos pos : this.blockEntities) {
         BlockEntity entity = mc.f_91073_.m_7702_(pos);
         if (entity != null) {
            PoseStack poses = new PoseStack();
            poses.m_85837_(pos.m_123341_() - origin.f_82479_, pos.m_123342_() - origin.f_82480_, pos.m_123343_() - origin.f_82481_);
            mc.m_167982_().m_112267_(entity, partial, poses, type -> this.consumer(type, 0));
         }
      }

      Iterator<SphereCapture.Batch> iterator = this.moving.values().iterator();

      while (iterator.hasNext()) {
         SphereCapture.Batch batch = iterator.next();
         if (batch.used) {
            batch.upload();
         } else {
            batch.close();
            iterator.remove();
         }
      }
   }

   private VertexConsumer consumer(RenderType type, int source) {
      return type.m_110508_() != DefaultVertexFormat.f_85812_ && type.m_110508_() != DefaultVertexFormat.f_85811_
         ? new SphereCapture.CaptureVertex(null, Vec3.f_82478_)
         : new SphereCapture.CaptureVertex(batch(this.moving, type, source).builder, Vec3.f_82478_);
   }

   private static SphereCapture.Batch batch(Map<SphereCapture.Key, SphereCapture.Batch> batches, RenderType type, int source) {
      SphereCapture.Batch batch = batches.computeIfAbsent(new SphereCapture.Key(type, source), key -> new SphereCapture.Batch(key));
      if (!batch.used) {
         batch.builder.m_166779_(type.m_173186_(), DefaultVertexFormat.f_85818_);
         batch.used = true;
      }

      return batch;
   }

   private void draw(SphereCapture.Batch batch, Matrix4f view, Matrix4f projection, Vec3 offset, int tier, int x, int y, boolean areaPass) {
      if (batch.hasVertices) {
         RenderType type = batch.key.type;
         type.m_110185_();

         try {
            (areaPass ? this.factors : this.scene).m_83947_(false);
            RenderSystem.viewport(x, y, 512, 512);
            RenderSystem.disableScissor();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);
            shader.m_173350_("Sampler0", RenderSystem.getShaderTexture(0));
            shader.f_173308_.m_5679_(view);
            shader.f_173309_.m_5679_(projection);
            shader.m_173356_("TextureMat").m_5679_(RenderSystem.getTextureMatrix());
            shader.m_173356_("OriginOffset").m_5889_((float)offset.f_82479_, (float)offset.f_82480_, (float)offset.f_82481_);
            shader.m_173356_("SourceId").m_142617_(tier != 1 && tier != 2 ? 0 : batch.key.source);
            shader.m_173356_("CaptureColor").m_142617_(tier == 3 ? 1 : 0);
            shader.m_173356_("SurfaceAreaPass").m_142617_(areaPass ? 1 : 0);
            batch.vertices.m_85921_();
            shader.m_173363_();
            batch.vertices.m_166882_();
            shader.m_173362_();
            VertexBuffer.m_85931_();
         } finally {
            type.m_110188_();
         }
      }
   }

   @Override
   public void close() {
      this.buildingBatches.values().forEach(SphereCapture.Batch::close);
      this.buildingBatches.clear();
      this.buildingBlockEntities.clear();
      this.buildingPositions = null;
      this.terrainReady = false;

      for (SphereCapture.Batch batch : this.terrain) {
         batch.close();
      }

      this.terrain.clear();
      this.blockEntities.clear();

      for (SphereCapture.Batch batch : this.moving.values()) {
         batch.close();
      }

      this.moving.clear();
      if (this.scene != null) {
         this.scene.m_83930_();
      }

      if (this.hidden != null) {
         this.hidden.m_83930_();
      }

      if (this.factors != null) {
         this.factors.m_83930_();
      }

      this.scene = this.hidden = this.factors = null;
      this.anomalies.close();
      this.faces = Map.of();
      this.epoch = Long.MIN_VALUE;
   }

   private static final class Batch implements AutoCloseable {
      final SphereCapture.Key key;
      final BufferBuilder builder = new BufferBuilder(16384);
      final VertexBuffer vertices = new VertexBuffer(Usage.DYNAMIC);
      boolean used;
      boolean hasVertices;

      Batch(SphereCapture.Key key) {
         this.key = key;
      }

      void upload() {
         RenderedBuffer data = this.builder.m_231168_();
         this.hasVertices = data != null;
         if (data != null) {
            this.vertices.m_85921_();
            this.vertices.m_231221_(data);
            VertexBuffer.m_85931_();
         }
      }

      @Override
      public void close() {
         if (this.builder.m_85732_()) {
            this.builder.m_85730_();
         }

         this.vertices.close();
      }
   }

   private static final class CaptureVertex implements VertexConsumer {
      final BufferBuilder output;
      final Vec3 offset;
      double x;
      double y;
      double z;
      float u;
      float v;
      int r = 255;
      int g = 255;
      int b = 255;
      int a = 255;

      CaptureVertex(BufferBuilder output, Vec3 offset) {
         this.output = output;
         this.offset = offset;
      }

      public VertexConsumer m_5483_(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public VertexConsumer m_6122_(int r, int g, int b, int a) {
         this.r = r;
         this.g = g;
         this.b = b;
         this.a = a;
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
               .m_5483_(this.x + this.offset.f_82479_, this.y + this.offset.f_82480_, this.z + this.offset.f_82481_)
               .m_6122_(this.r, this.g, this.b, this.a)
               .m_7421_(this.u, this.v)
               .m_5752_();
         }
      }

      public void m_7404_(int r, int g, int b, int a) {
         this.m_6122_(r, g, b, a);
      }

      public void m_141991_() {
         this.m_6122_(255, 255, 255, 255);
      }
   }

   private record Key(RenderType type, int source) {
   }
}
