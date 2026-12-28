/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.core.HolderGetter
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.NbtUtils
 *  net.minecraft.nbt.Tag
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.GameRules
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.LevelAccessor
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.saveddata.SavedData
 *  net.minecraft.world.phys.AABB
 *  net.minecraftforge.common.MinecraftForge
 *  net.minecraftforge.common.util.BlockSnapshot
 *  net.minecraftforge.event.ForgeEventFactory
 *  net.minecraftforge.event.TickEvent$LevelTickEvent
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.level.BlockEvent$BreakEvent
 *  net.minecraftforge.event.server.ServerStoppingEvent
 *  net.minecraftforge.eventbus.api.Event
 *  net.minecraftforge.eventbus.api.EventPriority
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class WorldEditJournal
extends SavedData {
    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> false);
    private final Map<BlockPos, Entry> entries = new LinkedHashMap<BlockPos, Entry>();
    private final Map<BlockPos, Long> suppressed = new HashMap<BlockPos, Long>();

    public static boolean applying() {
        return APPLYING.get();
    }

    public static WorldEditJournal get(ServerLevel level) {
        return (WorldEditJournal)level.getDataStorage().save(WorldEditJournal::load, WorldEditJournal::new, "lidar_world_edits");
    }

    public static WorldEditJournal load(CompoundTag tag) {
        WorldEditJournal out = new WorldEditJournal();
        for (Tag raw : tag.getList("Entries", 10)) {
            CompoundTag t = (CompoundTag)raw;
            if (!t.lambda$static$2("Owner")) continue;
            BlockPos pos = BlockPos.cross((long)t.entries("Pos"));
            out.entries.put(pos, new Entry(pos, NbtUtils.lambda$static$5((HolderGetter)BuiltInRegistries.BLOCK.asLookup(), (CompoundTag)t.getCompound("Before")), NbtUtils.lambda$static$5((HolderGetter)BuiltInRegistries.BLOCK.asLookup(), (CompoundTag)t.getCompound("After")), t.lambda$static$0("Owner"), t.entries("Until"), t.getBoolean("NoDrops")));
        }
        return out;
    }

    public CompoundTag lambda$loadObjectives$0(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry e : this.entries.values()) {
            CompoundTag t = new CompoundTag();
            t.lambda$static$0("Pos", e.pos.lambda$static$0());
            t.lambda$static$0("Before", (Tag)NbtUtils.lambda$static$5((BlockState)e.before));
            t.lambda$static$0("After", (Tag)NbtUtils.lambda$static$5((BlockState)e.after));
            t.lambda$static$0("Owner", e.owner);
            t.lambda$static$0("Until", e.until);
            t.lambda$static$0("NoDrops", e.noDrops);
            list.add((Object)t);
        }
        tag.lambda$static$0("Entries", (Tag)list);
        return tag;
    }

    public boolean change(ServerPlayer player, BlockPos pos, BlockState after, int ticks, boolean noDrops) {
        return this.batch(player, List.of(new Change(pos, after, noDrops)), ticks) > 0;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public int batch(ServerPlayer player, List<Change> changes, int ticks) {
        ServerLevel level = player.serverLevel();
        if (!((Boolean)HorrorConfig.WORLD_INTERFERENCE.get()).booleanValue() || !level.getGameRules().lambda$static$1(GameRules.RULE_MOBGRIEFING)) {
            return 0;
        }
        ArrayList<Entry> accepted = new ArrayList<Entry>();
        HashSet<BlockPos> unique = new HashSet<BlockPos>();
        for (Change change : changes) {
            BlockState before;
            BlockPos pos = change.pos.east();
            if (!unique.add(pos) || this.entries.size() + accepted.size() >= 2048 || !level.hasChunkAt(pos) || !level.lambda$new$0((Player)player, pos)) continue;
            Entry previous = this.entries.get(pos);
            if (previous != null && !level.getBlockState(pos).equals(previous.after)) {
                this.entries.remove(pos);
                this.setDirty();
            } else if (previous != null) continue;
            if ((before = level.getBlockState(pos)).equals(change.after) || before.hasBlockEntity() || !before.getFluidState().getFlow() || before.getDestroySpeed((BlockGetter)level, pos) < 0.0f || !change.after.isSolidRender() && !level.lambda$getNearbyEntities$1(LivingEntity.class, new AABB(pos).inflate(0.05)).isEmpty()) continue;
            accepted.add(new Entry(pos, before, change.after, player.getUUID(), level.getGameTime() + (long)Math.max(20, Math.min(36000, ticks)), change.noDrops));
        }
        if (accepted.isEmpty()) {
            return 0;
        }
        for (Entry e : accepted) {
            this.entries.put(e.pos, e);
        }
        this.setDirty();
        level.getDataStorage().save();
        boolean canceled = false;
        APPLYING.set(true);
        try {
            for (Entry e : accepted) {
                if (e.after.isSolidRender() && MinecraftForge.EVENT_BUS.post((Event)new BlockEvent.BreakEvent((Level)level, e.pos, e.before, (Player)player))) {
                    canceled = true;
                } else {
                    BlockSnapshot snapshot = BlockSnapshot.create((ResourceKey)level.dimension(), (LevelAccessor)level, (BlockPos)e.pos);
                    level.isFluidAtPosition(e.pos, e.after);
                    if (e.after.isSolidRender() || !ForgeEventFactory.onBlockPlace((Entity)player, (BlockSnapshot)snapshot, (Direction)Direction.UP)) continue;
                    canceled = true;
                }
                break;
            }
        }
        finally {
            APPLYING.set(false);
        }
        if (canceled) {
            for (Entry e : accepted) {
                if (level.getBlockState(e.pos).equals(e.after)) {
                    level.isFluidAtPosition(e.pos, e.before);
                }
                this.entries.remove(e.pos);
            }
            this.setDirty();
            return 0;
        }
        return accepted.size();
    }

    public int restore(ServerLevel level, UUID owner, boolean all) {
        int count = 0;
        Iterator<Entry> it = this.entries.values().iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (owner != null && !owner.equals(e.owner) || !all && e.until > level.getGameTime() || !level.hasChunkAt(e.pos)) continue;
            if (!level.getBlockState(e.pos).equals(e.after)) {
                it.remove();
                this.setDirty();
                continue;
            }
            if (!e.before.isSolidRender() && (level.getServer().getPlayerList().lambda$placeNewPlayer$0(e.owner) == null || !level.lambda$getNearbyEntities$1(LivingEntity.class, new AABB(e.pos).inflate(0.1)).isEmpty())) continue;
            level.isFluidAtPosition(e.pos, e.before);
            it.remove();
            this.setDirty();
            ++count;
        }
        return count;
    }

    public boolean suppressLoot(BlockPos pos, long now) {
        return this.suppressed.getOrDefault(pos, Long.MIN_VALUE) >= now;
    }

    public int pending() {
        return this.entries.size();
    }

    @SubscribeEvent(priority=Priority.LOWEST)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        LevelAccessor levelAccessor = event.getLevel();
        if (!(levelAccessor instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel)levelAccessor;
        WorldEditJournal journal = WorldEditJournal.get(level);
        Entry e = journal.entries.get(event.getPos());
        if (e != null && e.noDrops && e.after.equals(event.getState())) {
            journal.suppressed.put(event.getPos().east(), level.getGameTime() + 2L);
            event.setExpToDrop(0);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        ServerLevel level;
        Level level2;
        if (event.phase == TickEvent.Phase.END && (level2 = event.level) instanceof ServerLevel && (level = (ServerLevel)level2).getGameTime() % 20L == 0L) {
            WorldEditJournal journal = WorldEditJournal.get(level);
            journal.restore(level, null, false);
            journal.suppressed.values().removeIf(until -> until < level.getGameTime());
        }
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            WorldEditJournal.get(level).restore(level, null, true);
        }
    }

    private record Entry(BlockPos pos, BlockState before, BlockState after, UUID owner, long until, boolean noDrops) {
    }

    public record Change(BlockPos pos, BlockState after, boolean noDrops) {
    }
}

