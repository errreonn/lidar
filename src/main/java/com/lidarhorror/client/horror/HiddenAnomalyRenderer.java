package com.lidarhorror.client.horror;

import com.lidarhorror.horror.AnomalyEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class HiddenAnomalyRenderer extends EntityRenderer<AnomalyEntity> {
   public HiddenAnomalyRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public boolean shouldRender(AnomalyEntity entity, Frustum frustum, double x, double y, double z) {
      return false;
   }

   public ResourceLocation getTextureLocation(AnomalyEntity entity) {
      return new ResourceLocation("minecraft", "textures/block/black_concrete.png");
   }
}
