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
   private static final EnumMap<GhostMaterial, NativeImage> IMAGES = new EnumMap<>(GhostMaterial.class);
   private static final Set<GhostMaterial> MISSING = EnumSet.noneOf(GhostMaterial.class);

   public static int resolve(int code, int tier, double x, double y, double z) {
      GhostMaterial material = GhostMaterial.fromCode(code);
      if (code >= 64 || material == GhostMaterial.RED) {
         return -16776961;
      } else if (tier < 2) {
         return -522133249;
      } else if (tier == 2) {
         return material.palette;
      } else {
         NativeImage im = IMAGES.get(material);
         if (im == null && !MISSING.contains(material)) {
            try (InputStream stream = Minecraft.getInstance()
                  .getResourceManager()
                  .getResourceOrThrow(new ResourceLocation("lidar", "textures/block/" + material.texture + ".png"))
                  .open()) {
               im = NativeImage.read(stream);
               IMAGES.put(material, im);
            } catch (Exception var29) {
               MISSING.add(material);
               LogUtils.getLogger().warn("Hidden block texture unavailable: {}", material, var29);
            }
         }

         if (im == null) {
            return material.palette;
         } else {
            double fx = x - Math.floor(x);
            double fy = y - Math.floor(y);
            double fz = z - Math.floor(z);
            double dx = Math.min(fx, 1.0 - fx);
            double dy = Math.min(fy, 1.0 - fy);
            double dz = Math.min(fz, 1.0 - fz);
            double u = dy <= dx && dy <= dz ? fx : (dx < dz ? fz : fx);
            double v = dy <= dx && dy <= dz ? fz : 1.0 - fy;
            int pixel = im.getPixelRGBA(Math.min(im.getWidth() - 1, (int)(u * im.getWidth())), Math.min(im.getHeight() - 1, (int)(v * im.getHeight())));
            return (pixel & 0xFF) << 24 | (pixel >>> 8 & 0xFF) << 16 | (pixel >>> 16 & 0xFF) << 8 | 0xFF;
         }
      }
   }

   public static void reload() {
      IMAGES.values().forEach(NativeImage::close);
      IMAGES.clear();
      MISSING.clear();
   }
}
