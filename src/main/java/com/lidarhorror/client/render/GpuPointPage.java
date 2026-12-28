/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.GlStateManager
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL15
 *  org.lwjgl.opengl.GL30
 */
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

class GpuPointPage
implements AutoCloseable {
    private int vao = -1;
    private int vbo = -1;
    private int count;
    private AABB bounds = new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    double originX;
    double originY;
    double originZ;

    GpuPointPage() {
    }

    void upload(PointMemory memory, int page, ByteBuffer staging) {
        this.count = memory.pageLength(page);
        if (this.count == 0) {
            this.close();
            return;
        }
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
        for (int i = first; i < end; ++i) {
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
        this.bounds = new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(0.1);
        BufferUploader.draw();
        if (this.vao == -1) {
            this.vao = GL30.glGenVertexArrays();
            this.vbo = GL15.glGenBuffers();
            GlStateManager._glBindVertexArray((int)this.vao);
            GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
            DefaultVertexFormat.POSITION_COLOR.setupBufferState();
        } else {
            GlStateManager._glBindVertexArray((int)this.vao);
            GlStateManager._glBindBuffer((int)34962, (int)this.vbo);
        }
        GL15.glBufferData((int)34962, (ByteBuffer)staging, (int)35048);
        GlStateManager._glBindBuffer((int)34962, (int)0);
        GlStateManager._glBindVertexArray((int)0);
    }

    boolean withinRange(Vec3 camera, double rangeSquared) {
        double dz;
        double dy;
        double dx = Math.max(Math.max(this.bounds.minX - camera.x, camera.x - this.bounds.maxX), 0.0);
        return dx * dx + (dy = Math.max(Math.max(this.bounds.minY - camera.y, camera.y - this.bounds.maxY), 0.0)) * dy + (dz = Math.max(Math.max(this.bounds.minZ - camera.z, camera.z - this.bounds.maxZ), 0.0)) * dz <= rangeSquared;
    }

    void draw() {
        GlStateManager._glBindVertexArray((int)this.vao);
        GL11.glDrawArrays((int)0, (int)0, (int)this.count);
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
            GL15.glDeleteBuffers((int)this.vbo);
        }
        if (this.vao != -1) {
            GL30.glDeleteVertexArrays((int)this.vao);
        }
        this.vao = -1;
        this.vbo = -1;
        this.count = 0;
    }
}

