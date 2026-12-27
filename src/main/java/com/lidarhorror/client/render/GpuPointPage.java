package com.lidarhorror.client.render;

import com.lidarhorror.client.memory.PointMemory;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;

class GpuPointPage implements AutoCloseable {
   private int vao = -1;
   private int vbo = -1;
   private int count;
   private AABB bounds = new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
   double originX;
   double originY;
   double originZ;

   void upload(PointMemory memory, int page, ByteBuffer staging) {
      this.count = memory.pageLength(page);
      if (this.count == 0) {
         this.close();
      } else {
         int first = memory.pageStart(page);
         int end = first + this.count;
         this.originX = memory.x(first);
         this.originY = memory.y(first);
         this.originZ = memory.z(first);
         double minX = this.originX;
         double minY = this.originY;
         double minZ = this.originZ;
         double maxX = minX;
         double maxY = minY;
         double maxZ = minZ;
         staging.clear();

         for (int i = first; i < end; i++) {
            double x = memory.x(i);
            double y = memory.y(i);
            double z = memory.z(i);
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
            int color = memory.color(i);
            staging.putFloat((float)(x - this.originX)).putFloat((float)(y - this.originY)).putFloat((float)(z - this.originZ));
            staging.put((byte)(color >>> 24)).put((byte)(color >>> 16)).put((byte)(color >>> 8)).put((byte)color);
         }

         staging.flip();
         this.bounds = new AABB(minX, minY, minZ, maxX, maxY, maxZ).m_82400_(0.1);
         BufferUploader.m_231208_();
         if (this.vao == -1) {
            this.vao = GL30.glGenVertexArrays();
            this.vbo = GL15.glGenBuffers();
            GlStateManager._glBindVertexArray(this.vao);
            GlStateManager._glBindBuffer(34962, this.vbo);
            DefaultVertexFormat.f_85815_.m_166912_();
         } else {
            GlStateManager._glBindVertexArray(this.vao);
            GlStateManager._glBindBuffer(34962, this.vbo);
         }

         GL15.glBufferData(34962, staging, 35048);
         GlStateManager._glBindBuffer(34962, 0);
         GlStateManager._glBindVertexArray(0);
      }
   }

   boolean withinRange(Vec3 camera, double rangeSquared) {
      double dx = Math.max(Math.max(this.bounds.f_82288_ - camera.f_82479_, camera.f_82479_ - this.bounds.f_82291_), 0.0);
      double dy = Math.max(Math.max(this.bounds.f_82289_ - camera.f_82480_, camera.f_82480_ - this.bounds.f_82292_), 0.0);
      double dz = Math.max(Math.max(this.bounds.f_82290_ - camera.f_82481_, camera.f_82481_ - this.bounds.f_82293_), 0.0);
      return dx * dx + dy * dy + dz * dz <= rangeSquared;
   }

   void draw() {
      GlStateManager._glBindVertexArray(this.vao);
      GL11.glDrawArrays(0, 0, this.count);
   }

   boolean isEmpty() {
      return this.count == 0;
   }

   int count() {
      return this.count;
   }

   AABB bounds() {
      return this.bounds;
   }

   @Override
   public void close() {
      if (this.vbo != -1) {
         GL15.glDeleteBuffers(this.vbo);
      }

      if (this.vao != -1) {
         GL30.glDeleteVertexArrays(this.vao);
      }

      this.vbo = this.vao = -1;
      this.count = 0;
   }
}
