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
      return (TemporaryObstructions)level.getDataStorage().computeIfAbsent(TemporaryObstructions::load, TemporaryObstructions::new, "lidar_obstructions");
   }

   public static TemporaryObstructions load(CompoundTag tag) {
      TemporaryObstructions journal = new TemporaryObstructions();

      for (Tag raw : tag.getList("Changes", 10)) {
         CompoundTag item = (CompoundTag)raw;
         if (item.hasUUID("Owner")) {
            journal.entries.add(new TemporaryObstructions.Entry(BlockPos.of(item.getLong("Pos")), item.getLong("Until"), item.getUUID("Owner")));
         }
      }

      return journal;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (TemporaryObstructions.Entry entry : this.entries) {
         CompoundTag item = new CompoundTag();
         item.putLong("Pos", entry.pos.asLong());
         item.putLong("Until", entry.expires);
         item.putUUID("Owner", entry.owner);
         list.add(item);
      }

      tag.put("Changes", list);
      return tag;
   }

   public boolean place(ServerPlayer player, BlockPos pos, int ticks) {
      ServerLevel level = player.serverLevel();
      if ((Boolean)HorrorConfig.WORLD_INTERFERENCE.get()
         && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
         && this.entries.size() < 64
         && level.hasChunkAt(pos)
         && level.getBlockState(pos).isAir()
         && level.getFluidState(pos).isEmpty()
         && level.mayInteract(player, pos)
         && level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(0.15)).isEmpty()) {
         BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
         TemporaryObstructions.Entry record = new TemporaryObstructions.Entry(
            pos.immutable(), level.getGameTime() + Math.max(20, Math.min(200, ticks)), player.getUUID()
         );
         this.entries.add(record);
         this.setDirty();
         level.getDataStorage().save();
         level.setBlockAndUpdate(pos, ((Block)ModAnomalies.RESIDUE.get()).defaultBlockState());
         if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
            if (level.getBlockState(pos).is((Block)ModAnomalies.RESIDUE.get())) {
               level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }

            this.entries.remove(record);
            this.setDirty();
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
         if ((owner == null || owner.equals(entry.owner)) && (all || entry.expires <= level.getGameTime()) && level.hasChunkAt(entry.pos)) {
            if (level.getBlockState(entry.pos).is((Block)ModAnomalies.RESIDUE.get())) {
               level.setBlockAndUpdate(entry.pos, Blocks.AIR.defaultBlockState());
               restored++;
            }

            iterator.remove();
            this.setDirty();
         }
      }

      return restored;
   }

   public int pending() {
      return this.entries.size();
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level && level.getGameTime() % 20L == 0L) {
         get(level).restore(level, null, false);
      }
   }

   @SubscribeEvent
   public static void stop(ServerStoppingEvent event) {
      for (ServerLevel level : event.getServer().getAllLevels()) {
         get(level).restore(level, null, true);
      }
   }

   private record Entry(BlockPos pos, long expires, UUID owner) {
   }
}
