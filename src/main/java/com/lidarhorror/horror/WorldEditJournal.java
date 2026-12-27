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
      return (WorldEditJournal)level.m_8895_().m_164861_(WorldEditJournal::load, WorldEditJournal::new, "lidar_world_edits");
   }

   public static WorldEditJournal load(CompoundTag tag) {
      WorldEditJournal out = new WorldEditJournal();

      for (Tag raw : tag.m_128437_("Entries", 10)) {
         CompoundTag t = (CompoundTag)raw;
         if (t.m_128403_("Owner")) {
            BlockPos pos = BlockPos.m_122022_(t.m_128454_("Pos"));
            out.entries
               .put(
                  pos,
                  new WorldEditJournal.Entry(
                     pos,
                     NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), t.m_128469_("Before")),
                     NbtUtils.m_247651_(BuiltInRegistries.f_256975_.m_255303_(), t.m_128469_("After")),
                     t.m_128342_("Owner"),
                     t.m_128454_("Until"),
                     t.m_128471_("NoDrops")
                  )
               );
         }
      }

      return out;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      ListTag list = new ListTag();

      for (WorldEditJournal.Entry e : this.entries.values()) {
         CompoundTag t = new CompoundTag();
         t.m_128356_("Pos", e.pos.m_121878_());
         t.m_128365_("Before", NbtUtils.m_129202_(e.before));
         t.m_128365_("After", NbtUtils.m_129202_(e.after));
         t.m_128362_("Owner", e.owner);
         t.m_128356_("Until", e.until);
         t.m_128379_("NoDrops", e.noDrops);
         list.add(t);
      }

      tag.m_128365_("Entries", list);
      return tag;
   }

   public boolean change(ServerPlayer player, BlockPos pos, BlockState after, int ticks, boolean noDrops) {
      return this.batch(player, List.of(new WorldEditJournal.Change(pos, after, noDrops)), ticks) > 0;
   }

   public int batch(ServerPlayer player, List<WorldEditJournal.Change> changes, int ticks) {
      ServerLevel level = player.m_284548_();
      if ((Boolean)HorrorConfig.WORLD_INTERFERENCE.get() && level.m_46469_().m_46207_(GameRules.f_46132_)) {
         ArrayList<WorldEditJournal.Entry> accepted = new ArrayList<>();
         HashSet<BlockPos> unique = new HashSet<>();

         for (WorldEditJournal.Change change : changes) {
            BlockPos pos = change.pos.m_7949_();
            if (unique.add(pos) && this.entries.size() + accepted.size() < 2048 && level.m_46805_(pos) && level.m_7966_(player, pos)) {
               WorldEditJournal.Entry previous = this.entries.get(pos);
               if (previous != null && !level.m_8055_(pos).equals(previous.after)) {
                  this.entries.remove(pos);
                  this.m_77762_();
               } else if (previous != null) {
                  continue;
               }

               BlockState before = level.m_8055_(pos);
               if (!before.equals(change.after)
                  && !before.m_155947_()
                  && before.m_60819_().m_76178_()
                  && !(before.m_60800_(level, pos) < 0.0F)
                  && (change.after.m_60795_() || level.m_45976_(LivingEntity.class, new AABB(pos).m_82400_(0.05)).isEmpty())) {
                  accepted.add(
                     new WorldEditJournal.Entry(
                        pos, before, change.after, player.m_20148_(), level.m_46467_() + Math.max(20, Math.min(36000, ticks)), change.noDrops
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

            this.m_77762_();
            level.m_8895_().m_78151_();
            boolean canceled = false;
            APPLYING.set(true);

            try {
               for (WorldEditJournal.Entry e : accepted) {
                  if (e.after.m_60795_() && MinecraftForge.EVENT_BUS.post(new BreakEvent(level, e.pos, e.before, player))) {
                     canceled = true;
                     break;
                  }

                  BlockSnapshot snapshot = BlockSnapshot.create(level.m_46472_(), level, e.pos);
                  level.m_46597_(e.pos, e.after);
                  if (!e.after.m_60795_() && ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
                     canceled = true;
                     break;
                  }
               }
            } finally {
               APPLYING.set(false);
            }

            if (canceled) {
               for (WorldEditJournal.Entry e : accepted) {
                  if (level.m_8055_(e.pos).equals(e.after)) {
                     level.m_46597_(e.pos, e.before);
                  }

                  this.entries.remove(e.pos);
               }

               this.m_77762_();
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
         if ((owner == null || owner.equals(e.owner)) && (all || e.until <= level.m_46467_()) && level.m_46805_(e.pos)) {
            if (!level.m_8055_(e.pos).equals(e.after)) {
               it.remove();
               this.m_77762_();
            } else if (e.before.m_60795_()
               || level.m_7654_().m_6846_().m_11259_(e.owner) != null && level.m_45976_(LivingEntity.class, new AABB(e.pos).m_82400_(0.1)).isEmpty()) {
               level.m_46597_(e.pos, e.before);
               it.remove();
               this.m_77762_();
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
            journal.suppressed.put(event.getPos().m_7949_(), level.m_46467_() + 2L);
            event.setExpToDrop(0);
         }
      }
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level && level.m_46467_() % 20L == 0L) {
         WorldEditJournal journal = get(level);
         journal.restore(level, null, false);
         journal.suppressed.values().removeIf(until -> until < level.m_46467_());
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent event) {
      for (ServerLevel level : event.getServer().m_129785_()) {
         get(level).restore(level, null, true);
      }
   }

   public record Change(BlockPos pos, BlockState after, boolean noDrops) {
   }

   private record Entry(BlockPos pos, BlockState before, BlockState after, UUID owner, long until, boolean noDrops) {
   }
}
