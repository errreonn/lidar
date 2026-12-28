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
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL15
 *  org.lwjgl.opengl.GL30
 *  org.lwjgl.system.MemoryUtil
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.client.scan.SphereCapture;
import com.lidarhorror.client.scan.SurfaceDistribution;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public class SurfaceAreaCapture
implements AutoCloseable {
    private static ShaderInstance shader;
    private RenderTarget target;
    private int vao;
    private int vbo;
    private long epoch = Long.MIN_VALUE;
    private SurfaceDistribution distribution;

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    public boolean ready(long epoch) {
        return this.target != null && this.epoch == epoch;
    }

    public int texture() {
        return this.target.lambda$blitToScreen$4();
    }

    public boolean weighted() {
        return this.distribution != null && !this.distribution.empty();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public SurfaceDistribution prepare(SphereCapture sphere, double range, long epoch) {
        if (shader == null) {
            throw new IllegalStateException("Surface area shader unavailable");
        }
        try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
            if (this.target == null) {
                this.target = new TextureTarget(1024, 512, false, Minecraft.ON_OSX);
                RenderSystem.bindTexture((int)this.target.lambda$blitToScreen$4());
                GL11.glTexImage2D((int)3553, (int)0, (int)33326, (int)this.target.width, (int)this.target.height, (int)0, (int)6403, (int)5126, (long)0L);
                GL11.glTexParameteri((int)3553, (int)33085, (int)2);
                GL11.glTexParameteri((int)3553, (int)10241, (int)9984);
                this.vao = GL30.glGenVertexArrays();
                this.vbo = GL15.glGenBuffers();
                GlStateManager._glBindVertexArray((int)this.vao);
                GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
                DefaultVertexFormat.POSITION.setupBufferState();
                FloatBuffer vertices = MemoryUtil.memAllocFloat((int)9);
                try {
                    vertices.put(new float[]{-1.0f, -1.0f, 0.0f, 3.0f, -1.0f, 0.0f, -1.0f, 3.0f, 0.0f}).flip();
                    GL15.glBufferData((int)34962, (FloatBuffer)vertices, (int)35044);
                }
                finally {
                    MemoryUtil.memFree((Buffer)vertices);
                }
            }
            BufferUploader.draw();
            this.target.blitToScreen(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask((boolean)false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableScissor();
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            GlStateManager._glBindVertexArray((int)this.vao);
            shader.getId("SphereScene", (Object)sphere.sceneTexture());
            shader.getId("SphereHidden", (Object)sphere.hiddenTexture());
            shader.getId("SphereFactors", (Object)sphere.factorTexture());
            shader.parseUniformNode("MaxRange").set((float)range);
            shader.apply();
            GL11.glDrawArrays((int)4, (int)0, (int)3);
            shader.clear();
            RenderSystem.bindTexture((int)this.target.lambda$blitToScreen$4());
            GL30.glGenerateMipmap((int)3553);
            GL15.glBindBuffer((int)35051, (int)0);
            GL11.glPixelStorei((int)3333, (int)1);
            GL11.glPixelStorei((int)3330, (int)0);
            GL11.glPixelStorei((int)3332, (int)0);
            GL11.glPixelStorei((int)3331, (int)0);
            FloatBuffer coarse = MemoryUtil.memAllocFloat((int)32768);
            try {
                GL11.glGetTexImage((int)3553, (int)2, (int)6403, (int)5126, (FloatBuffer)coarse);
                this.distribution = new SurfaceDistribution(coarse);
            }
            finally {
                MemoryUtil.memFree((Buffer)coarse);
            }
            this.epoch = epoch;
            SurfaceDistribution surfaceDistribution = this.distribution;
            return surfaceDistribution;
        }
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.blitToScreen();
        }
        this.target = null;
        if (this.vao != 0) {
            GL30.glDeleteVertexArrays((int)this.vao);
        }
        if (this.vbo != 0) {
            GL15.glDeleteBuffers((int)this.vbo);
        }
        this.vbo = 0;
        this.vao = 0;
        this.distribution = null;
        this.epoch = Long.MIN_VALUE;
    }
}

