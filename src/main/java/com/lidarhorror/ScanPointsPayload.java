package com.lidarhorror;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Пакет точек одного скана; клиент создаёт частицы локально. */
public record ScanPointsPayload(List<Vec3> points) implements CustomPacketPayload {
    private static final int MAX_POINTS = 900;

    public static final Type<ScanPointsPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lidar", "scan_points"));
    public static final StreamCodec<FriendlyByteBuf, ScanPointsPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                int count = Math.min(value.points().size(), MAX_POINTS);
                buf.writeVarInt(count);
                for (int i = 0; i < count; i++) {
                    Vec3 point = value.points().get(i);
                    buf.writeDouble(point.x);
                    buf.writeDouble(point.y);
                    buf.writeDouble(point.z);
                }
            },
            buf -> {
                int count = buf.readVarInt();
                if (count < 0 || count > MAX_POINTS) {
                    throw new IllegalArgumentException("Invalid LiDAR point count: " + count);
                }
                List<Vec3> points = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    points.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
                }
                return new ScanPointsPayload(List.copyOf(points));
            });

    public ScanPointsPayload {
        points = List.copyOf(points);
        if (points.size() > MAX_POINTS) throw new IllegalArgumentException("Too many LiDAR points");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
