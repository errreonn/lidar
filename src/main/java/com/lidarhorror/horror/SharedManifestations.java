/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$ServerTickEvent
 *  net.minecraftforge.event.entity.living.LivingDeathEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerChangedDimensionEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedOutEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerRespawnEvent
 *  net.minecraftforge.event.server.ServerStoppedEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.SharedManifestationMessage;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class SharedManifestations {
    public static final double RANGE = 96.0;
    private static final Map<Integer, Source> SOURCES = new LinkedHashMap<Integer, Source>();

    public static void observe(ServerPlayer owner, HorrorMessage message) {
        switch (message.action()) {
            case 0: {
                SharedManifestations.publish(owner, message.form());
                break;
            }
            case 10: {
                Source source = SharedManifestations.source(owner, message.id());
                source.style = message.kind();
                source.retireAt = owner.level().getGameTime() + 2400L;
                if (source.style == 2) {
                    SharedManifestations.withdraw(owner.server, message.id(), source);
                    break;
                }
                if (source.visual == null) break;
                SharedManifestations.reconcile(owner.server, message.id(), source, true);
                break;
            }
            case 1: {
                Source source = SOURCES.get(message.id());
                if (source == null || !source.owner.equals(owner.getUUID())) break;
                SharedManifestations.withdraw(owner.server, message.id(), source);
                source.visual = null;
                source.retireAt = owner.level().getGameTime() + 2400L;
                break;
            }
            case 5: {
                SharedManifestations.clearOwner(owner);
                break;
            }
        }
    }

    public static void publish(ServerPlayer owner, Manifestation form) {
        Source source = SharedManifestations.source(owner, form.id());
        source.visual = HorrorMessage.manifestation(form);
        source.expires = owner.level().getGameTime() + (long)form.durationTicks();
        source.retireAt = source.expires + 2400L;
        SharedManifestations.reconcile(owner.server, form.id(), source, true);
    }

    private static Source source(ServerPlayer owner, int id) {
        Source source = SOURCES.get(id);
        if (!(source == null || source.owner.equals(owner.getUUID()) && source.dimension == owner.level().dimension())) {
            SharedManifestations.withdraw(owner.server, id, source);
            SOURCES.remove(id);
            source = null;
        }
        if (source == null) {
            source = new Source(owner);
            SOURCES.put(id, source);
        }
        return source;
    }

    private static void reconcile(MinecraftServer server, int id, Source source, boolean refresh) {
        if (source.visual == null || source.style == 2) {
            return;
        }
        ServerLevel level = server.getLevel(source.dimension);
        if (level == null) {
            return;
        }
        long remaining = source.expires - level.getGameTime();
        if (remaining <= 0L) {
            return;
        }
        HorrorMessage m = source.visual;
        HorrorMessage snapshot = new HorrorMessage(m.action(), m.id(), m.kind(), m.x(), m.y(), m.z(), m.yaw(), m.height(), (int)remaining, m.seed(), m.strength());
        int color = source.style == 0 || m.form().form() == ManifestationForm.BARRIER ? -522133249 : -16776961;
        HashSet<UUID> nearby = new HashSet<UUID>();
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            if (viewer.getUUID().equals(source.owner) || !viewer.isAlive() || viewer.level() != level || viewer.getSharedFlag(m.x(), m.y() + (double)m.height() * 0.5, m.z()) > 9216.0) continue;
            nearby.add(viewer.getUUID());
            if (!refresh && source.viewers.contains(viewer.getUUID())) continue;
            HorrorNetwork.shared(viewer, new SharedManifestationMessage(source.owner, source.dimension, snapshot, color));
        }
        for (UUID previous : source.viewers) {
            if (nearby.contains(previous)) continue;
            SharedManifestations.remove(server.getPlayerList().lambda$placeNewPlayer$0(previous), source, id);
        }
        source.viewers.clear();
        source.viewers.addAll(nearby);
        if (refresh) {
            source.lastBroadcast = level.getGameTime();
        }
    }

    private static void remove(ServerPlayer viewer, Source source, int id) {
        if (viewer != null) {
            HorrorNetwork.shared(viewer, new SharedManifestationMessage(source.owner, source.dimension, new HorrorMessage(1, id, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f), -16776961));
        }
    }

    private static void withdraw(MinecraftServer server, int id, Source source) {
        for (UUID viewer : source.viewers) {
            SharedManifestations.remove(server.getPlayerList().lambda$placeNewPlayer$0(viewer), source, id);
        }
        source.viewers.clear();
    }

    public static void clearOwner(ServerPlayer player) {
        Iterator<Map.Entry<Integer, Source>> entries = SOURCES.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Integer, Source> entry = entries.next();
            if (!entry.getValue().owner.equals(player.getUUID())) continue;
            SharedManifestations.withdraw(player.server, entry.getKey(), entry.getValue());
            entries.remove();
        }
    }

    private static void forgetViewer(ServerPlayer player) {
        for (Source source : SOURCES.values()) {
            source.viewers.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        SharedManifestations.tick(event.getServer());
    }

    public static void tick(MinecraftServer server) {
        Iterator<Map.Entry<Integer, Source>> entries = SOURCES.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Integer, Source> entry = entries.next();
            Source source = entry.getValue();
            ServerPlayer owner = server.getPlayerList().lambda$placeNewPlayer$0(source.owner);
            ServerLevel level = server.getLevel(source.dimension);
            if (owner == null || !owner.isAlive() || owner.level() != level || level.getGameTime() >= source.retireAt) {
                SharedManifestations.withdraw(server, entry.getKey(), source);
                entries.remove();
                continue;
            }
            long now = level.getGameTime();
            if (source.visual != null && now >= source.expires) {
                SharedManifestations.withdraw(server, entry.getKey(), source);
                source.visual = null;
                continue;
            }
            if (source.visual == null || now % 5L != 0L) continue;
            SharedManifestations.reconcile(server, entry.getKey(), source, now - source.lastBroadcast >= 20L);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            SharedManifestations.clearOwner(player2);
            SharedManifestations.forgetViewer(player2);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            SharedManifestations.clearOwner(player2);
            SharedManifestations.forgetViewer(player2);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            SharedManifestations.clearOwner(player2);
            SharedManifestations.forgetViewer(player2);
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)livingEntity;
            SharedManifestations.clearOwner(player);
            SharedManifestations.forgetViewer(player);
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        SOURCES.clear();
    }

    private static final class Source {
        final UUID owner;
        final ResourceKey<Level> dimension;
        final Set<UUID> viewers = new HashSet<UUID>();
        HorrorMessage visual;
        int style = 1;
        long expires;
        long retireAt;
        long lastBroadcast;

        Source(ServerPlayer player) {
            this.owner = player.getUUID();
            this.dimension = player.level().dimension();
        }
    }
}

