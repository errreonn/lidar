package com.lidarhorror.link;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;

/** Общая часть замка. Подписывать умеет только серверный модуль lidarcore. */
public final class LidarAccess {
   public static final String DISABLED = "lidarDisabled";
   /** Ставится модулем lidarcore. null = на сервере нет "мозга". */
   public static volatile Function<byte[], byte[]> signer;

   public static byte[] payload(long nonce, UUID player, boolean enabled) {
      byte[] head = "lidar-link-1".getBytes(StandardCharsets.UTF_8);
      return ByteBuffer.allocate(head.length + 25).put(head).putLong(nonce)
         .putLong(player.getMostSignificantBits()).putLong(player.getLeastSignificantBits())
         .put((byte)(enabled ? 1 : 0)).array();
   }

   public static boolean disabled(ServerPlayer player) {
      return player.getPersistentData().getCompound("PlayerPersisted").getBoolean(DISABLED);
   }

   public static boolean allowed(ServerPlayer player) {
      return signer != null && !disabled(player);
   }
}
