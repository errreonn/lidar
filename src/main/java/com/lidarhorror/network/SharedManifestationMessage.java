/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.network.FriendlyByteBuf
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.world.level.Level
 */
package com.lidarhorror.network;

import com.lidarhorror.network.HorrorMessage;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public record SharedManifestationMessage(UUID owner, ResourceKey<Level> dimension, HorrorMessage visual, int color) {
    public static final int RED = -16776961;
    public static final int PALE = -522133249;

    public SharedManifestationMessage {
        if (owner == null || dimension == null || visual == null || visual.id() == 0 || visual.action() != 0 && visual.action() != 1 || visual.action() == 1 && visual.kind() != 0 || color != -16776961 && color != -522133249) {
            throw new IllegalArgumentException("Invalid shared manifestation");
        }
        if (visual.action() == 0) {
            visual.form();
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.lambda$readWithCodec$0(this.owner);
        buffer.lambda$readWithCodec$0(this.dimension.lambda$create$1());
        this.visual.encode(buffer);
        buffer.writeInt(this.color);
    }

    public static SharedManifestationMessage decode(FriendlyByteBuf buffer) {
        return new SharedManifestationMessage(buffer.readUUID(), (ResourceKey<Level>)ResourceKey.lambda$create$1((ResourceKey)Registries.DIMENSION, (ResourceLocation)buffer.readResourceLocation()), HorrorMessage.decode(buffer), buffer.readInt());
    }
}

