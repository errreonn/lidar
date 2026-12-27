package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class TemporaryObstructions extends SavedData {
   private final ArrayList<TemporaryObstructions.Entry> entries = new ArrayList<>();

   public static TemporaryObstructions get(ServerLevel level) {
      return (TemporaryObstructions)level.m_8895_().m_164861_(TemporaryObstructions::load, TemporaryObstructions::new, "lidar_obstructions");
   }

   public static TemporaryObstructions load(CompoundTag tag) {
      TemporaryObstructions journal = new TemporaryObstructions();

      for (Tag raw : tag.m_128437_("Changes", 10)) {
         CompoundTag item = (CompoundTag)raw;
         if (item.m_128403_("Owner")) {
            journal.entries.add(new TemporaryObstructions.Entry(BlockPos.m_122022_(item.m_128454_("Pos")), item.m_128454_("Until"), item.m_128342_("Owner")));
         }
      }

      return journal;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      ListTag list = new ListTag();

      for (TemporaryObstructions.Entry entry : this.entries) {
         CompoundTag item = new CompoundTag();
         item.m_128356_("Pos", entry.pos.m_121878_());
         item.m_128356_("Until", entry.expires);
         item.m_128362_("Owner", entry.owner);
         list.add(item);
      }

      tag.m_128365_("Changes", list);
      return tag;
   }

   public boolean place(ServerPlayer player, BlockPos pos, int ticks) {
      ServerLevel level = player.m_284548_();
      if ((Boolean)HorrorConfig.WORLD_INTERFERENCE.get()
         && level.m_46469_().m_46207_(GameRules.f_46132_)
         && this.entries.size() < 64
         && level.m_46805_(pos)
         && level.m_8055_(pos).m_60795_()
         && level.m_6425_(pos).m_76178_()
         && level.m_7966_(player, pos)
         && level.m_45976_(LivingEntity.class, new AABB(pos).m_82400_(0.15)).isEmpty()) {
         BlockSnapshot snapshot = BlockSnapshot.create(level.m_46472_(), level, pos);
         TemporaryObstructions.Entry record = new TemporaryObstructions.Entry(
            pos.m_7949_(), level.m_46467_() + Math.max(20, Math.min(200, ticks)), player.m_20148_()
         );
         this.entries.add(record);
         this.m_77762_();
         level.m_8895_().m_78151_();
         level.m_46597_(pos, ((Block)ModAnomalies.RESIDUE.get()).m_49966_());
         if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
            if (level.m_8055_(pos).m_60713_((Block)ModAnomalies.RESIDUE.get())) {
               level.m_46597_(pos, Blocks.f_50016_.m_49966_());
            }

            this.entries.remove(record);
            this.m_77762_();
            return false;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public int restore(ServerLevel level, UUID owner, boolean all) {
      int restored = 0;
      Iterator<TemporaryObstructions.Entry> iterator = this.entries.iterator();

      while (iterator.hasNext()) {
         TemporaryObstructions.Entry entry = iterator.next();
         if ((owner == null || owner.equals(entry.owner)) && (all || entry.expires <= level.m_46467_()) && level.m_46805_(entry.pos)) {
            if (level.m_8055_(entry.pos).m_60713_((Block)ModAnomalies.RESIDUE.get())) {
               level.m_46597_(entry.pos, Blocks.f_50016_.m_49966_());
               restored++;
            }

            iterator.remove();
            this.m_77762_();
         }
      }

      return restored;
   }

   public int pending() {
      return this.entries.size();
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level && level.m_46467_() % 20L == 0L) {
         get(level).restore(level, null, false);
      }
   }

   @SubscribeEvent
   public static void stop(ServerStoppingEvent event) {
      for (ServerLevel level : event.getServer().m_129785_()) {
         get(level).restore(level, null, true);
      }
   }

   private record Entry(BlockPos pos, long expires, UUID owner) {
   }
}
