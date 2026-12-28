/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.pipeline.RenderTarget
 *  com.mojang.blaze3d.pipeline.TextureTarget
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferBuilder
 *  com.mojang.blaze3d.vertex.BufferBuilder$RenderedBuffer
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.VertexBuffer
 *  com.mojang.blaze3d.vertex.VertexBuffer$Usage
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.renderer.ItemBlockRenderTypes
 *  net.minecraft.client.renderer.RenderType
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.client.renderer.block.BlockRenderDispatcher
 *  net.minecraft.client.renderer.block.ModelBlockRenderer
 *  net.minecraft.client.renderer.entity.EntityRenderer
 *  net.minecraft.client.resources.model.BakedModel
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.util.Mth
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.level.BlockAndTintGetter
 *  net.minecraft.world.level.block.RenderShape
 *  net.minecraft.world.level.block.entity.BlockEntity
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.material.FluidState
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.client.model.data.ModelData
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.lwjgl.opengl.GL11
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.AnomalySurfaceCapture;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.client.scan.PerceptionColors;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.core.Position;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;

public class SphereCapture
implements AutoCloseable {
    public static final int FACE_SIZE = 512;
    private static ShaderInstance shader;
    private static final float[][] DIRECTIONS;
    private final List<Batch> terrain = new ArrayList<Batch>();
    private final List<BlockPos> blockEntities = new ArrayList<BlockPos>();
    private final Map<Key, Batch> moving = new LinkedHashMap<Key, Batch>();
    private final AnomalySurfaceCapture anomalies = new AnomalySurfaceCapture();
    private RenderTarget scene;
    private RenderTarget hidden;
    private RenderTarget factors;
    private Vec3 terrainOrigin = Vec3.ZERO;
    private Iterator<BlockPos> buildingPositions;
    private final Map<Key, Batch> buildingBatches = new LinkedHashMap<Key, Batch>();
    private final List<BlockPos> buildingBlockEntities = new ArrayList<BlockPos>();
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
        return (double)this.maxPreparationNanos / 1000000.0;
    }

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    public int sceneTexture() {
        return this.scene.lambda$blitToScreen$4();
    }

    public int hiddenTexture() {
        return this.hidden.lambda$blitToScreen$4();
    }

    public int factorTexture() {
        return this.factors.lambda$blitToScreen$4();
    }

    public Map<Integer, AnomalyFaceColors.Projection> faces() {
        return this.faces;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void capture(Vec3 origin, float partialTick, PerceptionColors.Frame colors, int faceMask) {
        if (shader == null) {
            throw new IllegalStateException("360 scene shader unavailable");
        }
        Minecraft mc = Minecraft.getInstance();
        ShaderInstance oldShader = RenderSystem.getShader();
        int[] oldTextures = new int[12];
        for (int i = 0; i < oldTextures.length; ++i) {
            oldTextures[i] = RenderSystem.getShaderTexture((int)i);
        }
        float[] oldColor = (float[])RenderSystem.getShaderColor().clone();
        Matrix4f oldTextureMatrix = new Matrix4f((Matrix4fc)RenderSystem.getTextureMatrix());
        try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
            boolean preparing;
            if (this.scene == null) {
                this.scene = SphereCapture.target(true);
                this.hidden = SphereCapture.target(false);
                this.factors = SphereCapture.target(true);
                RenderSystem.bindTexture((int)this.factors.lambda$blitToScreen$4());
                GL11.glTexImage2D((int)3553, (int)0, (int)33326, (int)this.factors.width, (int)this.factors.height, (int)0, (int)6403, (int)5126, (long)0L);
            }
            boolean bl = preparing = this.epoch != LidarClient.INSTANCE.epoch();
            if (preparing) {
                if (!HitAftermath.redirecting()) {
                    this.buildTerrain(origin);
                }
                this.epoch = LidarClient.INSTANCE.epoch();
            }
            this.buildMoving(origin, partialTick, colors);
            RenderSystem.disableScissor();
            RenderSystem.depthMask((boolean)true);
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            this.scene.clear(Minecraft.ON_OSX);
            this.hidden.clear(Minecraft.ON_OSX);
            if (preparing) {
                this.factors.clear(Minecraft.ON_OSX);
            }
            Matrix4f projection = new Matrix4f().perspective(1.5707964f, 1.0f, 0.02f, (float)LidarClient.INSTANCE.range() + 2.0f);
            HashMap<Integer, AnomalyFaceColors.Projection> faceColors = new HashMap<Integer, AnomalyFaceColors.Projection>();
            for (int face = 0; face < 6; ++face) {
                int hiddenTexture;
                if ((faceMask & 1 << face) == 0) continue;
                float[] d = DIRECTIONS[face];
                Matrix4f view = new Matrix4f().lookAt(0.0f, 0.0f, 0.0f, d[0], d[1], d[2], 0.0f, face == 2 || face == 3 ? 0.0f : 1.0f, face == 2 ? -1.0f : (face == 3 ? 1.0f : 0.0f));
                int x = face % 3 * 512;
                int y = face / 3 * 512;
                for (Batch batch : this.terrain) {
                    this.draw(batch, view, projection, this.terrainOrigin.multiply(origin), colors.tier(), x, y, false);
                }
                for (Batch batch : this.moving.values()) {
                    if (!batch.used) continue;
                    this.draw(batch, view, projection, Vec3.ZERO, colors.tier(), x, y, false);
                }
                if (preparing) {
                    for (Batch batch : this.terrain) {
                        this.draw(batch, view, projection, this.terrainOrigin.multiply(origin), colors.tier(), x, y, true);
                    }
                    for (Batch batch : this.moving.values()) {
                        if (!batch.used) continue;
                        this.draw(batch, view, projection, Vec3.ZERO, colors.tier(), x, y, true);
                    }
                }
                if ((hiddenTexture = this.anomalies.capture(origin, view, projection, 512, 512, colors.tier())) == 0) continue;
                faceColors.putAll(this.anomalies.faceProjections());
                RenderSystem.bindTexture((int)this.hidden.lambda$blitToScreen$4());
                GL11.glCopyTexSubImage2D((int)3553, (int)0, (int)x, (int)y, (int)0, (int)0, (int)512, (int)512);
            }
            this.faces = Map.copyOf(faceColors);
        }
        finally {
            RenderSystem.setShader(() -> oldShader);
            for (int i = 0; i < oldTextures.length; ++i) {
                RenderSystem.setShaderTexture((int)i, (int)oldTextures[i]);
            }
            RenderSystem.setShaderColor((float)oldColor[0], (float)oldColor[1], (float)oldColor[2], (float)oldColor[3]);
            RenderSystem.setTextureMatrix((Matrix4f)oldTextureMatrix);
        }
    }

    private static RenderTarget target(boolean depth) {
        TextureTarget target = new TextureTarget(1536, 1024, depth, Minecraft.ON_OSX);
        RenderSystem.bindTexture((int)target.lambda$blitToScreen$4());
        GL11.glTexImage2D((int)3553, (int)0, (int)34836, (int)target.width, (int)target.height, (int)0, (int)6408, (int)5126, (long)0L);
        target.blitToScreen(9728);
        target.blitToScreen(0.0f, 0.0f, 0.0f, 0.0f);
        return target;
    }

    public boolean prepareDeflected(Vec3 origin) {
        if (this.terrainReady && this.terrainOrigin.lengthSqr(origin) < 16.0) {
            return true;
        }
        if (this.buildingPositions == null) {
            this.beginTerrain(origin);
            ++this.deflectedBuilds;
        }
        long start = System.nanoTime();
        this.stepTerrain(start + 2000000L);
        this.maxPreparationNanos = Math.max(this.maxPreparationNanos, System.nanoTime() - start);
        return this.terrainReady;
    }

    private void beginTerrain(Vec3 origin) {
        this.buildingOrigin = origin;
        this.buildingRadius = Mth.outFromOrigin((double)LidarClient.INSTANCE.range()) + 1;
        BlockPos center = BlockPos.lambda$static$0((Position)origin);
        this.buildingPositions = BlockPos.lambda$static$0((BlockPos)center.distToCenterSqr(-this.buildingRadius, -this.buildingRadius, -this.buildingRadius), (BlockPos)center.distToCenterSqr(this.buildingRadius, this.buildingRadius, this.buildingRadius)).iterator();
    }

    private void buildTerrain(Vec3 origin) {
        if (this.buildingPositions != null) {
            this.buildingBatches.values().forEach(Batch::close);
            this.buildingBatches.clear();
            this.buildingBlockEntities.clear();
        }
        this.beginTerrain(origin);
        this.stepTerrain(Long.MAX_VALUE);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void stepTerrain(long deadline) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        Vec3 origin = this.buildingOrigin;
        int radius = this.buildingRadius;
        RandomSource random = RandomSource.triangle();
        ModelBlockRenderer.enableCaching();
        try {
            int count = 0;
            while (this.buildingPositions.hasNext()) {
                FluidState fluid;
                BlockState state;
                if ((count++ & 0x3F) == 0 && System.nanoTime() >= deadline) {
                    return;
                }
                BlockPos pos = this.buildingPositions.next();
                if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight() || !level.hasChunkAt(pos) || pos.distToCenterSqr(origin.x, origin.y, origin.z) > ((double)radius + 1.0) * ((double)radius + 1.0) || (state = level.getBlockState(pos)).isSolidRender()) continue;
                if (state.hasBlockEntity()) {
                    this.buildingBlockEntities.add(pos.east());
                }
                if (state.getBlockSupportShape() == RenderShape.MODEL) {
                    BakedModel model = dispatcher.onResourceManagerReload(state);
                    ModelData data = level.getModelDataManager().getAt(pos);
                    if (data == null) {
                        data = ModelData.EMPTY;
                    }
                    if ((data = model.getModelData((BlockAndTintGetter)level, pos, state, data)) == null) {
                        data = ModelData.EMPTY;
                    }
                    random.consumeCount(state.lambda$getOffset$0(pos));
                    for (RenderType type : model.getRenderTypes(state, random, data)) {
                        Batch batch = SphereCapture.batch(this.buildingBatches, type, 0);
                        PoseStack poses = new PoseStack();
                        poses.lambda$new$0((double)pos.setX() - origin.x, (double)pos.getY() - origin.y, (double)pos.getZ() - origin.z);
                        dispatcher.renderBatched(state, pos, (BlockAndTintGetter)level, poses, (VertexConsumer)new CaptureVertex(batch.builder, Vec3.ZERO), true, random, data, type);
                    }
                }
                if ((fluid = state.getFluidState()).getFlow()) continue;
                Batch batch = SphereCapture.batch(this.buildingBatches, ItemBlockRenderTypes.lambda$static$1((FluidState)fluid), 0);
                Vec3 offset = new Vec3((double)((pos.setX() >> 4) * 16) - origin.x, (double)((pos.getY() >> 4) * 16) - origin.y, (double)((pos.getZ() >> 4) * 16) - origin.z);
                dispatcher.onResourceManagerReload(pos, (BlockAndTintGetter)level, (VertexConsumer)new CaptureVertex(batch.builder, offset), state, fluid);
            }
            for (Batch batch : this.terrain) {
                batch.close();
            }
            this.terrain.clear();
            for (Batch batch : this.buildingBatches.values()) {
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
        }
        finally {
            ModelBlockRenderer.clearCache();
        }
    }

    private void buildMoving(Vec3 origin, float partial, PerceptionColors.Frame colors) {
        Minecraft mc = Minecraft.getInstance();
        for (Batch batch : this.moving.values()) {
            batch.used = false;
        }
        for (int i = 0; i < colors.entities().size(); ++i) {
            Entity entity = colors.entities().get(i).entity();
            EntityRenderer renderer = mc.getEntityRenderDispatcher().onResourceManagerReload(entity);
            Vec3 at = entity.hasPermissions(partial).multiply(origin).reverse(renderer.getRenderOffset(entity, partial));
            PoseStack poses = new PoseStack();
            poses.lambda$new$0(at.x, at.y, at.z);
            int source = i + 1;
            renderer.getRenderOffset(entity, Mth.smoothstepDerivative((float)partial, (float)entity.yRotO, (float)entity.getYRot()), partial, poses, type -> this.consumer(type, source), 0xF000F0);
        }
        for (BlockPos pos : this.blockEntities) {
            BlockEntity entity = mc.level.getBlockEntity(pos);
            if (entity == null) continue;
            PoseStack poses = new PoseStack();
            poses.lambda$new$0((double)pos.setX() - origin.x, (double)pos.getY() - origin.y, (double)pos.getZ() - origin.z);
            mc.getBlockEntityRenderDispatcher().lambda$renderItem$1(entity, partial, poses, type -> this.consumer(type, 0));
        }
        Iterator<Batch> iterator = this.moving.values().iterator();
        while (iterator.hasNext()) {
            Batch batch;
            batch = iterator.next();
            if (batch.used) {
                batch.upload();
                continue;
            }
            batch.close();
            iterator.remove();
        }
    }

    private VertexConsumer consumer(RenderType type, int source) {
        if (type.lambda$static$11() != DefaultVertexFormat.NEW_ENTITY && type.lambda$static$11() != DefaultVertexFormat.BLOCK) {
            return new CaptureVertex(null, Vec3.ZERO);
        }
        return new CaptureVertex(SphereCapture.batch(this.moving, (RenderType)type, (int)source).builder, Vec3.ZERO);
    }

    private static Batch batch(Map<Key, Batch> batches, RenderType type, int source) {
        Batch batch = batches.computeIfAbsent(new Key(type, source), key -> new Batch((Key)key));
        if (!batch.used) {
            batch.builder.lambda$intConsumer$1(type.lambda$static$9(), DefaultVertexFormat.POSITION_COLOR_TEX);
            batch.used = true;
        }
        return batch;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void draw(Batch batch, Matrix4f view, Matrix4f projection, Vec3 offset, int tier, int x, int y, boolean areaPass) {
        if (!batch.hasVertices) {
            return;
        }
        RenderType type = batch.key.type;
        type.setupGlintTexturing();
        try {
            (areaPass ? this.factors : this.scene).blitToScreen(false);
            RenderSystem.viewport((int)x, (int)y, (int)512, (int)512);
            RenderSystem.disableScissor();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc((int)515);
            RenderSystem.depthMask((boolean)true);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            shader.getId("Sampler0", (Object)RenderSystem.getShaderTexture((int)0));
            SphereCapture.shader.MODEL_VIEW_MATRIX.set(view);
            SphereCapture.shader.PROJECTION_MATRIX.set(projection);
            shader.parseUniformNode("TextureMat").set(RenderSystem.getTextureMatrix());
            shader.parseUniformNode("OriginOffset").set((float)offset.x, (float)offset.y, (float)offset.z);
            shader.parseUniformNode("SourceId").set(tier == 1 || tier == 2 ? batch.key.source : 0);
            shader.parseUniformNode("CaptureColor").set(tier == 3 ? 1 : 0);
            shader.parseUniformNode("SurfaceAreaPass").set(areaPass ? 1 : 0);
            batch.vertices.drawWithShader();
            shader.apply();
            batch.vertices.lambda$drawWithShader$0();
            shader.clear();
            VertexBuffer._drawWithShader();
        }
        finally {
            type.clearRenderState();
        }
    }

    @Override
    public void close() {
        this.buildingBatches.values().forEach(Batch::close);
        this.buildingBatches.clear();
        this.buildingBlockEntities.clear();
        this.buildingPositions = null;
        this.terrainReady = false;
        for (Batch batch : this.terrain) {
            batch.close();
        }
        this.terrain.clear();
        this.blockEntities.clear();
        for (Batch batch : this.moving.values()) {
            batch.close();
        }
        this.moving.clear();
        if (this.scene != null) {
            this.scene.blitToScreen();
        }
        if (this.hidden != null) {
            this.hidden.blitToScreen();
        }
        if (this.factors != null) {
            this.factors.blitToScreen();
        }
        this.factors = null;
        this.hidden = null;
        this.scene = null;
        this.anomalies.close();
        this.faces = Map.of();
        this.epoch = Long.MIN_VALUE;
    }

    static {
        DIRECTIONS = new float[][]{{1.0f, 0.0f, 0.0f}, {-1.0f, 0.0f, 0.0f}, {0.0f, 1.0f, 0.0f}, {0.0f, -1.0f, 0.0f}, {0.0f, 0.0f, 1.0f}, {0.0f, 0.0f, -1.0f}};
    }

    private static final class Batch
    implements AutoCloseable {
        final Key key;
        final BufferBuilder builder = new BufferBuilder(16384);
        final VertexBuffer vertices = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        boolean used;
        boolean hasVertices;

        Batch(Key key) {
            this.key = key;
        }

        void upload() {
            BufferBuilder.RenderedBuffer data = this.builder.bufferSlice();
            boolean bl = this.hasVertices = data != null;
            if (data != null) {
                this.vertices.drawWithShader();
                this.vertices.drawWithShader(data);
                VertexBuffer._drawWithShader();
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

    private static final class CaptureVertex
    implements VertexConsumer {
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

        public VertexConsumer vertex(int r, int g, int b, int a) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
            return this;
        }

        public VertexConsumer vertex(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        public VertexConsumer vertex(int u, int v) {
            return this;
        }

        public VertexConsumer defaultColor(int u, int v) {
            return this;
        }

        public VertexConsumer vertex(float x, float y, float z) {
            return this;
        }

        public void endVertex() {
            if (this.output != null) {
                this.output.vertex(this.x + this.offset.x, this.y + this.offset.y, this.z + this.offset.z).vertex(this.r, this.g, this.b, this.a).vertex(this.u, this.v).endVertex();
            }
        }

        public void defaultColor(int r, int g, int b, int a) {
            this.vertex(r, g, b, a);
        }

        public void unsetDefaultColor() {
            this.vertex(255, 255, 255, 255);
        }
    }

    private record Key(RenderType type, int source) {
    }
}

