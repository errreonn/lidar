/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record PlayerActionReport(int action) {
    public static final int RESET = 0;
    public static final int FULL_START = 1;
    public static final int LOCAL_STOP = 2;

    public PlayerActionReport {
        if (action < 0 || action > 2) {
            throw new IllegalArgumentException("Unknown scanner action");
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.writeByte(this.action);
    }

    public static PlayerActionReport decode(FriendlyByteBuf b) {
        return new PlayerActionReport(b.readUnsignedByte());
    }
}

