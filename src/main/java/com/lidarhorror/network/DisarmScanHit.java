/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record DisarmScanHit(int source) {
    public DisarmScanHit {
        if (source < 1 || source > 1000000) {
            throw new IllegalArgumentException("Invalid disarm source");
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.source);
    }

    public static DisarmScanHit decode(FriendlyByteBuf buffer) {
        return new DisarmScanHit(buffer.readVarInt());
    }
}

