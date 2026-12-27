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
      return CampaignData.get(level.m_7654_()).day(level.m_7654_());
   }

   public static boolean ownMob(Mob mob) {
      return ForgeRegistries.ENTITY_TYPES.getKey(mob.m_6095_()).m_135827_().equals("lidar");
   }

   public static boolean exempt(Mob mob) {
      return (mob instanceof Blaze || mob instanceof Piglin) && mob.getPersistentData().m_128471_("lidar.progressionException");
   }

   private static void markStructurePiglin(Mob mob, ServerLevel level) {
      if (mob instanceof Piglin && level.m_46472_() == Level.f_46429_ && level.m_215010_().m_220488_(mob.m_20183_(), BuiltinStructures.f_209863_).m_73603_()) {
         mob.getPersistentData().m_128379_("lidar.progressionException", true);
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
         return day >= 3 && spawning && mob instanceof Enemy && mob.m_9236_() instanceof ServerLevel level && level.m_46472_() == Level.f_46428_
            ? level.m_45527_(mob.m_20183_()) || mob.m_20186_() >= level.m_6924_(Types.MOTION_BLOCKING_NO_LEAVES, mob.m_146903_(), mob.m_146907_()) - 8
            : false;
      }
   }

   @SubscribeEvent
   public static void finalizeSpawn(FinalizeSpawn event) {
      if (event.getEntity().m_9236_() instanceof ServerLevel level) {
         Mob mob = event.getEntity();
         if (mob instanceof Blaze && event.getSpawnType() == MobSpawnType.SPAWNER) {
            mob.getPersistentData().m_128379_("lidar.progressionException", true);
         }

         if (mob instanceof Piglin && event.getSpawnType() == MobSpawnType.STRUCTURE) {
            mob.getPersistentData().m_128379_("lidar.progressionException", true);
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
      if (Edition.ENTITY && event.getEntity() instanceof Mob mob && mob.m_9236_() instanceof ServerLevel level && mob.f_19797_ % 20 == 0) {
         int day = day(level);
         if (disallowed(mob, day, false)) {
            mob.m_146870_();
         } else {
            if (day >= 7 && exempt(mob)) {
               mob.m_20225_(true);
               mob.m_6710_(null);
               mob.m_21561_(false);
               if (mob instanceof Blaze) {
                  mob.m_21557_(true);
               }

               if (mob instanceof Piglin piglin) {
                  piglin.m_34670_(true);
                  piglin.m_6274_().m_21936_(MemoryModuleType.f_26372_);
                  piglin.m_6274_().m_21936_(MemoryModuleType.f_26334_);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void target(LivingChangeTargetEvent event) {
      if (Edition.ENTITY && event.getEntity() instanceof Mob mob && mob.m_9236_() instanceof ServerLevel level && day(level) >= 7 && exempt(mob)) {
         if (event.getTargetType() == LivingTargetType.BEHAVIOR_TARGET) {
            event.setCanceled(true);
         } else {
            event.setNewTarget(null);
         }
      }
   }

   @SubscribeEvent
   public static void attack(LivingAttackEvent event) {
      if (Edition.ENTITY && event.getSource().m_7639_() instanceof Mob mob && mob.m_9236_() instanceof ServerLevel level && day(level) >= 7 && exempt(mob)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void playerTick(PlayerTickEvent event) {
      if (Edition.ENTITY && event.phase == Phase.END && event.player instanceof ServerPlayer player && player.f_19797_ % 100 == 0) {
         sync(player);
      }
   }

   public static void sync(ServerPlayer player) {
      if (Edition.ENTITY) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         HorrorNetwork.sendStory(
            player,
            new StoryStateMessage(
               data.day(player.f_8924_), story.won, story.fighting ? story.source : 0, EntityDirector.session(player).pacing.joined() || story.fighting
            )
         );
      }
   }
}
