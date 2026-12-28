/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.pipeline.RenderTarget
 *  com.mojang.blaze3d.pipeline.TextureTarget
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.ShaderInstance
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL30
 */
package com.lidarhorror.client.render;

import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.client.render.PointPresentation;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.config.LidarConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class VhsPostProcessor
implements AutoCloseable {
    private static ShaderInstance shader;
    private RenderTarget cloud;
    private RenderTarget hitFrame;
    private int capturedHit;
    private int triangleVao;
    private int extraDraws;

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    public boolean isAvailable() {
        return shader != null;
    }

    public boolean isEnabled() {
        return shader != null && (Boolean)LidarConfig.VHS_ENABLED.get() != false && ((Double)LidarConfig.VHS_STRENGTH.get() > 0.0 || (Double)LidarConfig.VHS_SOFTNESS.get() > 0.0);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(RenderTarget output, float time, DoubleConsumer drawCloud) {
        float strength = this.isEnabled() ? ((Double)LidarConfig.VHS_STRENGTH.get()).floatValue() : 0.0f;
        float softness = this.isEnabled() ? ((Double)LidarConfig.VHS_SOFTNESS.get()).floatValue() : 0.0f;
        strength = Math.max(strength, HorrorClient.INSTANCE.interference() * 0.7f);
        int width = output.width;
        int height = output.height;
        try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
            boolean fresh;
            RenderSystem.disableScissor();
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            boolean bl = fresh = this.cloud == null || this.cloud.width != width || this.cloud.height != height;
            if (this.cloud == null) {
                this.cloud = new TextureTarget(width, height, false, Minecraft.ON_OSX);
                this.floatStorage(width, height);
                this.cloud.blitToScreen(0.0f, 0.0f, 0.0f, 1.0f);
                this.cloud.blitToScreen(9729);
            } else if (this.cloud.width != width || this.cloud.height != height) {
                this.cloud.blitToScreen(width, height, Minecraft.ON_OSX);
                this.floatStorage(width, height);
                this.cloud.blitToScreen(9729);
            }
            int requestedHit = HitAftermath.snapshotSource();
            if (requestedHit != 0 && requestedHit != this.capturedHit && !fresh) {
                this.captureHitFrame(width, height);
                this.capturedHit = requestedHit;
            }
            if (!fresh) {
                WorldImprints.captureCloud(this.cloud);
            }
            this.cloud.clear(Minecraft.ON_OSX);
            this.cloud.blitToScreen(true);
            drawCloud.accept((double)height / (double)output.height);
            if (fresh) {
                WorldImprints.captureCloud(this.cloud);
            }
            if (requestedHit != 0 && requestedHit != this.capturedHit) {
                this.captureHitFrame(width, height);
                this.capturedHit = requestedHit;
            }
            output.blitToScreen(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask((boolean)false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableScissor();
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            BufferUploader.draw();
            if (this.triangleVao == 0) {
                this.triangleVao = GL30.glGenVertexArrays();
            }
            GlStateManager._glBindVertexArray((int)this.triangleVao);
            shader.getId("CloudSampler", (Object)this.cloud.lambda$blitToScreen$4());
            shader.getId("HistorySampler", (Object)(this.hitFrame == null ? this.cloud.lambda$blitToScreen$4() : this.hitFrame.lambda$blitToScreen$4()));
            shader.parseUniformNode("HitKind").set(HitAftermath.code());
            shader.parseUniformNode("HitProgress").set(HitAftermath.progress());
            shader.parseUniformNode("HitStrength").set(HitAftermath.strength());
            shader.parseUniformNode("HitRecovery").set(HitAftermath.recovery());
            shader.parseUniformNode("HitShift").set(HitAftermath.shiftX(), HitAftermath.shiftY());
            shader.parseUniformNode("SourceSize").set((float)width, (float)height);
            shader.parseUniformNode("DisplaySize").set((float)output.width, (float)output.height);
            shader.parseUniformNode("PixelScale").set(PointPresentation.viewportScale(output.height));
            shader.parseUniformNode("Time").set(time);
            shader.parseUniformNode("Strength").set(strength);
            shader.parseUniformNode("Softness").set(softness);
            shader.parseUniformNode("AnomalyNoise").set(HorrorClient.INSTANCE.interference());
            try {
                shader.apply();
                GL11.glDrawArrays((int)4, (int)0, (int)3);
                this.extraDraws = 1;
            }
            finally {
                shader.clear();
            }
        }
    }

    public int extraDraws() {
        return this.extraDraws;
    }

    public boolean hasTarget() {
        return this.cloud != null;
    }

    private void captureHitFrame(int width, int height) {
        if (this.hitFrame != null && (this.hitFrame.width != width || this.hitFrame.height != height)) {
            this.hitFrame.blitToScreen();
            this.hitFrame = null;
        }
        if (this.hitFrame == null) {
            this.hitFrame = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            this.hitFrame.blitToScreen(9729);
            RenderSystem.bindTexture((int)this.hitFrame.lambda$blitToScreen$4());
            GL11.glTexImage2D((int)3553, (int)0, (int)34842, (int)width, (int)height, (int)0, (int)6408, (int)5126, (long)0L);
        }
        GlStateManager._glBindFramebuffer((int)36008, (int)this.cloud.frameBufferId);
        GlStateManager._glBindFramebuffer((int)36009, (int)this.hitFrame.frameBufferId);
        GL30.glBlitFramebuffer((int)0, (int)0, (int)width, (int)height, (int)0, (int)0, (int)width, (int)height, (int)16384, (int)9728);
    }

    private void floatStorage(int width, int height) {
        RenderSystem.bindTexture((int)this.cloud.lambda$blitToScreen$4());
        GL11.glTexImage2D((int)3553, (int)0, (int)34842, (int)width, (int)height, (int)0, (int)6408, (int)5126, (long)0L);
    }

    @Override
    public void close() {
        if (this.hitFrame != null) {
            this.hitFrame.blitToScreen();
            this.hitFrame = null;
        }
        this.capturedHit = 0;
        if (this.cloud != null) {
            this.cloud.blitToScreen();
            this.cloud = null;
        }
        if (this.triangleVao != 0) {
            GL30.glDeleteVertexArrays((int)this.triangleVao);
        }
        this.extraDraws = 0;
        this.triangleVao = 0;
    }
}

