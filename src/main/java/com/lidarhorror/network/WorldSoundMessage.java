/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record WorldSoundMessage(ResourceLocation sound, Vec3 at, float volume, float pitch) {
    public WorldSoundMessage {
        if (sound == null || !Double.isFinite(at.x + at.y + at.z) || !Float.isFinite(volume + pitch) || volume < 0.0f || volume > 4.0f || pitch <= 0.0f || pitch > 4.0f) {
            throw new IllegalArgumentException("Invalid world sound");
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.lambda$readWithCodec$0(this.sound);
        b.writeDouble(this.at.x);
        b.writeDouble(this.at.y);
        b.writeDouble(this.at.z);
        b.writeFloat(this.volume);
        b.writeFloat(this.pitch);
    }

    public static WorldSoundMessage decode(FriendlyByteBuf b) {
        return new WorldSoundMessage(b.readResourceLocation(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readFloat(), b.readFloat());
    }
}

