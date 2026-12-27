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
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class WorldImprints {
   private static final Map<PointMemory, LinkedHashMap<Integer, WorldImprints.Stamp>> BANKS = new IdentityHashMap<>();
   private static ShaderInstance shader;
   private static VertexBuffer quad;
   private static final BufferBuilder vertices = new BufferBuilder(512);
   private static final BufferSource textBuffers = MultiBufferSource.immediate(new BufferBuilder(4096));
   private static final Matrix4f lastView = new Matrix4f();
   private static final Matrix4f lastProjection = new Matrix4f();
   private static Vec3 lastEye = Vec3.ZERO;

   public static void setShader(ShaderInstance value) {
      shader = value;
   }

   public static void add(HorrorMessage message) {
      if (message.kind() != HitAftereffect.IMPACT_MEMORY.code && message.kind() != HitAftereffect.FALSE_END.code) {
         LinkedHashMap<Integer, WorldImprints.Stamp> bank = BANKS.computeIfAbsent(LidarClient.INSTANCE.memory(), k -> new LinkedHashMap<>());
         WorldImprints.Stamp old = bank.put(message.id(), new WorldImprints.Stamp(message));
         if (old != null) {
            old.close();
         }
      } else {
         PointScreens.add(message);
      }
   }

   public static Collection<WorldImprints.Stamp> current() {
      LinkedHashMap<Integer, WorldImprints.Stamp> bank = BANKS.get(LidarClient.INSTANCE.memory());
      return bank == null ? List.of() : List.copyOf(bank.values());
   }

   public static void captureCloud(RenderTarget cloud) {
      PointScreens.captureCloud(cloud);

      for (WorldImprints.Stamp stamp : current()) {
         if (stamp.kind == HitAftereffect.IMPACT_MEMORY.code && stamp.image == null) {
            int width = 384;
            int height = Math.max(128, Math.min(384, (int)(width * (cloud.height * 0.56) / (cloud.width * 0.52))));
            stamp.image = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            stamp.image.setFilterMode(9729);
            RenderSystem.bindTexture(stamp.image.getColorTextureId());
            GL11.glTexImage2D(3553, 0, 34842, width, height, 0, 6408, 5126, 0L);
            GlStateManager._glBindFramebuffer(36008, cloud.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, stamp.image.frameBufferId);
            GL30.glBlitFramebuffer(
               (int)(cloud.width * 0.2),
               (int)(cloud.height * 0.24),
               (int)(cloud.width * 0.72),
               (int)(cloud.height * 0.8),
               0,
               0,
               width,
               height,
               16384,
               9729
            );
         }
      }
   }

   public static Set<Integer> debugSources(DebugView view) {
      LinkedHashSet<Integer> found = new LinkedHashSet<>(PointScreens.debugSources(view));
      PointMemory m = LidarClient.INSTANCE.memory();

      for (WorldImprints.Stamp stamp : current()) {
         if ((stamp.kind != HitAftereffect.IMPACT_MEMORY.code || stamp.image != null) && view.intersects(stamp.bounds)) {
            m.sourceSeverity(stamp.source, stamp.severity);
            found.add(stamp.source);
         }
      }

      return found;
   }

   public static void cure(int source) {
      PointScreens.cure(source);
      LinkedHashMap<Integer, WorldImprints.Stamp> bank = BANKS.get(LidarClient.INSTANCE.memory());
      if (bank != null) {
         WorldImprints.Stamp stamp = bank.remove(source);
         if (stamp != null) {
            stamp.close();
         }
      }
   }

   public static void forget(PointMemory memory) {
      PointScreens.forget(memory);
      LinkedHashMap<Integer, WorldImprints.Stamp> bank = BANKS.remove(memory);
      if (bank != null) {
         bank.values().forEach(WorldImprints.Stamp::close);
      }
   }

   public static void clearCurrent() {
      forget(LidarClient.INSTANCE.memory());
   }

   public static void clearAll() {
      PointScreens.clearAll();

      for (LinkedHashMap<Integer, WorldImprints.Stamp> bank : BANKS.values()) {
         bank.values().forEach(WorldImprints.Stamp::close);
      }

      BANKS.clear();
      closeRenderer();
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
      lastView.set(view);
      lastProjection.set(projection);
      lastEye = eye;
      draw(0);
      PointScreens.render(view, projection, eye);
   }

   public static void renderOnly(int source) {
      draw(source);
   }

   private static void draw(int only) {
      if (shader != null && !current().isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         ShaderInstance previous = RenderSystem.getShader();
         Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting sorting = RenderSystem.getVertexSorting();
         PoseStack stack = RenderSystem.getModelViewStack();
         stack.pushPose();
         stack.setIdentity();
         RenderSystem.applyModelViewMatrix();

         try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
            RenderSystem.setProjectionMatrix(lastProjection, VertexSorting.DISTANCE_TO_ORIGIN);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (quad == null) {
               quad = new VertexBuffer(Usage.DYNAMIC);
            }

            for (WorldImprints.Stamp stamp : current()) {
               if ((only == 0 || only == stamp.source) && (stamp.kind != HitAftereffect.IMPACT_MEMORY.code || stamp.image != null)) {
                  RenderSystem.disableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.enableBlend();
                  RenderSystem.defaultBlendFunc();
                  shader.MODEL_VIEW_MATRIX.set(lastView);
                  shader.PROJECTION_MATRIX.set(lastProjection);
                  shader.safeGetUniform("Kind").set(stamp.kind);
                  if (stamp.kind == HitAftereffect.IMPACT_MEMORY.code) {
                     shader.setSampler("Image", stamp.image.getColorTextureId());
                  } else {
                     RenderSystem.setShaderTexture(0, AnomalyFaceColors.REFERENCE);
                     shader.setSampler("Image", RenderSystem.getShaderTexture(0));
                  }

                  vertices.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

                  for (int[] corner : new int[][]{{-1, 1}, {-1, -1}, {1, -1}, {1, 1}}) {
                     Vec3 at = stamp.center
                        .subtract(lastEye)
                        .add(stamp.right.scale(corner[0] * stamp.width / 2.0))
                        .add(stamp.up.scale(corner[1] * stamp.height / 2.0));
                     vertices.vertex(at.x, at.y, at.z).uv((corner[0] + 1) / 2.0F, (corner[1] + 1) / 2.0F).endVertex();
                  }

                  quad.bind();
                  quad.upload(vertices.end());
                  shader.apply();
                  quad.draw();
                  shader.clear();
                  VertexBuffer.unbind();
                  if (stamp.kind == HitAftereffect.FALSE_END.code) {
                     Vec3 at = stamp.center.subtract(lastEye).add(stamp.normal.scale(0.002));
                     Matrix4f plane = new Matrix4f()
                        .setColumn(0, new Vector4f((float)stamp.right.x, (float)stamp.right.y, (float)stamp.right.z, 0.0F))
                        .setColumn(1, new Vector4f((float)(-stamp.up.x), (float)(-stamp.up.y), (float)(-stamp.up.z), 0.0F))
                        .setColumn(2, new Vector4f((float)stamp.normal.x, (float)stamp.normal.y, (float)stamp.normal.z, 0.0F))
                        .setColumn(3, new Vector4f((float)at.x, (float)at.y, (float)at.z, 1.0F));
                     Matrix4f transform = new Matrix4f(lastView).mul(plane).scale((float)stamp.width / 320.0F, (float)stamp.height / 200.0F, 1.0F).scale(2.0F);
                     mc.font
                        .drawInBatch(
                           stamp.text,
                           -mc.font.width(stamp.text) / 2.0F,
                           -22.0F,
                           -731691,
                           false,
                           transform,
                           textBuffers,
                           DisplayMode.SEE_THROUGH,
                           0,
                           15728880
                        );
                     textBuffers.endBatch();
                  }
               }
            }
         } finally {
            stack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.setShader(() -> previous);
         }
      }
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
         BlockHitResult hit = mc.level
            .clip(new ClipContext(eye, eye.add(look.scale(LidarClient.INSTANCE.range())), Block.COLLIDER, Fluid.ANY, mc.player));
         this.normal = hit.getType() == Type.BLOCK ? Vec3.atLowerCornerOf(hit.getDirection().getNormal()) : look.scale(-1.0);
         this.center = (hit.getType() == Type.BLOCK ? hit.getLocation() : eye.add(look.scale(8.0))).add(this.normal.scale(0.025));
         Vec3 preferred = new Vec3(0.0, 1.0, 0.0);
         if (Math.abs(this.normal.y) > 0.9) {
            preferred = look.multiply(1.0, 0.0, 1.0).scale(-1.0);
         }

         if (preferred.lengthSqr() < 0.01) {
            preferred = new Vec3(0.0, 0.0, 1.0);
         }

         this.right = preferred.cross(this.normal).normalize();
         this.up = this.normal.cross(this.right).normalize();
         this.width = Math.max(2.0, Math.min(8.0, this.center.distanceTo(eye) * 0.7));
         this.height = this.width * (this.kind == HitAftereffect.IMPACT_MEMORY.code ? 0.7 : 0.68);
         AABB box = new AABB(this.center, this.center);

         for (int x : new int[]{-1, 1}) {
            for (int y : new int[]{-1, 1}) {
               Vec3 p = this.center.add(this.right.scale(x * this.width / 2.0)).add(this.up.scale(y * this.height / 2.0));
               box = box.minmax(new AABB(p, p));
            }
         }

         this.bounds = box.inflate(0.04);
         this.text = Component.translatable("hit.lidar.death_fragment").getString();
      }

      void close() {
         if (this.image != null) {
            this.image.destroyBuffers();
            this.image = null;
         }
      }
   }
}
