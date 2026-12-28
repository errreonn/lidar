/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.culling.Frustum
 *  net.minecraft.client.renderer.entity.EntityRenderer
 *  net.minecraft.client.renderer.entity.EntityRendererProvider$Context
 *  net.minecraft.resources.ResourceLocation
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.horror.AnomalyEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HiddenAnomalyRenderer
extends EntityRenderer<AnomalyEntity> {
    public HiddenAnomalyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0f;
    }

    public boolean shouldRender(AnomalyEntity entity, Frustum frustum, double x, double y, double z) {
        return false;
    }

    public ResourceLocation getTextureLocation(AnomalyEntity entity) {
        return new ResourceLocation("minecraft", "textures/block/black_concrete.png");
    }
}

