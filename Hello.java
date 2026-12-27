package com.lidarhorror;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Один байт: версия протокола. */
public record Hello(byte protocol) implements CustomPacketPayload {
    public static final Type<Hello> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lidar", "hello"));
    public static final StreamCodec<FriendlyByteBuf, Hello> CODEC = StreamCodec.of(
            (buf, value) -> buf.writeByte(value.protocol()),
            buf -> new Hello(buf.readByte()));

    @Override
    public Type<Hello> type() {
        return TYPE;
    }
}
