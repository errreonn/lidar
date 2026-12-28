/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record FaceScanFinished(int source) {
    public FaceScanFinished {
        if (source < 1 || source > 1000000) {
            throw new IllegalArgumentException("Invalid face token");
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.source);
    }

    public static FaceScanFinished decode(FriendlyByteBuf buffer) {
        return new FaceScanFinished(buffer.readVarInt());
    }
}

