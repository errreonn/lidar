/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.fml.DistExecutor
 *  net.minecraftforge.network.NetworkDirection
 *  net.minecraftforge.network.NetworkEvent$Context
 *  net.minecraftforge.network.NetworkRegistry
 *  net.minecraftforge.network.PacketDistributor
 *  net.minecraftforge.network.simple.SimpleChannel
 */
package com.lidarhorror.network;

import com.lidarhorror.Edition;
import com.lidarhorror.client.horror.ActionSounds;
import com.lidarhorror.client.horror.DataLance;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.InteractionHistory;
import com.lidarhorror.horror.SharedManifestations;
import com.lidarhorror.network.BossBeamMessage;
import com.lidarhorror.network.DisarmScanHit;
import com.lidarhorror.network.ErasedBlocksMessage;
import com.lidarhorror.network.FaceScanFinished;
import com.lidarhorror.network.FaceScanStarted;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.PlayerActionReport;
import com.lidarhorror.network.ScanReport;
import com.lidarhorror.network.SharedManifestationMessage;
import com.lidarhorror.network.StoryStateMessage;
import com.lidarhorror.network.WorldSoundMessage;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class HorrorNetwork {
    private static final String VERSION = Edition.ENTITY ? "10" : "10-without-entity";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("lidar", "presence"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(10, SharedManifestationMessage.class, SharedManifestationMessage::encode, SharedManifestationMessage::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> HorrorClient.INSTANCE.receiveShared((SharedManifestationMessage)message)));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(9, DisarmScanHit.class, DisarmScanHit::encode, DisarmScanHit::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> {
                if (ctx.getSender() != null) {
                    EntityDirector.disarmScanHit(ctx.getSender(), message.source());
                }
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(0, HorrorMessage.class, HorrorMessage::encode, HorrorMessage::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> HorrorClient.INSTANCE.receive((HorrorMessage)message)));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, ScanReport.class, ScanReport::encode, ScanReport::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> {
                if (ctx.getSender() != null) {
                    EntityDirector.report(ctx.getSender(), message);
                }
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, FaceScanStarted.class, FaceScanStarted::encode, FaceScanStarted::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> {
                if (ctx.getSender() != null) {
                    EntityDirector.faceScanStarted(ctx.getSender(), message.source());
                }
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, FaceScanFinished.class, FaceScanFinished::encode, FaceScanFinished::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> {
                if (ctx.getSender() != null) {
                    EntityDirector.faceScanFinished(ctx.getSender(), message.source());
                }
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, StoryStateMessage.class, StoryStateMessage::encode, StoryStateMessage::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> StoryClient.update(message.day(), message.won(), message.bossSource(), message.introduced())));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, PlayerActionReport.class, PlayerActionReport::encode, PlayerActionReport::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> {
                if (ctx.getSender() != null && ctx.getSender().isAlive()) {
                    InteractionHistory.action(ctx.getSender(), message);
                }
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(6, BossBeamMessage.class, BossBeamMessage::encode, BossBeamMessage::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> DataLance.receive(message)));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(7, WorldSoundMessage.class, WorldSoundMessage::encode, WorldSoundMessage::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ActionSounds.world(message)));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(8, ErasedBlocksMessage.class, ErasedBlocksMessage::encode, ErasedBlocksMessage::decode, (message, context) -> {
            NetworkEvent.Context ctx = (NetworkEvent.Context)context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> MemoryEffects.eraseBlocks(message.source(), message.blocks(), message.duration())));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void send(ServerPlayer player, HorrorMessage message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)message);
        SharedManifestations.observe(player, message);
    }

    public static void shared(ServerPlayer viewer, SharedManifestationMessage message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), (Object)message);
    }

    public static void report(ScanReport report) {
        CHANNEL.sendToServer((Object)report);
    }

    public static void faceStarted(int source) {
        CHANNEL.sendToServer((Object)new FaceScanStarted(source));
    }

    public static void faceFinished(int source) {
        CHANNEL.sendToServer((Object)new FaceScanFinished(source));
    }

    public static void disarmHit(int source) {
        CHANNEL.sendToServer((Object)new DisarmScanHit(source));
    }

    public static void sendStory(ServerPlayer player, StoryStateMessage message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)message);
    }

    public static void action(int action) {
        CHANNEL.sendToServer((Object)new PlayerActionReport(action));
    }

    public static void beam(ServerPlayer player, BossBeamMessage beam) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)beam);
    }

    public static void worldSound(ServerPlayer player, SoundEvent sound, Vec3 at, float volume, float pitch) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)new WorldSoundMessage(sound.lambda$static$0(), at, volume, pitch));
    }

    public static void erasedBlocks(ServerPlayer player, int source, List<BlockPos> blocks, int duration) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)new ErasedBlocksMessage(source, blocks, duration));
    }
}

