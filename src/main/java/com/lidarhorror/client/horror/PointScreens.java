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
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class PointScreens {
   public static final ResourceLocation DEATH = new ResourceLocation("lidar", "textures/death_screen.png");
   private static final Map<PointMemory, LinkedHashMap<Integer, PointScreens.Frame>> BANKS = new IdentityHashMap<>();
   private static final Matrix4f lastView = new Matrix4f();
   private static final Matrix4f lastProjection = new Matrix4f();
   private static Vec3 lastEye = Vec3.ZERO;
   private static ShaderInstance shader;
   private static int vao;

   public static void setShader(ShaderInstance value) {
      shader = value;
   }

   public static Collection<PointScreens.Frame> current() {
      LinkedHashMap<Integer, PointScreens.Frame> bank = BANKS.get(LidarClient.INSTANCE.memory());
      return bank == null ? List.of() : List.copyOf(bank.values());
   }

   public static void add(HorrorMessage message) {
      LinkedHashMap<Integer, PointScreens.Frame> bank = BANKS.computeIfAbsent(LidarClient.INSTANCE.memory(), k -> new LinkedHashMap<>());
      PointScreens.Frame old = bank.put(message.id(), new PointScreens.Frame(message));
      if (old != null) {
         old.close();
      }
   }

   public static void captureCloud(RenderTarget cloud) {
      for (PointScreens.Frame frame : current()) {
         if (frame.kind == HitAftereffect.IMPACT_MEMORY.code && frame.image == null) {
            frame.image = new TextureTarget(cloud.width, cloud.height, false, Minecraft.ON_OSX);
            frame.image.setFilterMode(9728);
            RenderSystem.bindTexture(frame.image.getColorTextureId());
            GL11.glTexImage2D(3553, 0, 34842, cloud.width, cloud.height, 0, 6408, 5126, 0L);
            GlStateManager._glBindFramebuffer(36008, cloud.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, frame.image.frameBufferId);
            GL30.glBlitFramebuffer(0, 0, cloud.width, cloud.height, 0, 0, cloud.width, cloud.height, 16384, 9728);
         }
      }
   }

   public static Set<Integer> debugSources(DebugView view) {
      LinkedHashSet<Integer> found = new LinkedHashSet<>();

      for (PointScreens.Frame frame : current()) {
         if (view.intersects(frame.bounds)) {
            LidarClient.INSTANCE.memory().sourceSeverity(frame.source, 2);
            found.add(frame.source);
         }
      }

      return found;
   }

   public static void cure(int source) {
      LinkedHashMap<Integer, PointScreens.Frame> bank = BANKS.get(LidarClient.INSTANCE.memory());
      if (bank != null) {
         PointScreens.Frame frame = bank.remove(source);
         if (frame != null) {
            frame.close();
         }
      }
   }

   public static void forget(PointMemory memory) {
      LinkedHashMap<Integer, PointScreens.Frame> bank = BANKS.remove(memory);
      if (bank != null) {
         bank.values().forEach(PointScreens.Frame::close);
      }
   }

   public static void clearCurrent() {
      forget(LidarClient.INSTANCE.memory());
   }

   public static void clearAll() {
      for (LinkedHashMap<Integer, PointScreens.Frame> bank : BANKS.values()) {
         bank.values().forEach(PointScreens.Frame::close);
      }

      BANKS.clear();
      closeRenderer();
   }

   public static void closeRenderer() {
      if (vao != 0) {
         GL30.glDeleteVertexArrays(vao);
      }

      vao = 0;
   }

   public static void render(Matrix4f view, Matrix4f projection, Vec3 eye) {
      lastView.set(view);
      lastProjection.set(projection);
      lastEye = eye;
      if (shader != null && !current().isEmpty()) {
         try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
            BufferUploader.invalidate();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            GL11.glEnable(34370);
            if (vao == 0) {
               vao = GL30.glGenVertexArrays();
            }

            GlStateManager._glBindVertexArray(vao);

            for (PointScreens.Frame frame : current()) {
               if (frame.kind != HitAftereffect.IMPACT_MEMORY.code || frame.image != null) {
                  if (frame.kind == HitAftereffect.IMPACT_MEMORY.code) {
                     shader.setSampler("Image", frame.image.getColorTextureId());
                  } else {
                     RenderSystem.setShaderTexture(0, DEATH);
                     shader.setSampler("Image", RenderSystem.getShaderTexture(0));
                  }

                  Vec3 delta = frame.eye.subtract(eye);
                  Matrix4f plane = new Matrix4f().translation((float)delta.x, (float)delta.y, (float)delta.z).mul(frame.plane);
                  shader.safeGetUniform("FrozenPlane").set(plane);
                  shader.safeGetUniform("View").set(view);
                  shader.safeGetUniform("Projection").set(projection);
                  shader.safeGetUniform("Grid").set((float)frame.columns, (float)frame.rows);
                  shader.safeGetUniform("Kind").set(frame.kind);
                  shader.safeGetUniform("PointSize").set((float)Minecraft.getInstance().getMainRenderTarget().width / frame.columns * 0.78F);
                  shader.apply();
                  GL11.glDrawArrays(0, 0, frame.columns * frame.rows);
                  shader.clear();
               }
            }
         } finally {
            BufferUploader.invalidate();
         }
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
         this.eye = PointScreens.lastEye;
         this.plane = new Matrix4f(PointScreens.lastView)
            .invert()
            .scale(4.0F / PointScreens.lastProjection.m00(), 4.0F / PointScreens.lastProjection.m11(), 4.0F);
         RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
         this.columns = Math.max(160, Math.min(720, target.width / 2));
         this.rows = Math.max(90, (int)((double)this.columns * target.height / target.width));
         AABB box = null;

         for (int x : new int[]{-1, 1}) {
            for (int y : new int[]{-1, 1}) {
               Vector3f p = new Vector3f(x, y, -1.0F).mulPosition(this.plane);
               Vec3 at = this.eye.add(p.x, p.y, p.z);
               AABB corner = new AABB(at, at);
               box = box == null ? corner : box.minmax(corner);
            }
         }

         this.bounds = box.inflate(0.03);
      }

      void close() {
         if (this.image != null) {
            this.image.destroyBuffers();
            this.image = null;
         }
      }
   }
}
