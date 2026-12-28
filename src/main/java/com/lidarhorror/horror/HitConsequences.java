/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedOutEvent
 *  net.minecraftforge.event.server.ServerStoppedEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class HitConsequences {
    private static final Map<UUID, Delivery> LAST = new HashMap<UUID, Delivery>();

    public static void landed(ServerPlayer player, Vec3 attacker, float intensity) {
        if (!player.isAlive() || !ScannerItem.carriedBy((Player)player)) {
            return;
        }
        HitConsequences.random(player, attacker, intensity);
    }

    public static void random(ServerPlayer player, Vec3 attacker, float intensity) {
        EntityDirector.Session state = EntityDirector.session(player);
        Delivery prior = LAST.get(player.getUUID());
        HitAftereffect effect = HitAftereffect.choose(state.random, ScannerUpgrades.hasSweep((Player)player), state.memoryPercent > 0 || state.mode != 0, prior == null ? 0 : prior.effect.code, intensity);
        HitConsequences.send(player, effect, attacker, intensity, player.getRandom().nextLong());
    }

    public static void send(ServerPlayer player, HitAftereffect effect, Vec3 attacker, float intensity, long seed) {
        int source = EntityDirector.nextSource();
        float strength = Math.max(0.2f, Math.min(1.0f, intensity));
        LAST.put(player.getUUID(), new Delivery(source, effect, player.level().getGameTime()));
        HorrorNetwork.send(player, new HorrorMessage(18, source, effect.code, attacker.x, attacker.y, attacker.z, 0.0f, 1.0f, effect.ticks, seed, strength));
    }

    public static Delivery last(ServerPlayer player) {
        return LAST.get(player.getUUID());
    }

    public static void clear(ServerPlayer player) {
        LAST.remove(player.getUUID());
        HorrorNetwork.send(player, new HorrorMessage(18, 0, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        LAST.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        LAST.clear();
    }

    public record Delivery(int source, HitAftereffect effect, long tick) {
    }
}

