package com.lidarhorror.client.render;

public class PointPresentation {
   public static final float REFERENCE_HEIGHT = 800.0F;

   public static float viewportScale(int framebufferHeight) {
      return Math.max(1, framebufferHeight) / 800.0F;
   }
}
