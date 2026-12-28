/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.pipeline.RenderTarget
 *  com.mojang.blaze3d.pipeline.TextureTarget
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Matrix4f
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL15
 *  org.lwjgl.opengl.GL30
 *  org.lwjgl.system.MemoryUtil
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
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
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public class AnomalySurfaceCapture
implements AutoCloseable {
    private static ShaderInstance shader;
    private RenderTarget target;
    private int vao;
    private int vbo;
    private FloatBuffer staging;
    private int stagingSize;
    private final HiddenBlockSurface hiddenBlocks = new HiddenBlockSurface();
    private final Map<Key, AnomalyGeometry.Mesh> cache = new LinkedHashMap<Key, AnomalyGeometry.Mesh>(16, 0.75f, true){

        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, AnomalyGeometry.Mesh> item) {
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
        if (shader == null || mc.level == null) {
            return 0;
        }
        HiddenBlockSurface.Mesh blocks = this.hiddenBlocks.prepare(mc.level, origin, LidarClient.INSTANCE.range());
        List<HitAftermath.ScanMesh> aftermath = HitAftermath.meshes(origin);
        if (!HorrorClient.INSTANCE.hasManifestations() && blocks.materials().isEmpty() && aftermath.isEmpty()) {
            return 0;
        }
        boolean reference = perception == 3 && AnomalyFaceColors.available();
        HashMap<Integer, AnomalyFaceColors.Projection> projections = new HashMap<Integer, AnomalyFaceColors.Projection>();
        if (this.target == null || this.target.width != width || this.target.height != height) {
            if (this.target != null) {
                this.target.blitToScreen();
            }
            this.target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
            RenderSystem.bindTexture((int)this.target.lambda$blitToScreen$4());
            GL11.glTexImage2D((int)3553, (int)0, (int)34836, (int)width, (int)height, (int)0, (int)6408, (int)5126, (long)0L);
            this.target.blitToScreen(9728);
            this.target.blitToScreen(0.0f, 0.0f, 0.0f, 0.0f);
        }
        RenderSystem.disableScissor();
        RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
        RenderSystem.depthMask((boolean)true);
        this.target.clear(Minecraft.ON_OSX);
        this.target.blitToScreen(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc((int)515);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        BufferUploader.draw();
        if (this.vao == 0) {
            this.vao = GL30.glGenVertexArrays();
            this.vbo = GL15.glGenBuffers();
            GlStateManager._glBindVertexArray((int)this.vao);
            GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
            DefaultVertexFormat.POSITION.setupBufferState();
        } else {
            GlStateManager._glBindVertexArray((int)this.vao);
            GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
        }
        AnomalySurfaceCapture.shader.MODEL_VIEW_MATRIX.set(view);
        AnomalySurfaceCapture.shader.PROJECTION_MATRIX.set(projection);
        for (Map.Entry<Integer, float[]> entry : blocks.materials().entrySet()) {
            float[] vertices = entry.getValue();
            this.prepareStaging(vertices.length);
            for (int i = 0; i < vertices.length; i += 3) {
                this.staging.put((float)((double)vertices[i] + blocks.origin().x - origin.x)).put((float)((double)vertices[i + 1] + blocks.origin().y - origin.y)).put((float)((double)vertices[i + 2] + blocks.origin().z - origin.z));
            }
            this.staging.flip();
            GL15.glBufferData((int)34962, (FloatBuffer)this.staging, (int)35040);
            shader.parseUniformNode("SourceId").set((float)(-entry.getKey().intValue()));
            shader.parseUniformNode("Density").set(entry.getKey() % 64 == GhostMaterial.GLASS.code ? 0.28f : 1.0f);
            shader.parseUniformNode("ClipBottom").set(-1000000.0f);
            shader.parseUniformNode("ClipTop").set(1000000.0f);
            shader.apply();
            RenderSystem.disableBlend();
            GL11.glDrawArrays((int)4, (int)0, (int)(vertices.length / 3));
            shader.clear();
        }
        for (Manifestation manifestation : HorrorClient.INSTANCE.visible()) {
            boolean referencePart = reference && HorrorClient.INSTANCE.sourceColor(manifestation.id()) == -16776961;
            Key key = new Key(manifestation.form(), manifestation.meshHeight(), manifestation.seed(), referencePart);
            AnomalyGeometry.Mesh mesh = this.cache.computeIfAbsent(key, k -> AnomalyGeometry.build(k.form, k.height, k.seed, 0.0f, k.reference));
            if (referencePart && mesh.face() != null) {
                projections.put(manifestation.id(), AnomalyFaceColors.Projection.of(manifestation, mesh.face()));
            }
            float[] vertices = mesh.vertices();
            this.prepareStaging(vertices.length);
            double yaw = Math.toRadians(manifestation.yaw());
            double cos = Math.cos(yaw);
            double sin = Math.sin(yaw);
            double x = manifestation.x() - origin.x;
            double y = manifestation.y() + manifestation.modelOffsetY() - origin.y;
            double z = manifestation.z() - origin.z;
            for (int i = 0; i < vertices.length; i += 3) {
                this.staging.put((float)(x + (double)vertices[i] * cos - (double)vertices[i + 2] * sin));
                this.staging.put((float)(y + (double)vertices[i + 1]));
                this.staging.put((float)(z + (double)vertices[i] * sin + (double)vertices[i + 2] * cos));
            }
            this.staging.flip();
            GL15.glBufferData((int)34962, (FloatBuffer)this.staging, (int)35040);
            shader.parseUniformNode("SourceId").set((float)manifestation.id());
            shader.parseUniformNode("Density").set(manifestation.density());
            shader.parseUniformNode("ClipBottom").set((float)(manifestation.clipBottom() - origin.y));
            shader.parseUniformNode("ClipTop").set((float)(manifestation.clipTop() - origin.y));
            shader.apply();
            RenderSystem.disableBlend();
            GL11.glDrawArrays((int)4, (int)0, (int)(vertices.length / 3));
            shader.clear();
        }
        for (HitAftermath.ScanMesh scanMesh : aftermath) {
            float[] vertices = scanMesh.mesh().vertices();
            this.prepareStaging(vertices.length);
            double yaw = Math.toRadians(scanMesh.yaw());
            double cos = Math.cos(yaw);
            double sin = Math.sin(yaw);
            Vec3 at = scanMesh.position().multiply(origin);
            for (int i = 0; i < vertices.length; i += 3) {
                this.staging.put((float)(at.x + (double)vertices[i] * cos - (double)vertices[i + 2] * sin)).put((float)(at.y + (double)vertices[i + 1])).put((float)(at.z + (double)vertices[i] * sin + (double)vertices[i + 2] * cos));
            }
            this.staging.flip();
            GL15.glBufferData((int)34962, (FloatBuffer)this.staging, (int)35040);
            shader.parseUniformNode("SourceId").set((float)scanMesh.source());
            shader.parseUniformNode("Density").set(1.0f);
            shader.parseUniformNode("ClipBottom").set((float)(scanMesh.bottom() - origin.y));
            shader.parseUniformNode("ClipTop").set((float)(scanMesh.top() - origin.y));
            shader.apply();
            RenderSystem.disableBlend();
            GL11.glDrawArrays((int)4, (int)0, (int)(vertices.length / 3));
            shader.clear();
        }
        this.faceProjections = Map.copyOf(projections);
        return this.target.lambda$blitToScreen$4();
    }

    private void prepareStaging(int size) {
        if (this.stagingSize < size) {
            if (this.staging != null) {
                MemoryUtil.memFree((Buffer)this.staging);
            }
            this.staging = MemoryUtil.memAllocFloat((int)size);
            this.stagingSize = size;
        }
        this.staging.clear();
    }

    public void releaseTarget() {
        if (this.target != null) {
            this.target.blitToScreen();
        }
        this.target = null;
    }

    @Override
    public void close() {
        this.releaseTarget();
        this.hiddenBlocks.clear();
        if (this.vao != 0) {
            GL30.glDeleteVertexArrays((int)this.vao);
        }
        if (this.vbo != 0) {
            GL15.glDeleteBuffers((int)this.vbo);
        }
        this.vbo = 0;
        this.vao = 0;
        if (this.staging != null) {
            MemoryUtil.memFree((Buffer)this.staging);
        }
        this.staging = null;
        this.stagingSize = 0;
        this.cache.clear();
        this.faceProjections = Map.of();
    }

    private record Key(ManifestationForm form, float height, long seed, boolean reference) {
    }
}

