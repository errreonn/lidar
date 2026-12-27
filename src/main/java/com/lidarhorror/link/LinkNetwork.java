package com.lidarhorror.link;

import com.lidarhorror.client.link.ServerLink;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class LinkNetwork {
   private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("lidar", "link"), () -> "1", "1"::equals, "1"::equals);
   private static final Map<UUID, Long> NONCES = new ConcurrentHashMap<>();

   public record Hello(long nonce) {}
   public record Grant(boolean enabled, byte[] signature) {}

   public static void register() {
      CHANNEL.registerMessage(0, Hello.class, (m, b) -> b.writeLong(m.nonce()), b -> new Hello(b.readLong()), (m, context) -> {
         var ctx = context.get();
         ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
               NONCES.put(player.getUUID(), m.nonce());
               answer(player);
            }
         });
         ctx.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(1, Grant.class, (m, b) -> {
         b.writeBoolean(m.enabled());
         b.writeByteArray(m.signature());
      }, b -> new Grant(b.readBoolean(), b.readByteArray(128)), (m, context) -> {
         var ctx = context.get();
         ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ServerLink.accept(m)));
         ctx.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   public static void hello(long nonce) {
      CHANNEL.sendToServer(new Hello(nonce));
   }

   public static void answer(ServerPlayer player) {
      Long nonce = NONCES.get(player.getUUID());
      if (nonce != null && LidarAccess.signer != null) {
         boolean enabled = !LidarAccess.disabled(player);
         byte[] signature = LidarAccess.signer.apply(LidarAccess.payload(nonce, player.getUUID(), enabled));
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Grant(enabled, signature));
      }
   }
}
