/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.NativeImage
 *  com.mojang.logging.LogUtils
 *  net.minecraft.client.Minecraft
 *  net.minecraft.resources.ResourceLocation
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.world.GhostMaterial;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public class HiddenBlockColors {
    public static final int SURFACE_CODE = 4000000;
    private static final EnumMap<GhostMaterial, NativeImage> IMAGES = new EnumMap(GhostMaterial.class);
    private static final Set<GhostMaterial> MISSING = EnumSet.noneOf(GhostMaterial.class);

    public static int resolve(int code, int tier, double x, double y, double z) {
        GhostMaterial material = GhostMaterial.fromCode(code);
        if (code >= 64 || material == GhostMaterial.RED) {
            return -16776961;
        }
        if (tier < 2) {
            return -522133249;
        }
        if (tier == 2) {
            return material.palette;
        }
        NativeImage im = IMAGES.get((Object)material);
        if (im == null && !MISSING.contains((Object)material)) {
            try (InputStream stream = Minecraft.getInstance().getResourceManager().getResourceOrThrow(new ResourceLocation("lidar", "textures/block/" + material.texture + ".png")).open();){
                im = NativeImage.resizeSubRectTo((InputStream)stream);
                IMAGES.put(material, im);
            }
            catch (Exception error) {
                MISSING.add(material);
                LogUtils.getLogger().warn("Hidden block texture unavailable: {}", (Object)material, (Object)error);
            }
        }
        if (im == null) {
            return material.palette;
        }
        double fx = x - Math.floor(x);
        double fy = y - Math.floor(y);
        double fz = z - Math.floor(z);
        double dx = Math.min(fx, 1.0 - fx);
        double dy = Math.min(fy, 1.0 - fy);
        double dz = Math.min(fz, 1.0 - fz);
        double u = dy <= dx && dy <= dz ? fx : (dx < dz ? fz : fx);
        double v = dy <= dx && dy <= dz ? fz : 1.0 - fy;
        int pixel = im.resizeSubRectTo(Math.min(im.resizeSubRectTo() - 1, (int)(u * (double)im.resizeSubRectTo())), Math.min(im._upload() - 1, (int)(v * (double)im._upload())));
        return (pixel & 0xFF) << 24 | (pixel >>> 8 & 0xFF) << 16 | (pixel >>> 16 & 0xFF) << 8 | 0xFF;
    }

    public static void reload() {
        IMAGES.values().forEach(NativeImage::close);
        IMAGES.clear();
        MISSING.clear();
    }
}

