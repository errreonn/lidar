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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class WorldEditJournal extends SavedData {
   private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> false);
   private final Map<BlockPos, WorldEditJournal.Entry> entries = new LinkedHashMap<>();
   private final Map<BlockPos, Long> suppressed = new HashMap<>();

   public static boolean applying() {
      return APPLYING.get();
   }

   public static WorldEditJournal get(ServerLevel level) {
      return (WorldEditJournal)level.getDataStorage().computeIfAbsent(WorldEditJournal::load, WorldEditJournal::new, "lidar_world_edits");
   }

   public static WorldEditJournal load(CompoundTag tag) {
      WorldEditJournal out = new WorldEditJournal();

      for (Tag raw : tag.getList("Entries", 10)) {
         CompoundTag t = (CompoundTag)raw;
         if (t.hasUUID("Owner")) {
            BlockPos pos = BlockPos.of(t.getLong("Pos"));
            out.entries
               .put(
                  pos,
                  new WorldEditJournal.Entry(
                     pos,
                     NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), t.getCompound("Before")),
                     NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), t.getCompound("After")),
                     t.getUUID("Owner"),
                     t.getLong("Until"),
                     t.getBoolean("NoDrops")
                  )
               );
         }
      }

      return out;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (WorldEditJournal.Entry e : this.entries.values()) {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", e.pos.asLong());
         t.put("Before", NbtUtils.writeBlockState(e.before));
         t.put("After", NbtUtils.writeBlockState(e.after));
         t.putUUID("Owner", e.owner);
         t.putLong("Until", e.until);
         t.putBoolean("NoDrops", e.noDrops);
         list.add(t);
      }

      tag.put("Entries", list);
      return tag;
   }

   public boolean change(ServerPlayer player, BlockPos pos, BlockState after, int ticks, boolean noDrops) {
      return this.batch(player, List.of(new WorldEditJournal.Change(pos, after, noDrops)), ticks) > 0;
   }

   public int batch(ServerPlayer player, List<WorldEditJournal.Change> changes, int ticks) {
      ServerLevel level = player.serverLevel();
      if ((Boolean)HorrorConfig.WORLD_INTERFERENCE.get() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         ArrayList<WorldEditJournal.Entry> accepted = new ArrayList<>();
         HashSet<BlockPos> unique = new HashSet<>();

         for (WorldEditJournal.Change change : changes) {
            BlockPos pos = change.pos.immutable();
            if (unique.add(pos) && this.entries.size() + accepted.size() < 2048 && level.hasChunkAt(pos) && level.mayInteract(player, pos)) {
               WorldEditJournal.Entry previous = this.entries.get(pos);
               if (previous != null && !level.getBlockState(pos).equals(previous.after)) {
                  this.entries.remove(pos);
                  this.setDirty();
               } else if (previous != null) {
                  continue;
               }

               BlockState before = level.getBlockState(pos);
               if (!before.equals(change.after)
                  && !before.hasBlockEntity()
                  && before.getFluidState().isEmpty()
                  && !(before.getDestroySpeed(level, pos) < 0.0F)
                  && (change.after.isAir() || level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(0.05)).isEmpty())) {
                  accepted.add(
                     new WorldEditJournal.Entry(
                        pos, before, change.after, player.getUUID(), level.getGameTime() + Math.max(20, Math.min(36000, ticks)), change.noDrops
                     )
                  );
               }
            }
         }

         if (accepted.isEmpty()) {
            return 0;
         } else {
            for (WorldEditJournal.Entry e : accepted) {
               this.entries.put(e.pos, e);
            }

            this.setDirty();
            level.getDataStorage().save();
            boolean canceled = false;
            APPLYING.set(true);

            try {
               for (WorldEditJournal.Entry e : accepted) {
                  if (e.after.isAir() && MinecraftForge.EVENT_BUS.post(new BreakEvent(level, e.pos, e.before, player))) {
                     canceled = true;
                     break;
                  }

                  BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, e.pos);
                  level.setBlockAndUpdate(e.pos, e.after);
                  if (!e.after.isAir() && ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
                     canceled = true;
                     break;
                  }
               }
            } finally {
               APPLYING.set(false);
            }

            if (canceled) {
               for (WorldEditJournal.Entry e : accepted) {
                  if (level.getBlockState(e.pos).equals(e.after)) {
                     level.setBlockAndUpdate(e.pos, e.before);
                  }

                  this.entries.remove(e.pos);
               }

               this.setDirty();
               return 0;
            } else {
               return accepted.size();
            }
         }
      } else {
         return 0;
      }
   }

   public int restore(ServerLevel level, UUID owner, boolean all) {
      int count = 0;
      Iterator<WorldEditJournal.Entry> it = this.entries.values().iterator();

      while (it.hasNext()) {
         WorldEditJournal.Entry e = it.next();
         if ((owner == null || owner.equals(e.owner)) && (all || e.until <= level.getGameTime()) && level.hasChunkAt(e.pos)) {
            if (!level.getBlockState(e.pos).equals(e.after)) {
               it.remove();
               this.setDirty();
            } else if (e.before.isAir()
               || level.getServer().getPlayerList().getPlayer(e.owner) != null && level.getEntitiesOfClass(LivingEntity.class, new AABB(e.pos).inflate(0.1)).isEmpty()) {
               level.setBlockAndUpdate(e.pos, e.before);
               it.remove();
               this.setDirty();
               count++;
            }
         }
      }

      return count;
   }

   public boolean suppressLoot(BlockPos pos, long now) {
      return this.suppressed.getOrDefault(pos, Long.MIN_VALUE) >= now;
   }

   public int pending() {
      return this.entries.size();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void breakBlock(BreakEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         WorldEditJournal journal = get(level);
         WorldEditJournal.Entry e = journal.entries.get(event.getPos());
         if (e != null && e.noDrops && e.after.equals(event.getState())) {
            journal.suppressed.put(event.getPos().immutable(), level.getGameTime() + 2L);
            event.setExpToDrop(0);
         }
      }
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level && level.getGameTime() % 20L == 0L) {
         WorldEditJournal journal = get(level);
         journal.restore(level, null, false);
         journal.suppressed.values().removeIf(until -> until < level.getGameTime());
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent event) {
      for (ServerLevel level : event.getServer().getAllLevels()) {
         get(level).restore(level, null, true);
      }
   }

   public record Change(BlockPos pos, BlockState after, boolean noDrops) {
   }

   private record Entry(BlockPos pos, BlockState before, BlockState after, UUID owner, long until, boolean noDrops) {
   }
}
