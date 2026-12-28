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
 *  net.minecraft.client.renderer.MultiBufferSource
 *  net.minecraft.client.renderer.RenderType
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.client.renderer.entity.EntityRenderer
 *  net.minecraft.util.Mth
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.lwjgl.opengl.GL11
 */
package com.lidarhorror.client.scan;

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
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;

public class EntityMaskCapture
implements AutoCloseable {
    private static ShaderInstance shader;
    private final Map<RenderType, Batch> batches = new LinkedHashMap<RenderType, Batch>();
    private RenderTarget target;
    private VertexBuffer vertices;
    private static final VertexConsumer DROP;

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Loose catch block
     */
    public int capture(PerceptionColors.Frame frame, Vec3 origin, Matrix4f view, Matrix4f projection, float partialTick, RenderTarget main, RenderTarget translucent, RenderTarget items) {
        if (shader == null) {
            throw new IllegalStateException("Entity ownership shader is not loaded");
        }
        Minecraft mc = Minecraft.getInstance();
        ShaderInstance previousShader = RenderSystem.getShader();
        int[] previousTextures = new int[3];
        for (int i = 0; i < previousTextures.length; ++i) {
            previousTextures[i] = RenderSystem.getShaderTexture((int)i);
        }
        float[] previousColor = (float[])RenderSystem.getShaderColor().clone();
        Matrix4f previousTextureMatrix = new Matrix4f((Matrix4fc)RenderSystem.getTextureMatrix());
        boolean dither = GL11.glIsEnabled((int)3024);
        RenderStateSnapshot ignored = new RenderStateSnapshot();
        if (this.target == null) {
            this.target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            this.target.blitToScreen(0.0f, 0.0f, 0.0f, 0.0f);
            this.target.blitToScreen(9728);
        } else if (this.target.width != main.width || this.target.height != main.height) {
            this.target.blitToScreen(main.width, main.height, Minecraft.ON_OSX);
            this.target.blitToScreen(9728);
        }
        RenderSystem.disableScissor();
        RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
        RenderSystem.depthMask((boolean)true);
        this.target.clear(Minecraft.ON_OSX);
        this.target.blitToScreen(true);
        GL11.glDisable((int)3024);
        for (Batch batch : this.batches.values()) {
            batch.used = false;
        }
        for (int i = 0; i < frame.entities().size(); ++i) {
            Entity entity = frame.entities().get(i).entity();
            EntityRenderer renderer = mc.getEntityRenderDispatcher().onResourceManagerReload(entity);
            Vec3 position = entity.hasPermissions(partialTick).multiply(origin).reverse(renderer.getRenderOffset(entity, partialTick));
            PoseStack poses = new PoseStack();
            poses.lambda$new$0(view);
            poses.lambda$new$0(position.x, position.y, position.z);
            int id = i + 1;
            MultiBufferSource output = type -> {
                if (type.lambda$static$11() != DefaultVertexFormat.NEW_ENTITY && type.lambda$static$11() != DefaultVertexFormat.BLOCK) {
                    return DROP;
                }
                Batch batch = this.batches.computeIfAbsent(type, key -> new Batch());
                if (!batch.used) {
                    batch.builder.lambda$intConsumer$1(type.lambda$static$9(), DefaultVertexFormat.POSITION_COLOR_TEX);
                    batch.used = true;
                }
                return new MaskVertex(batch.builder, id);
            };
            renderer.getRenderOffset(entity, Mth.smoothstepDerivative((float)partialTick, (float)entity.yRotO, (float)entity.getYRot()), partialTick, poses, output, mc.getEntityRenderDispatcher().onResourceManagerReload(entity, partialTick));
        }
        this.target.clear(Minecraft.ON_OSX);
        if (this.vertices == null) {
            this.vertices = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        }
        for (Map.Entry<RenderType, Batch> entry : this.batches.entrySet()) {
            BufferBuilder.RenderedBuffer data;
            Batch batch = entry.getValue();
            if (!batch.used || (data = batch.builder.bufferSlice()) == null) continue;
            RenderType type2 = entry.getKey();
            type2.setupGlintTexturing();
            try {
                int texture = RenderSystem.getShaderTexture((int)0);
                this.target.blitToScreen(true);
                RenderSystem.disableBlend();
                RenderSystem.blendEquation((int)32774);
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc((int)515);
                RenderSystem.depthMask((boolean)true);
                RenderSystem.disableScissor();
                RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
                shader.getId("Sampler0", (Object)texture);
                shader.getId("SceneDepth", (Object)main.lambda$resize$1());
                shader.getId("TranslucentDepth", (Object)(translucent == null ? main.lambda$resize$1() : translucent.lambda$resize$1()));
                shader.getId("ItemDepth", (Object)(items == null ? main.lambda$resize$1() : items.lambda$resize$1()));
                EntityMaskCapture.shader.PROJECTION_MATRIX.set(projection);
                shader.parseUniformNode("TextureMat").set(RenderSystem.getTextureMatrix());
                this.vertices.drawWithShader();
                this.vertices.drawWithShader(data);
                shader.apply();
                this.vertices.lambda$drawWithShader$0();
                shader.clear();
                VertexBuffer._drawWithShader();
            }
            finally {
                type2.clearRenderState();
            }
        }
        int n = this.target.lambda$blitToScreen$4();
        ignored.close();
        RenderSystem.setShader(() -> previousShader);
        for (int i = 0; i < previousTextures.length; ++i) {
            RenderSystem.setShaderTexture((int)i, (int)previousTextures[i]);
        }
        RenderSystem.setShaderColor((float)previousColor[0], (float)previousColor[1], (float)previousColor[2], (float)previousColor[3]);
        RenderSystem.setTextureMatrix((Matrix4f)previousTextureMatrix);
        if (dither) {
            GL11.glEnable((int)3024);
        } else {
            GL11.glDisable((int)3024);
        }
        for (Batch batch : this.batches.values()) {
            if (!batch.builder.building()) continue;
            batch.builder.discard();
        }
        return n;
        {
            catch (Throwable throwable) {
                try {
                    try {
                        ignored.close();
                    }
                    catch (Throwable throwable2) {
                        throwable.addSuppressed(throwable2);
                    }
                    throw throwable;
                }
                catch (Throwable throwable3) {
                    RenderSystem.setShader(() -> previousShader);
                    for (int i = 0; i < previousTextures.length; ++i) {
                        RenderSystem.setShaderTexture((int)i, (int)previousTextures[i]);
                    }
                    RenderSystem.setShaderColor((float)previousColor[0], (float)previousColor[1], (float)previousColor[2], (float)previousColor[3]);
                    RenderSystem.setTextureMatrix((Matrix4f)previousTextureMatrix);
                    if (dither) {
                        GL11.glEnable((int)3024);
                    } else {
                        GL11.glDisable((int)3024);
                    }
                    for (Batch batch : this.batches.values()) {
                        if (!batch.builder.building()) continue;
                        batch.builder.discard();
                    }
                    throw throwable3;
                }
            }
        }
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.blitToScreen();
        }
        if (this.vertices != null) {
            this.vertices.close();
        }
        this.target = null;
        this.vertices = null;
        for (Batch batch : this.batches.values()) {
            batch.builder.discard();
        }
        this.batches.clear();
    }

    static {
        DROP = new MaskVertex(null, 0);
    }

    private static final class Batch {
        final BufferBuilder builder = new BufferBuilder(16384);
        boolean used;

        private Batch() {
        }
    }

    private static final class MaskVertex
    implements VertexConsumer {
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

        public VertexConsumer vertex(int r, int g, int b, int a) {
            this.alpha = a;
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
                this.output.vertex(this.x, this.y, this.z).vertex(this.id >> 16 & 0xFF, this.id >> 8 & 0xFF, this.id & 0xFF, this.alpha).vertex(this.u, this.v).endVertex();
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

