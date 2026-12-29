package com.lidarhorror;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;

/** Small play-channel payloads for server-scanned LiDAR frames. */
public final class LidarNetwork {
    private static final CustomPacketPayload.Type<ScanFrame> TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scan_frame"));

    private static final StreamCodec<RegistryFriendlyByteBuf, ScanFrame> CODEC = StreamCodec.of(
        (buf, frame) -> {
            buf.writeBoolean(frame.request());
            buf.writeBoolean(frame.fullScan());
            buf.writeByte(frame.dimension());
            buf.writeShort(frame.range());
            buf.writeDouble(frame.originX());
            buf.writeDouble(frame.originY());
            buf.writeDouble(frame.originZ());
            buf.writeShort(frame.points().size());
            for (ReturnPoint point : frame.points()) {
                buf.writeByte(point.column());
                buf.writeByte(point.row());
                buf.writeShort(point.distance());
                buf.writeByte(point.kind());
                buf.writeInt(point.entityId());
                buf.writeShort(point.x());
                buf.writeShort(point.y());
                buf.writeShort(point.z());
                buf.writeByte(switch (point.label()) {
                    case "peaceful" -> 1;
                    case "dangerous" -> 2;
                    case "ore" -> 3;
                    case "water" -> 4;
                    case "lava" -> 5;
                    default -> 0;
                });
            }
        },
        buf -> {
            boolean request = buf.readBoolean();
            boolean fullScan = buf.readBoolean();
            int dimension = buf.readUnsignedByte();
            int range = buf.readUnsignedShort();
            double originX = buf.readDouble();
            double originY = buf.readDouble();
            double originZ = buf.readDouble();
            int count = Math.min(8192, buf.readUnsignedShort());
            List<ReturnPoint> points = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int column = buf.readUnsignedByte();
                int row = buf.readUnsignedByte();
                int distance = buf.readUnsignedShort();
                int kind = buf.readUnsignedByte();
                int entityId = buf.readInt();
                int x = buf.readShort();
                int y = buf.readShort();
                int z = buf.readShort();
                int category = buf.readUnsignedByte();
                String label = switch (category) {
                    case 1 -> "peaceful";
                    case 2 -> "dangerous";
                    case 3 -> "ore";
                    case 4 -> "water";
                    case 5 -> "lava";
                    default -> "other";
                };
                points.add(new ReturnPoint(column, row, distance, kind, entityId, x, y, z, label));
            }
            return new ScanFrame(request, fullScan, dimension, range, originX, originY, originZ, points);
        });

    private static final CustomPacketPayload.Type<ModeState> MODE_TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "mode_state"));
    private static final StreamCodec<RegistryFriendlyByteBuf, ModeState> MODE_CODEC = StreamCodec.of(
        (buf, state) -> buf.writeBoolean(state.enabled()), buf -> new ModeState(buf.readBoolean()));

    private static final CustomPacketPayload.Type<SoundCue> SOUND_TYPE = new CustomPacketPayload.Type<>(
        Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "sound_cue"));
    private static final StreamCodec<RegistryFriendlyByteBuf, SoundCue> SOUND_CODEC = StreamCodec.of(
        (buf, cue) -> buf.writeByte(cue.id()),
        buf -> new SoundCue(buf.readUnsignedByte()));

    private static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder
        .named(Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "main"))
        .networkProtocolVersion(6)
        .payloadChannel()
        .play()
        .bidirectional()
        .add(TYPE, CODEC, LidarNetwork::handle)
        .add(MODE_TYPE, MODE_CODEC, LidarNetwork::handleMode)
        .add(SOUND_TYPE, SOUND_CODEC, LidarNetwork::handleSound)
        .build();

    private LidarNetwork() { }

    public static void initialize() { }

    public record ReturnPoint(int column, int row, int distance, int kind, int entityId, int x, int y, int z, String label) { }
    public record ScanFrame(boolean request, boolean fullScan, int dimension, int range,
                            double originX, double originY, double originZ, List<ReturnPoint> points)
        implements CustomPacketPayload {
        public ScanFrame {
            points = List.copyOf(points);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ModeState(boolean enabled) implements CustomPacketPayload {
        @Override public Type<? extends CustomPacketPayload> type() { return MODE_TYPE; }
    }

    public record SoundCue(int id) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() { return SOUND_TYPE; }
    }

    public static void requestFrame(boolean fullScan) {
        CHANNEL.send(new ScanFrame(true, fullScan, 0, 0, 0.0, 0.0, 0.0, List.of()), PacketDistributor.SERVER.noArg());
    }

    public static void sendFrame(ServerPlayer player, int dimension, int range, double originX, double originY,
                                 double originZ, List<ReturnPoint> points) {
        CHANNEL.send(new ScanFrame(false, false, dimension, range, originX, originY, originZ, points),
            PacketDistributor.PLAYER.with(player));
    }

    public static void sendModeState(ServerPlayer player, boolean enabled) {
        CHANNEL.send(new ModeState(enabled), PacketDistributor.PLAYER.with(player));
    }

    public static void sendPresenceAlert(ServerPlayer player, int proximity) {
        CHANNEL.send(new SoundCue(Math.max(1, Math.min(3, proximity))), PacketDistributor.PLAYER.with(player));
    }

    public static void sendModeSwitch(ServerPlayer player) {
        CHANNEL.send(new SoundCue(4), PacketDistributor.PLAYER.with(player));
    }

    private static void handleMode(ModeState state, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            if (!context.isServerSide()) ClientHooks.updateModeState(state.enabled());
        });
        context.setPacketHandled(true);
    }

    private static void handleSound(SoundCue cue, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            if (!context.isServerSide() && cue.id() >= 1 && cue.id() <= 3) ClientHooks.playPresenceAlert(cue.id());
            else if (!context.isServerSide() && cue.id() == 4) ClientHooks.playModeSwitchCue();
        });
        context.setPacketHandled(true);
    }

    private static void handle(ScanFrame frame, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            if (context.isServerSide()) {
                ServerPlayer player = context.getSender();
                if (player != null && frame.request()) ScannerRuntime.requestScan(player, frame.fullScan());
            } else if (!frame.request()) {
                ClientHooks.acceptServerFrame(frame);
            }
        });
        context.setPacketHandled(true);
    }
}
