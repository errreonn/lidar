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
   private Vec3 terrainOrigin = Vec3.ZERO;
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
      return this.scene.getColorTextureId();
   }

   public int hiddenTexture() {
      return this.hidden.getColorTextureId();
   }

   public int factorTexture() {
      return this.factors.getColorTextureId();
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
         Minecraft mc = Minecraft.getInstance();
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
                  RenderSystem.bindTexture(this.factors.getColorTextureId());
                  GL11.glTexImage2D(3553, 0, 33326, this.factors.width, this.factors.height, 0, 6403, 5126, 0L);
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
               this.scene.clear(Minecraft.ON_OSX);
               this.hidden.clear(Minecraft.ON_OSX);
               if (preparing) {
                  this.factors.clear(Minecraft.ON_OSX);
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
                        this.draw(batch, view, projection, this.terrainOrigin.subtract(origin), colors.tier(), x, y, false);
                     }

                     for (SphereCapture.Batch batch : this.moving.values()) {
                        if (batch.used) {
                           this.draw(batch, view, projection, Vec3.ZERO, colors.tier(), x, y, false);
                        }
                     }

                     if (preparing) {
                        for (SphereCapture.Batch batchx : this.terrain) {
                           this.draw(batchx, view, projection, this.terrainOrigin.subtract(origin), colors.tier(), x, y, true);
                        }

                        for (SphereCapture.Batch batchx : this.moving.values()) {
                           if (batchx.used) {
                              this.draw(batchx, view, projection, Vec3.ZERO, colors.tier(), x, y, true);
                           }
                        }
                     }

                     int hiddenTexture = this.anomalies.capture(origin, view, projection, 512, 512, colors.tier());
                     if (hiddenTexture != 0) {
                        faceColors.putAll(this.anomalies.faceProjections());
                        RenderSystem.bindTexture(this.hidden.getColorTextureId());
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
      TextureTarget target = new TextureTarget(1536, 1024, depth, Minecraft.ON_OSX);
      RenderSystem.bindTexture(target.getColorTextureId());
      GL11.glTexImage2D(3553, 0, 34836, target.width, target.height, 0, 6408, 5126, 0L);
      target.setFilterMode(9728);
      target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      return target;
   }

   public boolean prepareDeflected(Vec3 origin) {
      if (this.terrainReady && this.terrainOrigin.distanceToSqr(origin) < 16.0) {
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
      this.buildingRadius = Mth.ceil(LidarClient.INSTANCE.range()) + 1;
      BlockPos center = BlockPos.containing(origin);
      this.buildingPositions = BlockPos.betweenClosed(
            center.offset(-this.buildingRadius, -this.buildingRadius, -this.buildingRadius),
            center.offset(this.buildingRadius, this.buildingRadius, this.buildingRadius)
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
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
      Vec3 origin = this.buildingOrigin;
      int radius = this.buildingRadius;
      RandomSource random = RandomSource.create();
      ModelBlockRenderer.enableCaching();

      try {
         int count = 0;

         while (this.buildingPositions.hasNext()) {
            if ((count++ & 63) == 0 && System.nanoTime() >= deadline) {
               return;
            }

            BlockPos pos = this.buildingPositions.next();
            if (pos.getY() >= level.getMinBuildHeight()
               && pos.getY() < level.getMaxBuildHeight()
               && level.hasChunkAt(pos)
               && !(pos.distToCenterSqr(origin.x, origin.y, origin.z) > (radius + 1.0) * (radius + 1.0))) {
               BlockState state = level.getBlockState(pos);
               if (!state.isAir()) {
                  if (state.hasBlockEntity()) {
                     this.buildingBlockEntities.add(pos.immutable());
                  }

                  if (state.getRenderShape() == RenderShape.MODEL) {
                     BakedModel model = dispatcher.getBlockModel(state);
                     ModelData data = level.getModelDataManager().getAt(pos);
                     if (data == null) {
                        data = ModelData.EMPTY;
                     }

                     data = model.getModelData(level, pos, state, data);
                     if (data == null) {
                        data = ModelData.EMPTY;
                     }

                     random.setSeed(state.getSeed(pos));

                     for (RenderType type : model.getRenderTypes(state, random, data)) {
                        SphereCapture.Batch batch = batch(this.buildingBatches, type, 0);
                        PoseStack poses = new PoseStack();
                        poses.translate(pos.getX() - origin.x, pos.getY() - origin.y, pos.getZ() - origin.z);
                        dispatcher.renderBatched(
                           state, pos, level, poses, new SphereCapture.CaptureVertex(batch.builder, Vec3.ZERO), true, random, data, type
                        );
                     }
                  }

                  FluidState fluid = state.getFluidState();
                  if (!fluid.isEmpty()) {
                     SphereCapture.Batch batch = batch(this.buildingBatches, ItemBlockRenderTypes.getRenderLayer(fluid), 0);
                     Vec3 offset = new Vec3(
                        (pos.getX() >> 4) * 16 - origin.x,
                        (pos.getY() >> 4) * 16 - origin.y,
                        (pos.getZ() >> 4) * 16 - origin.z
                     );
                     dispatcher.renderLiquid(pos, level, new SphereCapture.CaptureVertex(batch.builder, offset), state, fluid);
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
         ModelBlockRenderer.clearCache();
      }
   }

   private void buildMoving(Vec3 origin, float partial, PerceptionColors.Frame colors) {
      Minecraft mc = Minecraft.getInstance();

      for (SphereCapture.Batch batch : this.moving.values()) {
         batch.used = false;
      }

      for (int i = 0; i < colors.entities().size(); i++) {
         Entity entity = colors.entities().get(i).entity();
         EntityRenderer<? super Entity> renderer = mc.getEntityRenderDispatcher().getRenderer(entity);
         Vec3 at = entity.getPosition(partial).subtract(origin).add(renderer.getRenderOffset(entity, partial));
         PoseStack poses = new PoseStack();
         poses.translate(at.x, at.y, at.z);
         int source = i + 1;
         renderer.render(entity, Mth.lerp(partial, entity.yRotO, entity.getYRot()), partial, poses, type -> this.consumer(type, source), 15728880);
      }

      for (BlockPos pos : this.blockEntities) {
         BlockEntity entity = mc.level.getBlockEntity(pos);
         if (entity != null) {
            PoseStack poses = new PoseStack();
            poses.translate(pos.getX() - origin.x, pos.getY() - origin.y, pos.getZ() - origin.z);
            mc.getBlockEntityRenderDispatcher().render(entity, partial, poses, type -> this.consumer(type, 0));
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
      return type.format() != DefaultVertexFormat.NEW_ENTITY && type.format() != DefaultVertexFormat.BLOCK
         ? new SphereCapture.CaptureVertex(null, Vec3.ZERO)
         : new SphereCapture.CaptureVertex(batch(this.moving, type, source).builder, Vec3.ZERO);
   }

   private static SphereCapture.Batch batch(Map<SphereCapture.Key, SphereCapture.Batch> batches, RenderType type, int source) {
      SphereCapture.Batch batch = batches.computeIfAbsent(new SphereCapture.Key(type, source), key -> new SphereCapture.Batch(key));
      if (!batch.used) {
         batch.builder.begin(type.mode(), DefaultVertexFormat.POSITION_COLOR_TEX);
         batch.used = true;
      }

      return batch;
   }

   private void draw(SphereCapture.Batch batch, Matrix4f view, Matrix4f projection, Vec3 offset, int tier, int x, int y, boolean areaPass) {
      if (batch.hasVertices) {
         RenderType type = batch.key.type;
         type.setupRenderState();

         try {
            (areaPass ? this.factors : this.scene).bindWrite(false);
            RenderSystem.viewport(x, y, 512, 512);
            RenderSystem.disableScissor();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);
            shader.setSampler("Sampler0", RenderSystem.getShaderTexture(0));
            shader.MODEL_VIEW_MATRIX.set(view);
            shader.PROJECTION_MATRIX.set(projection);
            shader.safeGetUniform("TextureMat").set(RenderSystem.getTextureMatrix());
            shader.safeGetUniform("OriginOffset").set((float)offset.x, (float)offset.y, (float)offset.z);
            shader.safeGetUniform("SourceId").set(tier != 1 && tier != 2 ? 0 : batch.key.source);
            shader.safeGetUniform("CaptureColor").set(tier == 3 ? 1 : 0);
            shader.safeGetUniform("SurfaceAreaPass").set(areaPass ? 1 : 0);
            batch.vertices.bind();
            shader.apply();
            batch.vertices.draw();
            shader.clear();
            VertexBuffer.unbind();
         } finally {
            type.clearRenderState();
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
         this.scene.destroyBuffers();
      }

      if (this.hidden != null) {
         this.hidden.destroyBuffers();
      }

      if (this.factors != null) {
         this.factors.destroyBuffers();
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
         RenderedBuffer data = this.builder.endOrDiscardIfEmpty();
         this.hasVertices = data != null;
         if (data != null) {
            this.vertices.bind();
            this.vertices.upload(data);
            VertexBuffer.unbind();
         }
      }

      @Override
      public void close() {
         if (this.builder.building()) {
            this.builder.discard();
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

      public VertexConsumer vertex(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         this.r = r;
         this.g = g;
         this.b = b;
         this.a = a;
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
               .vertex(this.x + this.offset.x, this.y + this.offset.y, this.z + this.offset.z)
               .color(this.r, this.g, this.b, this.a)
               .uv(this.u, this.v)
               .endVertex();
         }
      }

      public void defaultColor(int r, int g, int b, int a) {
         this.color(r, g, b, a);
      }

      public void unsetDefaultColor() {
         this.color(255, 255, 255, 255);
      }
   }

   private record Key(RenderType type, int source) {
   }
}
