package com.lidarhorror.story;

import com.lidarhorror.Edition;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.StoryStateMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent.LivingTargetType;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "lidar"
)
public class WorldProgression {
   private static final String EXCEPTION = "lidar.progressionException";

   public static int day(ServerLevel level) {
      return CampaignData.get(level.getServer()).day(level.getServer());
   }

   public static boolean ownMob(Mob mob) {
      return ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()).getNamespace().equals("lidar");
   }

   public static boolean exempt(Mob mob) {
      return (mob instanceof Blaze || mob instanceof Piglin) && mob.getPersistentData().getBoolean("lidar.progressionException");
   }

   private static void markStructurePiglin(Mob mob, ServerLevel level) {
      if (mob instanceof Piglin && level.dimension() == Level.NETHER && level.structureManager().getStructureWithPieceAt(mob.blockPosition(), BuiltinStructures.BASTION_REMNANT).isValid()) {
         mob.getPersistentData().putBoolean("lidar.progressionException", true);
      }
   }

   public static boolean disallowed(Mob mob, int day, boolean spawning) {
      if (!Edition.ENTITY || ownMob(mob)) {
         return false;
      } else if (day >= 7) {
         return !exempt(mob);
      } else if (day >= 5 && !(mob instanceof Enemy)) {
         return true;
      } else {
         return day >= 3 && spawning && mob instanceof Enemy && mob.level() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD
            ? level.canSeeSky(mob.blockPosition()) || mob.getY() >= level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, mob.getBlockX(), mob.getBlockZ()) - 8
            : false;
      }
   }

   @SubscribeEvent
   public static void finalizeSpawn(FinalizeSpawn event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         Mob mob = event.getEntity();
         if (mob instanceof Blaze && event.getSpawnType() == MobSpawnType.SPAWNER) {
            mob.getPersistentData().putBoolean("lidar.progressionException", true);
         }

         if (mob instanceof Piglin && event.getSpawnType() == MobSpawnType.STRUCTURE) {
            mob.getPersistentData().putBoolean("lidar.progressionException", true);
         }

         if (disallowed(mob, day(level), true)) {
            event.setSpawnCancelled(true);
         }
      }
   }

   @SubscribeEvent
   public static void join(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob mob) {
         markStructurePiglin(mob, level);
         if (disallowed(mob, day(level), !event.loadedFromDisk())) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void livingTick(LivingTickEvent event) {
      if (Edition.ENTITY && event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && mob.tickCount % 20 == 0) {
         int day = day(level);
         if (disallowed(mob, day, false)) {
            mob.discard();
         } else {
            if (day >= 7 && exempt(mob)) {
               mob.setSilent(true);
               mob.setTarget(null);
               mob.setAggressive(false);
               if (mob instanceof Blaze) {
                  mob.setNoAi(true);
               }

               if (mob instanceof Piglin piglin) {
                  piglin.setImmuneToZombification(true);
                  piglin.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                  piglin.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void target(LivingChangeTargetEvent event) {
      if (Edition.ENTITY && event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && day(level) >= 7 && exempt(mob)) {
         if (event.getTargetType() == LivingTargetType.BEHAVIOR_TARGET) {
            event.setCanceled(true);
         } else {
            event.setNewTarget(null);
         }
      }
   }

   @SubscribeEvent
   public static void attack(LivingAttackEvent event) {
      if (Edition.ENTITY && event.getSource().getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && day(level) >= 7 && exempt(mob)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void playerTick(PlayerTickEvent event) {
      if (Edition.ENTITY && event.phase == Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 100 == 0) {
         sync(player);
      }
   }

   public static void sync(ServerPlayer player) {
      if (Edition.ENTITY) {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         HorrorNetwork.sendStory(
            player,
            new StoryStateMessage(
               data.day(player.server), story.won, story.fighting ? story.source : 0, EntityDirector.session(player).pacing.joined() || story.fighting
            )
         );
      }
   }
}
