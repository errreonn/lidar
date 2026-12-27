package com.lidarhorror.horror;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class DirectorPersistence {
   private static final String KEY = "lidar.presence";

   public static TensionState load(ServerPlayer player, TensionState.Tuning tuning) {
      TensionState result = new TensionState(
         player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits() ^ player.serverLevel().getSeed(), tuning
      );
      CompoundTag saved = player.getPersistentData().getCompound("PlayerPersisted").getCompound("lidar.presence");
      if (saved.contains("Seconds")) {
         result.restore(
            saved.getLong("Seconds"),
            saved.getLong("JoinedAt"),
            saved.getLong("Next"),
            saved.getLong("IntenseUntil"),
            saved.getInt("JoinAt"),
            saved.getInt("Events"),
            saved.getDouble("Tension"),
            saved.getLongArray("LastEvents"),
            saved.getIntArray("Recent")
         );
      }

      return result;
   }

   public static void save(ServerPlayer player, TensionState state) {
      CompoundTag tag = new CompoundTag();
      tag.putLong("Seconds", state.seconds());
      tag.putLong("JoinedAt", state.joinedAt());
      tag.putLong("Next", state.nextDecision());
      tag.putLong("IntenseUntil", state.intenseUntil());
      tag.putInt("JoinAt", state.joinAt());
      tag.putInt("Events", state.events());
      tag.putDouble("Tension", state.tension());
      tag.putLongArray("LastEvents", state.lastEvents());
      tag.putIntArray("Recent", state.recent());
      CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
      persisted.put("lidar.presence", tag);
      player.getPersistentData().put("PlayerPersisted", persisted);
   }
}
