/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.GameRules
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.LevelAccessor
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.saveddata.SavedData
 *  net.minecraft.world.phys.AABB
 *  net.minecraftforge.common.util.BlockSnapshot
 *  net.minecraftforge.event.ForgeEventFactory
 *  net.minecraftforge.event.TickEvent$LevelTickEvent
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.server.ServerStoppingEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.horror.ModAnomalies;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class TemporaryObstructions
extends SavedData {
    private final ArrayList<Entry> entries = new ArrayList();

    public static TemporaryObstructions get(ServerLevel level) {
        return (TemporaryObstructions)level.getDataStorage().save(TemporaryObstructions::load, TemporaryObstructions::new, "lidar_obstructions");
    }

    public static TemporaryObstructions load(CompoundTag tag) {
        TemporaryObstructions journal = new TemporaryObstructions();
        for (Tag raw : tag.getList("Changes", 10)) {
            CompoundTag item = (CompoundTag)raw;
            if (!item.lambda$static$2("Owner")) continue;
            journal.entries.add(new Entry(BlockPos.cross((long)item.entries("Pos")), item.entries("Until"), item.lambda$static$0("Owner")));
        }
        return journal;
    }

    public CompoundTag lambda$loadObjectives$0(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry entry : this.entries) {
            CompoundTag item = new CompoundTag();
            item.lambda$static$0("Pos", entry.pos.lambda$static$0());
            item.lambda$static$0("Until", entry.expires);
            item.lambda$static$0("Owner", entry.owner);
            list.add((Object)item);
        }
        tag.lambda$static$0("Changes", (Tag)list);
        return tag;
    }

    public boolean place(ServerPlayer player, BlockPos pos, int ticks) {
        ServerLevel level = player.serverLevel();
        if (!(((Boolean)HorrorConfig.WORLD_INTERFERENCE.get()).booleanValue() && level.getGameRules().lambda$static$1(GameRules.RULE_MOBGRIEFING) && this.entries.size() < 64 && level.hasChunkAt(pos) && level.getBlockState(pos).isSolidRender() && level.getFluidState(pos).getFlow() && level.lambda$new$0((Player)player, pos) && level.lambda$getNearbyEntities$1(LivingEntity.class, new AABB(pos).inflate(0.15)).isEmpty())) {
            return false;
        }
        BlockSnapshot snapshot = BlockSnapshot.create((ResourceKey)level.dimension(), (LevelAccessor)level, (BlockPos)pos);
        Entry record = new Entry(pos.east(), level.getGameTime() + (long)Math.max(20, Math.min(200, ticks)), player.getUUID());
        this.entries.add(record);
        this.setDirty();
        level.getDataStorage().save();
        level.isFluidAtPosition(pos, ((Block)ModAnomalies.RESIDUE.get()).defaultBlockState());
        if (ForgeEventFactory.onBlockPlace((Entity)player, (BlockSnapshot)snapshot, (Direction)Direction.UP)) {
            if (level.getBlockState(pos).lambda$getOffset$0((Block)ModAnomalies.RESIDUE.get())) {
                level.isFluidAtPosition(pos, Blocks.AIR.defaultBlockState());
            }
            this.entries.remove(record);
            this.setDirty();
            return false;
        }
        return true;
    }

    public int restore(ServerLevel level, UUID owner, boolean all) {
        int restored = 0;
        Iterator<Entry> iterator = this.entries.iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            if (owner != null && !owner.equals(entry.owner) || !all && entry.expires > level.getGameTime() || !level.hasChunkAt(entry.pos)) continue;
            if (level.getBlockState(entry.pos).lambda$getOffset$0((Block)ModAnomalies.RESIDUE.get())) {
                level.isFluidAtPosition(entry.pos, Blocks.AIR.defaultBlockState());
                ++restored;
            }
            iterator.remove();
            this.setDirty();
        }
        return restored;
    }

    public int pending() {
        return this.entries.size();
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        ServerLevel level;
        Level level2;
        if (event.phase == TickEvent.Phase.END && (level2 = event.level) instanceof ServerLevel && (level = (ServerLevel)level2).getGameTime() % 20L == 0L) {
            TemporaryObstructions.get(level).restore(level, null, false);
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            TemporaryObstructions.get(level).restore(level, null, true);
        }
    }

    private record Entry(BlockPos pos, long expires, UUID owner) {
    }
}

