/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record FaceScanStarted(int source) {
    public FaceScanStarted {
        if (source < 1 || source > 1000000) {
            throw new IllegalArgumentException("Invalid face token");
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.source);
    }

    public static FaceScanStarted decode(FriendlyByteBuf buffer) {
        return new FaceScanStarted(buffer.readVarInt());
    }
}

