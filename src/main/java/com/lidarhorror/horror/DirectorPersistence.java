package com.lidarhorror.horror;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class DirectorPersistence {
   private static final String KEY = "lidar.presence";

   public static TensionState load(ServerPlayer player, TensionState.Tuning tuning) {
      TensionState result = new TensionState(
         player.m_20148_().getMostSignificantBits() ^ player.m_20148_().getLeastSignificantBits() ^ player.m_284548_().m_7328_(), tuning
      );
      CompoundTag saved = player.getPersistentData().m_128469_("PlayerPersisted").m_128469_("lidar.presence");
      if (saved.m_128441_("Seconds")) {
         result.restore(
            saved.m_128454_("Seconds"),
            saved.m_128454_("JoinedAt"),
            saved.m_128454_("Next"),
            saved.m_128454_("IntenseUntil"),
            saved.m_128451_("JoinAt"),
            saved.m_128451_("Events"),
            saved.m_128459_("Tension"),
            saved.m_128467_("LastEvents"),
            saved.m_128465_("Recent")
         );
      }

      return result;
   }

   public static void save(ServerPlayer player, TensionState state) {
      CompoundTag tag = new CompoundTag();
      tag.m_128356_("Seconds", state.seconds());
      tag.m_128356_("JoinedAt", state.joinedAt());
      tag.m_128356_("Next", state.nextDecision());
      tag.m_128356_("IntenseUntil", state.intenseUntil());
      tag.m_128405_("JoinAt", state.joinAt());
      tag.m_128405_("Events", state.events());
      tag.m_128347_("Tension", state.tension());
      tag.m_128388_("LastEvents", state.lastEvents());
      tag.m_128385_("Recent", state.recent());
      CompoundTag persisted = player.getPersistentData().m_128469_("PlayerPersisted");
      persisted.m_128365_("lidar.presence", tag);
      player.getPersistentData().m_128365_("PlayerPersisted", persisted);
   }
}
