package com.lidarhorror;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Запрос одного из режимов сканирования. */
public record ScanRequestPayload(int mode) implements CustomPacketPayload {
    public static final Type<ScanRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lidar", "scan_request"));
    public static final StreamCodec<FriendlyByteBuf, ScanRequestPayload> CODEC = StreamCodec.of(
            (buf, value) -> buf.writeVarInt(value.mode()),
            buf -> new ScanRequestPayload(buf.readVarInt()));

    public ScanRequestPayload {
        if (mode < 0 || mode > 1) throw new IllegalArgumentException("Invalid scan mode: " + mode);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
