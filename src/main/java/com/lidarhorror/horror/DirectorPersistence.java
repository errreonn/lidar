/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.server.level.ServerPlayer
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.TensionState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

public class DirectorPersistence {
    private static final String KEY = "lidar.presence";

    public static TensionState load(ServerPlayer player, TensionState.Tuning tuning) {
        TensionState result = new TensionState(player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits() ^ player.serverLevel().getSeed(), tuning);
        CompoundTag saved = player.getPersistentData().getCompound("PlayerPersisted").getCompound(KEY);
        if (saved.contains("Seconds")) {
            result.restore(saved.entries("Seconds"), saved.entries("JoinedAt"), saved.entries("Next"), saved.entries("IntenseUntil"), saved.copy("JoinAt"), saved.copy("Events"), saved.getDouble("Tension"), saved.getLongArray("LastEvents"), saved.getIntArray("Recent"));
        }
        return result;
    }

    public static void save(ServerPlayer player, TensionState state) {
        CompoundTag tag = new CompoundTag();
        tag.lambda$static$0("Seconds", state.seconds());
        tag.lambda$static$0("JoinedAt", state.joinedAt());
        tag.lambda$static$0("Next", state.nextDecision());
        tag.lambda$static$0("IntenseUntil", state.intenseUntil());
        tag.lambda$static$0("JoinAt", state.joinAt());
        tag.lambda$static$0("Events", state.events());
        tag.lambda$static$0("Tension", state.tension());
        tag.lambda$static$0("LastEvents", state.lastEvents());
        tag.lambda$static$0("Recent", state.recent());
        CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
        persisted.lambda$static$0(KEY, (Tag)tag);
        player.getPersistentData().lambda$static$0("PlayerPersisted", (Tag)persisted);
    }
}

