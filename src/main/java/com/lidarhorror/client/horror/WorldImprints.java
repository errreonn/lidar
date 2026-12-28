/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.pipeline.RenderTarget
 *  com.mojang.blaze3d.pipeline.TextureTarget
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferBuilder
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.VertexBuffer
 *  com.mojang.blaze3d.vertex.VertexBuffer$Usage
 *  com.mojang.blaze3d.vertex.VertexFormat$Mode
 *  com.mojang.blaze3d.vertex.VertexSorting
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.Font$DisplayMode
 *  net.minecraft.client.renderer.MultiBufferSource
 *  net.minecraft.client.renderer.MultiBufferSource$BufferSource
 *  net.minecraft.client.renderer.ShaderInstance
 *  net.minecraft.core.Vec3i
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.joml.Vector4f
 *  org.joml.Vector4fc
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL30
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.horror.PointScreens;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.network.HorrorMessage;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class WorldImprints {
    private static final Map<PointMemory, LinkedHashMap<Integer, Stamp>> BANKS = new IdentityHashMap<PointMemory, LinkedHashMap<Integer, Stamp>>();
    private static ShaderInstance shader;
    private static VertexBuffer quad;
    private static final BufferBuilder vertices;
    private static final MultiBufferSource.BufferSource textBuffers;
    private static final Matrix4f lastView;
    private static final Matrix4f lastProjection;
    private static Vec3 lastEye;

    public static void setShader(ShaderInstance value) {
        shader = value;
    }

    public static void add(HorrorMessage message) {
        if (message.kind() == HitAftereffect.IMPACT_MEMORY.code || message.kind() == HitAftereffect.FALSE_END.code) {
            PointScreens.add(message);
            return;
        }
        LinkedHashMap bank = BANKS.computeIfAbsent(LidarClient.INSTANCE.memory(), k -> new LinkedHashMap());
        Stamp old = bank.put(message.id(), new Stamp(message));
        if (old != null) {
            old.close();
        }
    }

    public static Collection<Stamp> current() {
        LinkedHashMap<Integer, Stamp> bank = BANKS.get(LidarClient.INSTANCE.memory());
        return bank == null ? List.of() : List.copyOf(bank.values());
    }

    public static void captureCloud(RenderTarget cloud) {
        PointScreens.captureCloud(cloud);
        for (Stamp stamp : WorldImprints.current()) {
            if (stamp.kind != HitAftereffect.IMPACT_MEMORY.code || stamp.image != null) continue;
            int width = 384;
            int height = Math.max(128, Math.min(384, (int)((double)width * ((double)cloud.height * 0.56) / ((double)cloud.width * 0.52))));
            stamp.image = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            stamp.image.blitToScreen(9729);
            RenderSystem.bindTexture((int)stamp.image.lambda$blitToScreen$4());
            GL11.glTexImage2D((int)3553, (int)0, (int)34842, (int)width, (int)height, (int)0, (int)6408, (int)5126, (long)0L);
            GlStateManager._glBindFramebuffer((int)36008, (int)cloud.frameBufferId);
            GlStateManager._glBindFramebuffer((int)36009, (int)stamp.image.frameBufferId);
            GL30.glBlitFramebuffer((int)((int)((double)cloud.width * 0.2)), (int)((int)((double)cloud.height * 0.24)), (int)((int)((double)cloud.width * 0.72)), (int)((int)((double)cloud.height * 0.8)), (int)0, (int)0, (int)width, (int)height, (int)16384, (int)9729);
        }
    }

    public static Set<Integer> debugSources(DebugView view) {
        LinkedHashSet<Integer> found = new LinkedHashSet<Integer>(PointScreens.debugSources(view));
        PointMemory m = LidarClient.INSTANCE.memory();
        for (Stamp stamp : WorldImprints.current()) {
            if (stamp.kind == HitAftereffect.IMPACT_MEMORY.code && stamp.image == null || !view.intersects(stamp.bounds)) continue;
            m.sourceSeverity(stamp.source, stamp.severity);
            found.add(stamp.source);
        }
        return found;
    }

    public static void cure(int source) {
        Stamp stamp;
        PointScreens.cure(source);
        LinkedHashMap<Integer, Stamp> bank = BANKS.get(LidarClient.INSTANCE.memory());
        if (bank != null && (stamp = (Stamp)bank.remove(source)) != null) {
            stamp.close();
        }
    }

    public static void forget(PointMemory memory) {
        PointScreens.forget(memory);
        LinkedHashMap<Integer, Stamp> bank = BANKS.remove(memory);
        if (bank != null) {
            bank.values().forEach(Stamp::close);
        }
    }

    public static void clearCurrent() {
        WorldImprints.forget(LidarClient.INSTANCE.memory());
    }

    public static void clearAll() {
        PointScreens.clearAll();
        for (LinkedHashMap<Integer, Stamp> bank : BANKS.values()) {
            bank.values().forEach(Stamp::close);
        }
        BANKS.clear();
        WorldImprints.closeRenderer();
    }

    public static void clearScanFrames() {
        PointScreens.clearCurrent();
    }

    public static void closeRenderer() {
        PointScreens.closeRenderer();
        if (quad != null) {
            quad.close();
            quad = null;
        }
    }

    public static void render(Matrix4f view, Matrix4f projection, Vec3 eye) {
        lastView.set((Matrix4fc)view);
        lastProjection.set((Matrix4fc)projection);
        lastEye = eye;
        WorldImprints.draw(0);
        PointScreens.render(view, projection, eye);
    }

    public static void renderOnly(int source) {
        WorldImprints.draw(source);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void draw(int only) {
        if (shader == null || WorldImprints.current().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ShaderInstance previous = RenderSystem.getShader();
        Matrix4f projection = new Matrix4f((Matrix4fc)RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        PoseStack stack = RenderSystem.getModelViewStack();
        stack.lambda$new$0();
        stack.setIdentity();
        RenderSystem.applyModelViewMatrix();
        try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
            RenderSystem.setProjectionMatrix((Matrix4f)lastProjection, (VertexSorting)VertexSorting.DISTANCE_TO_ORIGIN);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask((boolean)false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (quad == null) {
                quad = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            }
            for (Stamp stamp : WorldImprints.current()) {
                if (only != 0 && only != stamp.source || stamp.kind == HitAftereffect.IMPACT_MEMORY.code && stamp.image == null) continue;
                RenderSystem.disableDepthTest();
                RenderSystem.depthMask((boolean)false);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                WorldImprints.shader.MODEL_VIEW_MATRIX.set(lastView);
                WorldImprints.shader.PROJECTION_MATRIX.set(lastProjection);
                shader.parseUniformNode("Kind").set(stamp.kind);
                if (stamp.kind == HitAftereffect.IMPACT_MEMORY.code) {
                    shader.getId("Image", (Object)stamp.image.lambda$blitToScreen$4());
                } else {
                    RenderSystem.setShaderTexture((int)0, (ResourceLocation)AnomalyFaceColors.REFERENCE);
                    shader.getId("Image", (Object)RenderSystem.getShaderTexture((int)0));
                }
                vertices.lambda$intConsumer$1(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                for (int[] corner : new int[][]{{-1, 1}, {-1, -1}, {1, -1}, {1, 1}}) {
                    Vec3 at = stamp.center.multiply(lastEye).reverse(stamp.right.lambda$static$1((double)corner[0] * stamp.width / 2.0)).reverse(stamp.up.lambda$static$1((double)corner[1] * stamp.height / 2.0));
                    vertices.vertex(at.x, at.y, at.z).vertex((float)(corner[0] + 1) / 2.0f, (float)(corner[1] + 1) / 2.0f).endVertex();
                }
                quad.drawWithShader();
                quad.drawWithShader(vertices.end());
                shader.apply();
                quad.lambda$drawWithShader$0();
                shader.clear();
                VertexBuffer._drawWithShader();
                if (stamp.kind != HitAftereffect.FALSE_END.code) continue;
                Vec3 at = stamp.center.multiply(lastEye).reverse(stamp.normal.lambda$static$1(0.002));
                Matrix4f plane = new Matrix4f().setColumn(0, (Vector4fc)new Vector4f((float)stamp.right.x, (float)stamp.right.y, (float)stamp.right.z, 0.0f)).setColumn(1, (Vector4fc)new Vector4f((float)(-stamp.up.x), (float)(-stamp.up.y), (float)(-stamp.up.z), 0.0f)).setColumn(2, (Vector4fc)new Vector4f((float)stamp.normal.x, (float)stamp.normal.y, (float)stamp.normal.z, 0.0f)).setColumn(3, (Vector4fc)new Vector4f((float)at.x, (float)at.y, (float)at.z, 1.0f));
                Matrix4f transform = new Matrix4f((Matrix4fc)lastView).mul((Matrix4fc)plane).scale((float)stamp.width / 320.0f, (float)stamp.height / 200.0f, 1.0f).scale(2.0f);
                mc.font.lambda$new$0(stamp.text, (float)(-mc.font.getSplitter(stamp.text)) / 2.0f, -22.0f, -731691, false, transform, (MultiBufferSource)textBuffers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
                textBuffers.endBatch();
            }
        }
        finally {
            stack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix((Matrix4f)projection, (VertexSorting)sorting);
            RenderSystem.setShader(() -> previous);
        }
    }

    static {
        vertices = new BufferBuilder(512);
        textBuffers = MultiBufferSource.immediateWithBuffers((BufferBuilder)new BufferBuilder(4096));
        lastView = new Matrix4f();
        lastProjection = new Matrix4f();
        lastEye = Vec3.ZERO;
    }

    public static final class Stamp {
        public final int source;
        public final int kind;
        public final int severity;
        public final Vec3 center;
        public final Vec3 right;
        public final Vec3 up;
        public final Vec3 normal;
        public final double width;
        public final double height;
        public final AABB bounds;
        final String text;
        RenderTarget image;

        Stamp(HorrorMessage message) {
            this.source = message.id();
            this.kind = message.kind();
            this.severity = this.kind == HitAftereffect.FACE_IN_BLACK.code ? 3 : 2;
            Minecraft mc = Minecraft.getInstance();
            Vec3 eye = mc.player.getEyePosition();
            Vec3 look = mc.player.getLookAngle();
            BlockHitResult hit = mc.level.lambda$isBlockInLine$0(new ClipContext(eye, eye.reverse(look.lambda$static$1(LidarClient.INSTANCE.range())), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, (Entity)mc.player));
            this.normal = hit.getType() == HitResult.Type.BLOCK ? Vec3.lambda$static$1((Vec3i)hit.getDirection().getNormal()) : look.lambda$static$1(-1.0);
            this.center = (hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.reverse(look.lambda$static$1(8.0))).reverse(this.normal.lambda$static$1(0.025));
            Vec3 preferred = new Vec3(0.0, 1.0, 0.0);
            if (Math.abs(this.normal.y) > 0.9) {
                preferred = look.multiply(1.0, 0.0, 1.0).lambda$static$1(-1.0);
            }
            if (preferred.lengthSqr() < 0.01) {
                preferred = new Vec3(0.0, 0.0, 1.0);
            }
            this.right = preferred.z(this.normal).multiply();
            this.up = this.normal.z(this.right).multiply();
            this.width = Math.max(2.0, Math.min(8.0, this.center.length(eye) * 0.7));
            this.height = this.width * (this.kind == HitAftereffect.IMPACT_MEMORY.code ? 0.7 : 0.68);
            AABB box = new AABB(this.center, this.center);
            for (int x : new int[]{-1, 1}) {
                for (int y : new int[]{-1, 1}) {
                    Vec3 p = this.center.reverse(this.right.lambda$static$1((double)x * this.width / 2.0)).reverse(this.up.lambda$static$1((double)y * this.height / 2.0));
                    box = box.clip(new AABB(p, p));
                }
            }
            this.bounds = box.inflate(0.04);
            this.text = Component.translatable((String)"hit.lidar.death_fragment").getString();
        }

        void close() {
            if (this.image != null) {
                this.image.blitToScreen();
                this.image = null;
            }
        }
    }
}

