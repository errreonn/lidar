/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.client.event.RenderLevelStageEvent
 *  net.minecraftforge.client.event.RenderLevelStageEvent$Stage
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL20
 *  org.lwjgl.system.MemoryUtil
 */
package com.lidarhorror.client.render;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.render.GpuPointPage;
import com.lidarhorror.client.render.PointPresentation;
import com.lidarhorror.client.render.VhsPostProcessor;
import com.lidarhorror.client.scan.SurfaceSampler;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.horror.HitAftereffect;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryUtil;

public class LidarRenderer
implements AutoCloseable {
    private static ShaderInstance shader;
    private final SurfaceSampler surfaceSampler = new SurfaceSampler();
    private final VhsPostProcessor vhs = new VhsPostProcessor();
    private final Matrix4f worldView = new Matrix4f();
    private final Matrix4f pageView = new Matrix4f();
    private GpuPointPage[] pages = new GpuPointPage[0];
    private ByteBuffer staging;
    private long memoryGeneration = -1L;
    private boolean capturedView;
    private int drawnPoints;
    private int drawnPages;
    private int uploadedPages;

    public static void setShader(ShaderInstance loadedShader) {
        shader = loadedShader;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            this.worldView.set((Matrix4fc)event.getPoseStack().last().pose());
            this.capturedView = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS && this.capturedView) {
            DebuggerClient.INSTANCE.frame(event, this.worldView);
            this.surfaceSampler.capture(event, this.worldView);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            Minecraft mc = Minecraft.getInstance();
            mc.getProfiler().incrementCounter("lidar_render");
            try {
                boolean showMemory;
                mc.lambda$clearResourcePacksOnError$4().blitToScreen(false);
                if (LidarClient.INSTANCE.isDark()) {
                    RenderSystem.clearColor((float)0.0f, (float)0.0f, (float)0.0f, (float)1.0f);
                    RenderSystem.clear((int)16384, (boolean)Minecraft.ON_OSX);
                }
                boolean bl = showMemory = !MemoryEffects.disarmed() && (LidarClient.INSTANCE.isActive() || MemoryEffects.forceDark());
                if (!showMemory) {
                    this.uploadedPages = 0;
                    this.drawnPages = 0;
                    this.drawnPoints = 0;
                }
                if (shader != null && this.capturedView && showMemory) {
                    if (LidarClient.INSTANCE.isDark() && this.vhs.isAvailable()) {
                        float time = ((float)(mc.level.getGameTime() % 120000L) + event.getPartialTick()) / 20.0f;
                        this.vhs.render(mc.lambda$clearResourcePacksOnError$4(), time, scale -> this.render(event, (float)scale));
                    } else {
                        this.vhs.close();
                        mc.lambda$clearResourcePacksOnError$4().blitToScreen(false);
                        this.render(event, 1.0f);
                    }
                }
                if (this.capturedView && showMemory) {
                    WorldImprints.render(this.worldView, event.getProjectionMatrix(), event.getCamera().getPosition());
                }
            }
            finally {
                this.capturedView = false;
                mc.getProfiler().pop();
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void render(RenderLevelStageEvent event, float pointScale) {
        boolean inside;
        int i;
        PointMemory memory = LidarClient.INSTANCE.memory();
        if (this.memoryGeneration != memory.generation()) {
            this.closePages();
            this.pages = new GpuPointPage[memory.pageCount()];
            for (i = 0; i < this.pages.length; ++i) {
                this.pages[i] = new GpuPointPage();
            }
            this.staging = MemoryUtil.memAlloc((int)131072);
            this.memoryGeneration = memory.generation();
        }
        if (this.pages.length < memory.pageCount()) {
            int previous = this.pages.length;
            this.pages = Arrays.copyOf(this.pages, memory.pageCount());
            for (int i2 = previous; i2 < this.pages.length; ++i2) {
                this.pages[i2] = new GpuPointPage();
            }
        }
        this.uploadedPages = 0;
        this.drawnPages = 0;
        this.drawnPoints = 0;
        for (i = 0; i < this.pages.length; ++i) {
            if (!memory.isDirty(i)) continue;
            this.pages[i].upload(memory, i, this.staging);
            memory.markUploaded(i);
            ++this.uploadedPages;
        }
        if (memory.size() == 0) {
            return;
        }
        boolean hadDepth = GL11.glIsEnabled((int)2929);
        boolean hadBlend = GL11.glIsEnabled((int)3042);
        boolean hadPointSize = GL11.glIsEnabled((int)34370);
        boolean oldDepthMask = GL11.glGetBoolean((int)2930);
        int oldDepthFunc = GL11.glGetInteger((int)2932);
        int oldProgram = GL11.glGetInteger((int)35725);
        int blendRgb = GL11.glGetInteger((int)32777);
        int blendAlpha = GL11.glGetInteger((int)34877);
        int srcRgb = GL11.glGetInteger((int)32969);
        int dstRgb = GL11.glGetInteger((int)32968);
        int srcAlpha = GL11.glGetInteger((int)32971);
        int dstAlpha = GL11.glGetInteger((int)32970);
        Vec3 camera = event.getCamera().getPosition();
        double range = (Double)LidarConfig.VISIBLE_DISTANCE.get();
        boolean bl = inside = HitAftermath.code() == HitAftereffect.INSIDE_ENTITY.code;
        if (inside) {
            range = Math.min(range, 1.15);
        }
        try {
            BufferUploader.draw();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask((boolean)false);
            RenderSystem.disableBlend();
            GL11.glEnable((int)34370);
            LidarRenderer.shader.PROJECTION_MATRIX.set(event.getProjectionMatrix());
            shader.parseUniformNode("PointSize").set(((Double)LidarConfig.POINT_SIZE.get()).floatValue() * (inside ? 0.18f : 1.0f));
            shader.parseUniformNode("PixelScale").set(PointPresentation.viewportScale(Minecraft.getInstance().lambda$clearResourcePacksOnError$4().height) * pointScale);
            shader.parseUniformNode("MaxDistance").set((float)range);
            shader.parseUniformNode("PointHalo").set(((Double)LidarConfig.POINT_HALO.get()).floatValue());
            for (GpuPointPage page : this.pages) {
                if (page.isEmpty() || !page.withinRange(camera, range * range) || !event.getFrustum().cubeInFrustum(page.bounds())) continue;
                this.pageView.set((Matrix4fc)this.worldView).translate((float)(page.originX - camera.x), (float)(page.originY - camera.y), (float)(page.originZ - camera.z));
                LidarRenderer.shader.MODEL_VIEW_MATRIX.set(this.pageView);
                shader.apply();
                if (this.drawnPages == 0) {
                    RenderSystem.enableBlend();
                    RenderSystem.blendEquation((int)32774);
                    RenderSystem.blendFuncSeparate((int)770, (int)771, (int)1, (int)771);
                }
                page.draw();
                ++this.drawnPages;
                this.drawnPoints += page.count();
            }
        }
        finally {
            shader.clear();
            GlStateManager._glUseProgram((int)oldProgram);
            GlStateManager._glBindVertexArray((int)0);
            BufferUploader.draw();
            if (!hadPointSize) {
                GL11.glDisable((int)34370);
            }
            RenderSystem.depthMask((boolean)oldDepthMask);
            RenderSystem.depthFunc((int)oldDepthFunc);
            GL20.glBlendEquationSeparate((int)blendRgb, (int)blendAlpha);
            RenderSystem.blendFuncSeparate((int)srcRgb, (int)dstRgb, (int)srcAlpha, (int)dstAlpha);
            if (hadDepth) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
            if (hadBlend) {
                RenderSystem.enableBlend();
            } else {
                RenderSystem.disableBlend();
            }
        }
    }

    public int drawnPoints() {
        return this.drawnPoints;
    }

    public int drawnPages() {
        return this.drawnPages;
    }

    public int uploadedPages() {
        return this.uploadedPages;
    }

    public SurfaceSampler surfaceSampler() {
        return this.surfaceSampler;
    }

    public VhsPostProcessor vhs() {
        return this.vhs;
    }

    @Override
    public void close() {
        this.closePages();
        WorldImprints.closeRenderer();
        this.surfaceSampler.close();
        this.vhs.close();
    }

    private void closePages() {
        for (GpuPointPage page : this.pages) {
            page.close();
        }
        this.pages = new GpuPointPage[0];
        if (this.staging != null) {
            MemoryUtil.memFree((Buffer)this.staging);
        }
        this.staging = null;
        this.memoryGeneration = -1L;
        this.uploadedPages = 0;
        this.drawnPages = 0;
        this.drawnPoints = 0;
    }
}

