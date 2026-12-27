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
   private static final BufferSource textBuffers = MultiBufferSource.m_109898_(new BufferBuilder(4096));
   private static final Matrix4f lastView = new Matrix4f();
   private static final Matrix4f lastProjection = new Matrix4f();
   private static Vec3 lastEye = Vec3.f_82478_;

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
            int height = Math.max(128, Math.min(384, (int)(width * (cloud.f_83916_ * 0.56) / (cloud.f_83915_ * 0.52))));
            stamp.image = new TextureTarget(width, height, false, Minecraft.f_91002_);
            stamp.image.m_83936_(9729);
            RenderSystem.bindTexture(stamp.image.m_83975_());
            GL11.glTexImage2D(3553, 0, 34842, width, height, 0, 6408, 5126, 0L);
            GlStateManager._glBindFramebuffer(36008, cloud.f_83920_);
            GlStateManager._glBindFramebuffer(36009, stamp.image.f_83920_);
            GL30.glBlitFramebuffer(
               (int)(cloud.f_83915_ * 0.2),
               (int)(cloud.f_83916_ * 0.24),
               (int)(cloud.f_83915_ * 0.72),
               (int)(cloud.f_83916_ * 0.8),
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
         Minecraft mc = Minecraft.m_91087_();
         ShaderInstance previous = RenderSystem.getShader();
         Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting sorting = RenderSystem.getVertexSorting();
         PoseStack stack = RenderSystem.getModelViewStack();
         stack.m_85836_();
         stack.m_166856_();
         RenderSystem.applyModelViewMatrix();

         try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
            RenderSystem.setProjectionMatrix(lastProjection, VertexSorting.f_276450_);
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
                  shader.f_173308_.m_5679_(lastView);
                  shader.f_173309_.m_5679_(lastProjection);
                  shader.m_173356_("Kind").m_142617_(stamp.kind);
                  if (stamp.kind == HitAftereffect.IMPACT_MEMORY.code) {
                     shader.m_173350_("Image", stamp.image.m_83975_());
                  } else {
                     RenderSystem.setShaderTexture(0, AnomalyFaceColors.REFERENCE);
                     shader.m_173350_("Image", RenderSystem.getShaderTexture(0));
                  }

                  vertices.m_166779_(Mode.QUADS, DefaultVertexFormat.f_85817_);

                  for (int[] corner : new int[][]{{-1, 1}, {-1, -1}, {1, -1}, {1, 1}}) {
                     Vec3 at = stamp.center
                        .m_82546_(lastEye)
                        .m_82549_(stamp.right.m_82490_(corner[0] * stamp.width / 2.0))
                        .m_82549_(stamp.up.m_82490_(corner[1] * stamp.height / 2.0));
                     vertices.m_5483_(at.f_82479_, at.f_82480_, at.f_82481_).m_7421_((corner[0] + 1) / 2.0F, (corner[1] + 1) / 2.0F).m_5752_();
                  }

                  quad.m_85921_();
                  quad.m_231221_(vertices.m_231175_());
                  shader.m_173363_();
                  quad.m_166882_();
                  shader.m_173362_();
                  VertexBuffer.m_85931_();
                  if (stamp.kind == HitAftereffect.FALSE_END.code) {
                     Vec3 at = stamp.center.m_82546_(lastEye).m_82549_(stamp.normal.m_82490_(0.002));
                     Matrix4f plane = new Matrix4f()
                        .setColumn(0, new Vector4f((float)stamp.right.f_82479_, (float)stamp.right.f_82480_, (float)stamp.right.f_82481_, 0.0F))
                        .setColumn(1, new Vector4f((float)(-stamp.up.f_82479_), (float)(-stamp.up.f_82480_), (float)(-stamp.up.f_82481_), 0.0F))
                        .setColumn(2, new Vector4f((float)stamp.normal.f_82479_, (float)stamp.normal.f_82480_, (float)stamp.normal.f_82481_, 0.0F))
                        .setColumn(3, new Vector4f((float)at.f_82479_, (float)at.f_82480_, (float)at.f_82481_, 1.0F));
                     Matrix4f transform = new Matrix4f(lastView).mul(plane).scale((float)stamp.width / 320.0F, (float)stamp.height / 200.0F, 1.0F).scale(2.0F);
                     mc.f_91062_
                        .m_271703_(
                           stamp.text,
                           -mc.f_91062_.m_92895_(stamp.text) / 2.0F,
                           -22.0F,
                           -731691,
                           false,
                           transform,
                           textBuffers,
                           DisplayMode.SEE_THROUGH,
                           0,
                           15728880
                        );
                     textBuffers.m_109911_();
                  }
               }
            }
         } finally {
            stack.m_85849_();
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
         Minecraft mc = Minecraft.m_91087_();
         Vec3 eye = mc.f_91074_.m_146892_();
         Vec3 look = mc.f_91074_.m_20154_();
         BlockHitResult hit = mc.f_91073_
            .m_45547_(new ClipContext(eye, eye.m_82549_(look.m_82490_(LidarClient.INSTANCE.range())), Block.COLLIDER, Fluid.ANY, mc.f_91074_));
         this.normal = hit.m_6662_() == Type.BLOCK ? Vec3.m_82528_(hit.m_82434_().m_122436_()) : look.m_82490_(-1.0);
         this.center = (hit.m_6662_() == Type.BLOCK ? hit.m_82450_() : eye.m_82549_(look.m_82490_(8.0))).m_82549_(this.normal.m_82490_(0.025));
         Vec3 preferred = new Vec3(0.0, 1.0, 0.0);
         if (Math.abs(this.normal.f_82480_) > 0.9) {
            preferred = look.m_82542_(1.0, 0.0, 1.0).m_82490_(-1.0);
         }

         if (preferred.m_82556_() < 0.01) {
            preferred = new Vec3(0.0, 0.0, 1.0);
         }

         this.right = preferred.m_82537_(this.normal).m_82541_();
         this.up = this.normal.m_82537_(this.right).m_82541_();
         this.width = Math.max(2.0, Math.min(8.0, this.center.m_82554_(eye) * 0.7));
         this.height = this.width * (this.kind == HitAftereffect.IMPACT_MEMORY.code ? 0.7 : 0.68);
         AABB box = new AABB(this.center, this.center);

         for (int x : new int[]{-1, 1}) {
            for (int y : new int[]{-1, 1}) {
               Vec3 p = this.center.m_82549_(this.right.m_82490_(x * this.width / 2.0)).m_82549_(this.up.m_82490_(y * this.height / 2.0));
               box = box.m_82367_(new AABB(p, p));
            }
         }

         this.bounds = box.m_82400_(0.04);
         this.text = Component.m_237115_("hit.lidar.death_fragment").getString();
      }

      void close() {
         if (this.image != null) {
            this.image.m_83930_();
            this.image = null;
         }
      }
   }
}
