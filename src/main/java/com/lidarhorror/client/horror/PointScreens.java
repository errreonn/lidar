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
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.joml.Vector3f
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL30
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.network.HorrorMessage;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class PointScreens {
    public static final ResourceLocation DEATH = new ResourceLocation("lidar", "textures/death_screen.png");
    private static final Map<PointMemory, LinkedHashMap<Integer, Frame>> BANKS = new IdentityHashMap<PointMemory, LinkedHashMap<Integer, Frame>>();
    private static final Matrix4f lastView = new Matrix4f();
    private static final Matrix4f lastProjection = new Matrix4f();
    private static Vec3 lastEye = Vec3.ZERO;
    private static ShaderInstance shader;
    private static int vao;

    public static void setShader(ShaderInstance value) {
        shader = value;
    }

    public static Collection<Frame> current() {
        LinkedHashMap<Integer, Frame> bank = BANKS.get(LidarClient.INSTANCE.memory());
        return bank == null ? List.of() : List.copyOf(bank.values());
    }

    public static void add(HorrorMessage message) {
        LinkedHashMap bank = BANKS.computeIfAbsent(LidarClient.INSTANCE.memory(), k -> new LinkedHashMap());
        Frame old = bank.put(message.id(), new Frame(message));
        if (old != null) {
            old.close();
        }
    }

    public static void captureCloud(RenderTarget cloud) {
        for (Frame frame : PointScreens.current()) {
            if (frame.kind != HitAftereffect.IMPACT_MEMORY.code || frame.image != null) continue;
            frame.image = new TextureTarget(cloud.width, cloud.height, false, Minecraft.ON_OSX);
            frame.image.blitToScreen(9728);
            RenderSystem.bindTexture((int)frame.image.lambda$blitToScreen$4());
            GL11.glTexImage2D((int)3553, (int)0, (int)34842, (int)cloud.width, (int)cloud.height, (int)0, (int)6408, (int)5126, (long)0L);
            GlStateManager._glBindFramebuffer((int)36008, (int)cloud.frameBufferId);
            GlStateManager._glBindFramebuffer((int)36009, (int)frame.image.frameBufferId);
            GL30.glBlitFramebuffer((int)0, (int)0, (int)cloud.width, (int)cloud.height, (int)0, (int)0, (int)cloud.width, (int)cloud.height, (int)16384, (int)9728);
        }
    }

    public static Set<Integer> debugSources(DebugView view) {
        LinkedHashSet<Integer> found = new LinkedHashSet<Integer>();
        for (Frame frame : PointScreens.current()) {
            if (!view.intersects(frame.bounds)) continue;
            LidarClient.INSTANCE.memory().sourceSeverity(frame.source, 2);
            found.add(frame.source);
        }
        return found;
    }

    public static void cure(int source) {
        Frame frame;
        LinkedHashMap<Integer, Frame> bank = BANKS.get(LidarClient.INSTANCE.memory());
        if (bank != null && (frame = (Frame)bank.remove(source)) != null) {
            frame.close();
        }
    }

    public static void forget(PointMemory memory) {
        LinkedHashMap<Integer, Frame> bank = BANKS.remove(memory);
        if (bank != null) {
            bank.values().forEach(Frame::close);
        }
    }

    public static void clearCurrent() {
        PointScreens.forget(LidarClient.INSTANCE.memory());
    }

    public static void clearAll() {
        for (LinkedHashMap<Integer, Frame> bank : BANKS.values()) {
            bank.values().forEach(Frame::close);
        }
        BANKS.clear();
        PointScreens.closeRenderer();
    }

    public static void closeRenderer() {
        if (vao != 0) {
            GL30.glDeleteVertexArrays((int)vao);
        }
        vao = 0;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void render(Matrix4f view, Matrix4f projection, Vec3 eye) {
        lastView.set((Matrix4fc)view);
        lastProjection.set((Matrix4fc)projection);
        lastEye = eye;
        if (shader == null || PointScreens.current().isEmpty()) {
            return;
        }
        try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
            BufferUploader.draw();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask((boolean)false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            GL11.glEnable((int)34370);
            if (vao == 0) {
                vao = GL30.glGenVertexArrays();
            }
            GlStateManager._glBindVertexArray((int)vao);
            for (Frame frame : PointScreens.current()) {
                if (frame.kind == HitAftereffect.IMPACT_MEMORY.code && frame.image == null) continue;
                if (frame.kind == HitAftereffect.IMPACT_MEMORY.code) {
                    shader.getId("Image", (Object)frame.image.lambda$blitToScreen$4());
                } else {
                    RenderSystem.setShaderTexture((int)0, (ResourceLocation)DEATH);
                    shader.getId("Image", (Object)RenderSystem.getShaderTexture((int)0));
                }
                Vec3 delta = frame.eye.multiply(eye);
                Matrix4f plane = new Matrix4f().translation((float)delta.x, (float)delta.y, (float)delta.z).mul((Matrix4fc)frame.plane);
                shader.parseUniformNode("FrozenPlane").set(plane);
                shader.parseUniformNode("View").set(view);
                shader.parseUniformNode("Projection").set(projection);
                shader.parseUniformNode("Grid").set((float)frame.columns, (float)frame.rows);
                shader.parseUniformNode("Kind").set(frame.kind);
                shader.parseUniformNode("PointSize").set((float)Minecraft.getInstance().lambda$clearResourcePacksOnError$4().width / (float)frame.columns * 0.78f);
                shader.apply();
                GL11.glDrawArrays((int)0, (int)0, (int)(frame.columns * frame.rows));
                shader.clear();
            }
        }
        finally {
            BufferUploader.draw();
        }
    }

    public static final class Frame {
        public final int source;
        public final int kind;
        public final int columns;
        public final int rows;
        public final Vec3 eye;
        public final Matrix4f plane;
        public final AABB bounds;
        RenderTarget image;

        Frame(HorrorMessage message) {
            this.source = message.id();
            this.kind = message.kind();
            this.eye = lastEye;
            this.plane = new Matrix4f((Matrix4fc)lastView).invert().scale(4.0f / lastProjection.m00(), 4.0f / lastProjection.m11(), 4.0f);
            RenderTarget target = Minecraft.getInstance().lambda$clearResourcePacksOnError$4();
            this.columns = Math.max(160, Math.min(720, target.width / 2));
            this.rows = Math.max(90, (int)((double)this.columns * (double)target.height / (double)target.width));
            AABB box = null;
            for (int x : new int[]{-1, 1}) {
                for (int y : new int[]{-1, 1}) {
                    Vector3f p = new Vector3f((float)x, (float)y, -1.0f).mulPosition((Matrix4fc)this.plane);
                    Vec3 at = this.eye.lambda$static$0((double)p.x, (double)p.y, (double)p.z);
                    AABB corner = new AABB(at, at);
                    box = box == null ? corner : box.clip(corner);
                }
            }
            this.bounds = box.inflate(0.03);
        }

        void close() {
            if (this.image != null) {
                this.image.blitToScreen();
                this.image = null;
            }
        }
    }
}

