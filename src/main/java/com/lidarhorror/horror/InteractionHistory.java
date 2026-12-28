/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.util.Mth
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.DoorBlock
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.properties.DoubleBlockHalf
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$PlayerTickEvent
 *  net.minecraftforge.event.entity.item.ItemTossEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedOutEvent
 *  net.minecraftforge.event.entity.player.PlayerInteractEvent$LeftClickBlock
 *  net.minecraftforge.event.entity.player.PlayerInteractEvent$LeftClickBlock$Action
 *  net.minecraftforge.event.entity.player.PlayerInteractEvent$RightClickBlock
 *  net.minecraftforge.event.level.BlockEvent$BreakEvent
 *  net.minecraftforge.event.level.BlockEvent$EntityPlaceEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.WorldEditJournal;
import com.lidarhorror.network.PlayerActionReport;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class InteractionHistory {
    private static final Map<UUID, Observation> DATA = new HashMap<UUID, Observation>();

    public static Observation get(ServerPlayer player) {
        return DATA.computeIfAbsent(player.getUUID(), ignored -> {
            Observation o = new Observation();
            CompoundTag saved = player.getPersistentData().getCompound("PlayerPersisted").getCompound("lidar.habits");
            o.resets = saved.copy("Resets");
            o.placed = saved.copy("Placed");
            o.doors = saved.copy("Doors");
            return o;
        });
    }

    public static void action(ServerPlayer player, PlayerActionReport report) {
        Observation o = InteractionHistory.get(player);
        long now = player.level().getGameTime();
        if (now - o.actionTimes[report.action()] < 4L) {
            return;
        }
        o.actionTimes[report.action()] = now;
        switch (report.action()) {
            case 0: {
                ++o.resets;
                break;
            }
            case 1: {
                ++o.fullScans;
                o.lastFull = now;
                break;
            }
            case 2: {
                o.localStopped = now;
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        Player player;
        if (event.phase != TickEvent.Phase.END || !((player = event.player) instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        Observation o = InteractionHistory.get(player2);
        if (o.dimension != player2.level().dimension()) {
            o.dimension = player2.level().dimension();
            o.previous = player2.position();
            o.turnAnchor = player2.getYRot();
            o.trail.clear();
            o.broken = null;
            o.work = null;
            o.door = null;
        }
        boolean moving = player2.position().multiply(o.previous).lambda$static$2() > 4.0E-4;
        o.moving = moving ? o.moving + 1 : 0;
        o.idle = moving ? 0 : o.idle + 1;
        int n = o.working = player2.containerMenu != player2.inventoryMenu ? o.working + 1 : Math.max(0, o.working - 1);
        if (Math.abs(Mth.murmurHash3Mixer((float)(player2.getYRot() - o.turnAnchor))) >= 25.0f) {
            ++o.turns;
            o.turnAnchor = player2.getYRot();
        }
        o.previous = player2.position();
        o.previousYaw = player2.getYRot();
        o.trail.addLast(new Moment(player2.position(), player2.getYRot(), player2.level().getGameTime()));
        while (o.trail.size() > 240) {
            o.trail.removeFirst();
        }
    }

    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        Observation o = InteractionHistory.get(player2);
        BlockState state = player2.level().getBlockState(event.getPos());
        o.work = event.getPos().east();
        o.workedAt = player2.level().getGameTime();
        if (state.getMenuProvider() instanceof DoorBlock) {
            o.door = (state.makeNeighbourValues((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? event.getPos().below() : event.getPos()).east();
            ++o.doors;
        }
    }

    @SubscribeEvent
    public static void tap(PlayerInteractEvent.LeftClickBlock event) {
        ServerPlayer player;
        block6: {
            block5: {
                Player player2 = event.getEntity();
                if (!(player2 instanceof ServerPlayer)) break block5;
                player = (ServerPlayer)player2;
                if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) break block6;
            }
            return;
        }
        Observation o = InteractionHistory.get(player);
        long now = player.level().getGameTime();
        if (now - o.lastTap < 3L) {
            return;
        }
        o.lastTap = now;
        o.tapped = event.getPos().east();
        o.taps.addLast(now);
        while (o.taps.size() > 3) {
            o.taps.removeFirst();
        }
    }

    @SubscribeEvent
    public static void broken(BlockEvent.BreakEvent event) {
        Player player;
        if (WorldEditJournal.applying() || !((player = event.getPlayer()) instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        Observation o = InteractionHistory.get(player2);
        o.broken = event.getPos().east();
        o.brokenState = event.getState();
        o.brokenAt = player2.level().getGameTime();
    }

    @SubscribeEvent
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        Entity entity;
        if (!WorldEditJournal.applying() && (entity = event.getEntity()) instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            Observation o = InteractionHistory.get(player);
            ++o.placed;
            o.work = event.getPos().east();
            o.workedAt = player.level().getGameTime();
        }
    }

    @SubscribeEvent
    public static void tossed(ItemTossEvent event) {
        Player player = event.getPlayer();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            InteractionHistory.get((ServerPlayer)player2).dropped = event.getEntity().getUUID();
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Observation o = DATA.remove(event.getEntity().getUUID());
        if (o == null) {
            return;
        }
        CompoundTag root = event.getEntity().getPersistentData().getCompound("PlayerPersisted");
        CompoundTag saved = new CompoundTag();
        saved.lambda$static$0("Resets", o.resets);
        saved.lambda$static$0("Placed", o.placed);
        saved.lambda$static$0("Doors", o.doors);
        root.lambda$static$0("lidar.habits", (Tag)saved);
        event.getEntity().getPersistentData().lambda$static$0("PlayerPersisted", (Tag)root);
    }

    public static final class Observation {
        public Vec3 previous = Vec3.ZERO;
        public float previousYaw;
        private float turnAnchor;
        public int moving;
        public int idle;
        public int working;
        public int turns;
        public int fullScans;
        public int resets;
        public int placed;
        public int doors;
        public long localStopped = -10000L;
        public long lastFull = -10000L;
        public long brokenAt = -10000L;
        public long lastTap = -10000L;
        public long workedAt = -10000L;
        public BlockPos broken;
        public BlockPos door;
        public BlockPos work;
        public BlockPos tapped;
        public BlockState brokenState;
        public UUID dropped;
        public final ArrayDeque<Long> taps = new ArrayDeque();
        public final ArrayDeque<Moment> trail = new ArrayDeque();
        public final long[] actionTimes = new long[]{-1000L, -1000L, -1000L};
        private ResourceKey<Level> dimension;

        public Moment past(int ticks) {
            if (this.trail.isEmpty()) {
                return null;
            }
            long target = this.trail.getLast().tick - (long)ticks;
            for (Moment m : this.trail) {
                if (m.tick < target) continue;
                return m;
            }
            return this.trail.getFirst();
        }
    }

    public record Moment(Vec3 feet, float yaw, long tick) {
    }
}

