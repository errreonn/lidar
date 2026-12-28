/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.pipeline.RenderTarget
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.client.event.RenderLevelStageEvent
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL15
 *  org.lwjgl.opengl.GL30
 *  org.lwjgl.opengl.GL32
 *  org.lwjgl.system.MemoryUtil
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.AnomalySurfaceCapture;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.NegativeSpace;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.memory.SurfaceEraser;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.client.scan.EntityMaskCapture;
import com.lidarhorror.client.scan.HiddenBlockColors;
import com.lidarhorror.client.scan.PerceptionColors;
import com.lidarhorror.client.scan.SphereCapture;
import com.lidarhorror.client.scan.SurfaceAreaCapture;
import com.lidarhorror.horror.HitAftereffect;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

public class SurfaceSampler
implements AutoCloseable {
    public static final int GEOMETRY_COLOR = -522133249;
    public static final int MAX_SAMPLES = 65536;
    private static final int OUTPUT_WIDTH = 8192;
    private static final int OUTPUT_HEIGHT = 8;
    private static ShaderInstance shader;
    private static ShaderInstance sphereShader;
    private final SphereCapture sphere = new SphereCapture();
    private final SurfaceAreaCapture sphereArea = new SurfaceAreaCapture();
    private boolean sphereAllocated;
    private final Matrix4f sphereHudProjection = new Matrix4f();
    private final Matrix4f inverseViewProjection = new Matrix4f();
    private final Readback[] readbacks = new Readback[]{new Readback(), new Readback(), new Readback()};
    private final EntityMaskCapture entityMask = new EntityMaskCapture();
    private final AnomalySurfaceCapture anomalySurface = new AnomalySurfaceCapture();
    private FloatBuffer samples;
    private int framebuffer;
    private int texture;
    private int vao;
    private int vbo;
    private int head;
    private int queued;
    private long submittedSamples;
    private long acceptedSamples;
    private long submittedFrames;

    public Matrix4f sphereHudProjection() {
        return this.sphereHudProjection;
    }

    public SphereCapture sphereCapture() {
        return this.sphere;
    }

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
        PerceptionColors.reload();
        HiddenBlockColors.reload();
    }

    public static void setSphereShader(ShaderInstance loaded) {
        sphereShader = loaded;
    }

    public void capture(RenderLevelStageEvent event, Matrix4f view) {
        LidarClient client = LidarClient.INSTANCE;
        boolean deflected = HitAftermath.code() == HitAftereffect.WRONG_DIRECTION.code;
        boolean prepared = true;
        if (deflected) {
            try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
                prepared = this.sphere.prepareDeflected(event.getCamera().getPosition());
            }
            this.sphereAllocated = true;
        }
        client.sensorPreparing(!(prepared &= NegativeSpace.prepare()));
        boolean held = client.updateScanInput();
        if (!NegativeSpace.prepare()) {
            client.holdAcquisition();
            prepared = false;
        }
        this.poll(client.memory(), client.epoch(), held);
        HitAftermath.frame();
        NegativeSpace.apply();
        boolean redirect = HitAftermath.redirecting();
        if (!client.isSphereScan() && !deflected && this.sphereAllocated) {
            this.sphere.close();
            this.sphereArea.close();
            this.sphereAllocated = false;
        }
        if (client.sweepEmissionComplete() && this.queued == 0) {
            client.finishSweep();
            return;
        }
        if (!prepared || !client.canEmit() || shader == null || this.queued == this.readbacks.length) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.lambda$clearResourcePacksOnError$4();
        try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
            int maskTexture;
            boolean useEntityMask;
            if (this.samples == null) {
                this.initialize();
            }
            RenderTarget translucent = Minecraft.useShaderTransparency() ? event.getLevelRenderer().getTranslucentTarget() : null;
            RenderTarget items = Minecraft.useShaderTransparency() ? event.getLevelRenderer().getItemEntityTarget() : null;
            Vec3 origin = event.getCamera().getPosition();
            PerceptionColors.Frame colors = PerceptionColors.capture(client.upgrades(), event.getPartialTick(), origin, client.range());
            if (client.isSphereScan() || redirect) {
                int count;
                this.sphereHudProjection.set((Matrix4fc)event.getProjectionMatrix()).mul((Matrix4fc)view);
                this.sphereAllocated = true;
                this.sphere.capture(origin, event.getPartialTick(), colors, 63);
                if (client.isSphereScan() && !this.sphereArea.ready(client.epoch())) {
                    client.sphereSurfaces(this.sphereArea.prepare(this.sphere, client.range(), client.epoch()));
                    client.spherePrepared();
                }
                if ((count = client.writeSamples(this.samples, event.getProjectionMatrix(), main.width, main.height)) == 0) {
                    return;
                }
                this.inverseViewProjection.set((Matrix4fc)event.getProjectionMatrix()).mul((Matrix4fc)view).invert();
                this.captureSphere(count, client, origin, colors, redirect);
                return;
            }
            int count = client.writeSamples(this.samples, event.getProjectionMatrix(), main.width, main.height);
            if (count == 0) {
                return;
            }
            boolean bl = useEntityMask = colors.tier() == 1 || colors.tier() == 2;
            if (useEntityMask) {
                maskTexture = this.entityMask.capture(colors, origin, view, event.getProjectionMatrix(), event.getPartialTick(), main, translucent, items);
            } else {
                this.entityMask.close();
                maskTexture = main.lambda$blitToScreen$4();
            }
            int anomalyTexture = this.anomalySurface.capture(origin, view, event.getProjectionMatrix(), main.width, main.height, colors.tier());
            if (anomalyTexture == 0) {
                this.anomalySurface.releaseTarget();
            }
            BufferUploader.draw();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask((boolean)false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableScissor();
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            GL11.glEnable((int)34370);
            GlStateManager._glBindFramebuffer((int)36160, (int)this.framebuffer);
            RenderSystem.viewport((int)0, (int)0, (int)8192, (int)8);
            GlStateManager._glBindVertexArray((int)this.vao);
            GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
            GL15.glBufferData((int)34962, (FloatBuffer)this.samples, (int)35040);
            this.inverseViewProjection.set((Matrix4fc)event.getProjectionMatrix()).mul((Matrix4fc)view).invert();
            shader.parseUniformNode("InverseViewProjection").set(this.inverseViewProjection);
            shader.parseUniformNode("InputSize").set((float)main.width, (float)main.height);
            shader.parseUniformNode("OutputWidth").set(8192.0f);
            shader.parseUniformNode("OutputHeight").set(8.0f);
            shader.parseUniformNode("MaxRange").set((float)client.range());
            shader.getId("SceneDepth", (Object)main.lambda$resize$1());
            shader.getId("TranslucentDepth", (Object)(translucent == null ? main.lambda$resize$1() : translucent.lambda$resize$1()));
            shader.getId("ItemDepth", (Object)(items == null ? main.lambda$resize$1() : items.lambda$resize$1()));
            shader.getId("SceneColor", (Object)main.lambda$blitToScreen$4());
            shader.getId("TranslucentColor", (Object)(translucent == null ? main.lambda$blitToScreen$4() : translucent.lambda$blitToScreen$4()));
            shader.getId("ItemColor", (Object)(items == null ? main.lambda$blitToScreen$4() : items.lambda$blitToScreen$4()));
            shader.parseUniformNode("CaptureColor").set(colors.tier() == 3 ? 1 : 0);
            shader.getId("EntityMask", (Object)maskTexture);
            shader.parseUniformNode("EntityMaskEnabled").set(useEntityMask ? 1 : 0);
            shader.getId("AnomalySurface", (Object)(anomalyTexture == 0 ? main.lambda$blitToScreen$4() : anomalyTexture));
            shader.parseUniformNode("AnomalyEnabled").set(anomalyTexture == 0 ? 0 : 1);
            shader.apply();
            GL11.glDrawArrays((int)0, (int)0, (int)count);
            shader.clear();
            Readback slot = this.readbacks[(this.head + this.queued) % this.readbacks.length];
            GL15.glBindBuffer((int)35051, (int)slot.pbo);
            GL11.glPixelStorei((int)3333, (int)1);
            GL11.glPixelStorei((int)3330, (int)0);
            GL11.glPixelStorei((int)3332, (int)0);
            GL11.glPixelStorei((int)3331, (int)0);
            SurfaceSampler.readPixels(count);
            slot.fence = GL32.glFenceSync((int)37143, (int)0);
            slot.count = count;
            slot.epoch = client.epoch();
            slot.origin = origin;
            slot.shutterSeconds = client.memory().shutterSeconds();
            slot.colors = colors;
            slot.faces = this.anomalySurface.faceProjections();
            slot.negatives = HorrorClient.INSTANCE.negativeSources();
            slot.sphereStripe = Double.NaN;
            slot.deflectedSphere = false;
            slot.captureEffects();
            ++this.queued;
            this.submittedSamples += (long)count;
            ++this.submittedFrames;
        }
    }

    private void captureSphere(int count, LidarClient client, Vec3 origin, PerceptionColors.Frame colors, boolean redirect) {
        if (sphereShader == null) {
            throw new IllegalStateException("360 gather shader unavailable");
        }
        BufferUploader.draw();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.disableScissor();
        RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
        GL11.glEnable((int)34370);
        GlStateManager._glBindFramebuffer((int)36160, (int)this.framebuffer);
        RenderSystem.viewport((int)0, (int)0, (int)8192, (int)8);
        GlStateManager._glBindVertexArray((int)this.vao);
        GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
        GL15.glBufferData((int)34962, (FloatBuffer)this.samples, (int)35040);
        sphereShader.getId("SphereScene", (Object)this.sphere.sceneTexture());
        sphereShader.getId("SphereHidden", (Object)this.sphere.hiddenTexture());
        sphereShader.getId("SphereWeights", (Object)(client.isSphereScan() ? this.sphereArea.texture() : this.sphere.factorTexture()));
        sphereShader.parseUniformNode("Weighted").set(client.isSphereScan() && this.sphereArea.weighted() ? 1 : 0);
        sphereShader.parseUniformNode("ScreenSamples").set(client.isSphereScan() ? 0 : 1);
        sphereShader.parseUniformNode("InverseViewProjection").set(this.inverseViewProjection);
        RenderTarget main = Minecraft.getInstance().lambda$clearResourcePacksOnError$4();
        sphereShader.parseUniformNode("InputSize").set((float)main.width, (float)main.height);
        HitAftermath.redirectUniforms(sphereShader, origin);
        sphereShader.parseUniformNode("OutputWidth").set(8192.0f);
        sphereShader.parseUniformNode("OutputHeight").set(8.0f);
        sphereShader.parseUniformNode("MaxRange").set((float)client.range());
        sphereShader.apply();
        GL11.glDrawArrays((int)0, (int)0, (int)count);
        sphereShader.clear();
        Readback slot = this.readbacks[(this.head + this.queued) % this.readbacks.length];
        GL15.glBindBuffer((int)35051, (int)slot.pbo);
        GL11.glPixelStorei((int)3333, (int)1);
        GL11.glPixelStorei((int)3330, (int)0);
        GL11.glPixelStorei((int)3332, (int)0);
        GL11.glPixelStorei((int)3331, (int)0);
        SurfaceSampler.readPixels(count);
        slot.fence = GL32.glFenceSync((int)37143, (int)0);
        slot.count = count;
        slot.epoch = client.epoch();
        slot.origin = origin;
        slot.shutterSeconds = client.memory().shutterSeconds();
        slot.colors = colors;
        slot.faces = this.sphere.faces();
        slot.negatives = HorrorClient.INSTANCE.negativeSources();
        slot.sphereStripe = client.isSphereScan() ? client.sphereStripeY() : Double.NaN;
        slot.deflectedSphere = redirect && client.isSphereScan();
        slot.captureEffects();
        ++this.queued;
        this.submittedSamples += (long)count;
        ++this.submittedFrames;
    }

    private static void readPixels(int count) {
        GL11.glReadPixels((int)0, (int)0, (int)Math.min(count, 8192), (int)((count + 8192 - 1) / 8192), (int)6408, (int)5126, (long)0L);
    }

    private void initialize() {
        this.samples = MemoryUtil.memAllocFloat((int)196608);
        this.framebuffer = GL30.glGenFramebuffers();
        this.texture = GlStateManager._genTexture();
        RenderSystem.bindTexture((int)this.texture);
        GL11.glTexImage2D((int)3553, (int)0, (int)34836, (int)8192, (int)8, (int)0, (int)6408, (int)5126, (long)0L);
        GL11.glTexParameteri((int)3553, (int)10241, (int)9728);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9728);
        GlStateManager._glBindFramebuffer((int)36160, (int)this.framebuffer);
        GL30.glFramebufferTexture2D((int)36160, (int)36064, (int)3553, (int)this.texture, (int)0);
        GL11.glDrawBuffer((int)36064);
        GL11.glReadBuffer((int)36064);
        if (GL30.glCheckFramebufferStatus((int)36160) != 36053) {
            throw new IllegalStateException("LIDAR surface sampler framebuffer is incomplete");
        }
        this.vao = GL30.glGenVertexArrays();
        this.vbo = GL15.glGenBuffers();
        GlStateManager._glBindVertexArray((int)this.vao);
        GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
        DefaultVertexFormat.POSITION.setupBufferState();
        for (Readback slot : this.readbacks) {
            slot.pbo = GL15.glGenBuffers();
            GL15.glBindBuffer((int)35051, (int)slot.pbo);
            GL15.glBufferData((int)35051, (long)0x100000L, (int)35041);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void poll(PointMemory memory, long epoch, boolean held) {
        if (this.queued == 0) {
            return;
        }
        int oldPackBuffer = GL11.glGetInteger((int)35053);
        try {
            while (this.queued > 0) {
                Readback slot = this.readbacks[this.head];
                int status = GL32.glClientWaitSync((long)slot.fence, (int)0, (long)0L);
                if (status == 37147) {
                    break;
                }
                if (status == 37149) {
                    throw new IllegalStateException("LIDAR GPU readback fence failed");
                }
                if (held && epoch == slot.epoch && (!HitAftermath.reversing() || slot.eraser != null)) {
                    if (Double.isFinite(slot.sphereStripe)) {
                        LidarClient.INSTANCE.sphereStripeRead(slot.sphereStripe);
                    }
                    GL15.glBindBuffer((int)35051, (int)slot.pbo);
                    ByteBuffer bytes = GL30.glMapBufferRange((int)35051, (long)0L, (long)((long)slot.count * 16L), (int)1);
                    if (bytes == null) {
                        throw new IllegalStateException("LIDAR GPU readback mapping failed");
                    }
                    try {
                        bytes.order(ByteOrder.nativeOrder());
                        long acceptedBefore = this.acceptedSamples;
                        double directionSum = 0.0;
                        int directionCount = 0;
                        for (int i = 0; i < slot.count; ++i) {
                            float x = bytes.getFloat();
                            float y = bytes.getFloat();
                            float z = bytes.getFloat();
                            float valid = bytes.getFloat();
                            if (valid == 0.0f || !Float.isFinite(valid) || !Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) continue;
                            if (slot.deflectedSphere) {
                                directionSum += (double)y / Math.sqrt(x * x + y * y + z * z);
                                ++directionCount;
                            }
                            int dropout = i * -1640531527 + slot.effectSeed;
                            dropout ^= dropout >>> 16;
                            if (slot.dropRate > 0.0f && (float)(dropout & 0xFFFF) / 65536.0f < slot.dropRate) continue;
                            double worldX = slot.origin.x + (double)x;
                            double worldY = slot.origin.y + (double)y;
                            double worldZ = slot.origin.z + (double)z;
                            if (slot.eraser != null) {
                                slot.eraser.hit(worldX, worldY, worldZ);
                                continue;
                            }
                            if (valid < -8000000.0f) {
                                int color;
                                HorrorClient horror = HorrorClient.INSTANCE;
                                int source = (int)(-valid) - 8000000;
                                if (!horror.allowCaptured(source)) continue;
                                AnomalyFaceColors.Projection face = slot.faces.get(source);
                                int n = color = face == null ? horror.sourceColor(source) : face.color(worldX, worldY, worldZ, horror.sourceColor(source));
                                if (slot.negatives.contains(source)) {
                                    NegativeSpace.hit(source, slot.origin, worldX, worldY, worldZ);
                                    continue;
                                }
                                memory.addTagged(worldX, worldY, worldZ, color, slot.shutterSeconds, source);
                                horror.recordHit(source);
                                ++this.acceptedSamples;
                                continue;
                            }
                            if (valid < -4000000.0f) {
                                int code = (int)(-valid) - 4000000;
                                MemoryEffects.capture(memory, slot.origin, worldX, worldY, worldZ, HiddenBlockColors.resolve(code, slot.colors.tier(), worldX, worldY, worldZ), slot.shutterSeconds);
                                ++this.acceptedSamples;
                                continue;
                            }
                            int color = valid < 0.0f ? PerceptionColors.entityColor(slot.colors, (int)(-valid)) : PerceptionColors.resolve(slot.colors, slot.origin, worldX, worldY, worldZ, (int)valid - 1);
                            MemoryEffects.capture(memory, slot.origin, worldX, worldY, worldZ, color, slot.shutterSeconds);
                            ++this.acceptedSamples;
                        }
                        if (slot.deflectedSphere && directionCount > 0) {
                            SurfaceSampler.clientStripe(directionSum / (double)directionCount);
                        }
                        HitAftermath.samples(slot.effectSource, (int)(this.acceptedSamples - acceptedBefore));
                    }
                    finally {
                        GL15.glUnmapBuffer((int)35051);
                    }
                }
                GL32.glDeleteSync((long)slot.fence);
                slot.fence = 0L;
                slot.origin = null;
                slot.colors = null;
                slot.faces = Map.of();
                if (slot.eraser != null) {
                    slot.eraser.release();
                }
                slot.eraser = null;
                this.head = (this.head + 1) % this.readbacks.length;
                --this.queued;
            }
        }
        finally {
            GL15.glBindBuffer((int)35051, (int)oldPackBuffer);
        }
    }

    private static void clientStripe(double y) {
        LidarClient.INSTANCE.sphereStripeRead(y);
    }

    public long submittedSamples() {
        return this.submittedSamples;
    }

    public long acceptedSamples() {
        return this.acceptedSamples;
    }

    public long submittedFrames() {
        return this.submittedFrames;
    }

    @Override
    public void close() {
        this.sphere.close();
        this.sphereArea.close();
        this.sphereAllocated = false;
        this.anomalySurface.close();
        this.entityMask.close();
        for (Readback slot : this.readbacks) {
            if (slot.fence != 0L) {
                GL32.glDeleteSync((long)slot.fence);
            }
            if (slot.pbo != 0) {
                GL15.glDeleteBuffers((int)slot.pbo);
            }
            slot.fence = 0L;
            slot.pbo = 0;
            slot.origin = null;
            slot.colors = null;
            slot.faces = Map.of();
            if (slot.eraser != null) {
                slot.eraser.release();
            }
            slot.eraser = null;
        }
        if (this.vbo != 0) {
            GL15.glDeleteBuffers((int)this.vbo);
        }
        if (this.vao != 0) {
            GL30.glDeleteVertexArrays((int)this.vao);
        }
        if (this.texture != 0) {
            GlStateManager._deleteTexture((int)this.texture);
        }
        if (this.framebuffer != 0) {
            GL30.glDeleteFramebuffers((int)this.framebuffer);
        }
        if (this.samples != null) {
            MemoryUtil.memFree((Buffer)this.samples);
        }
        this.samples = null;
        this.queued = 0;
        this.head = 0;
        this.vbo = 0;
        this.vao = 0;
        this.texture = 0;
        this.framebuffer = 0;
        this.submittedFrames = 0L;
        this.acceptedSamples = 0L;
        this.submittedSamples = 0L;
    }

    private static final class Readback {
        SurfaceEraser eraser;
        int effectSource;
        int effectSeed;
        float dropRate;
        boolean deflectedSphere;
        int pbo;
        int count;
        long fence;
        long epoch;
        double shutterSeconds;
        double sphereStripe = Double.NaN;
        Vec3 origin;
        PerceptionColors.Frame colors;
        Map<Integer, AnomalyFaceColors.Projection> faces = Map.of();
        Set<Integer> negatives = Set.of();

        private Readback() {
        }

        void captureEffects() {
            this.eraser = HitAftermath.eraser();
            if (this.eraser != null) {
                this.eraser.retain();
            }
            this.effectSource = HitAftermath.source();
            this.dropRate = HitAftermath.dropRate();
            this.effectSeed = (int)(this.epoch * 12345L + Minecraft.getInstance().level.getGameTime());
        }
    }
}

