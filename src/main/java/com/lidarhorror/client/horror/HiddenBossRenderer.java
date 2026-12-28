/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.culling.Frustum
 *  net.minecraft.client.renderer.entity.EntityRenderer
 *  net.minecraft.client.renderer.entity.EntityRendererProvider$Context
 *  net.minecraft.resources.Identifier
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.story.PresenceBossEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class HiddenBossRenderer
extends EntityRenderer<PresenceBossEntity> {
    public HiddenBossRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0f;
    }

    public boolean shouldRender(PresenceBossEntity entity, Frustum frustum, double x, double y, double z) {
        return false;
    }

    public Identifier getTextureLocation(PresenceBossEntity entity) {
        return Identifier.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    }
}

