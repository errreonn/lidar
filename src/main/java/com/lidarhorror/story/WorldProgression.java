/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.MobSpawnType
 *  net.minecraft.world.entity.ai.memory.MemoryModuleType
 *  net.minecraft.world.entity.monster.Blaze
 *  net.minecraft.world.entity.monster.Enemy
 *  net.minecraft.world.entity.monster.piglin.Piglin
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.levelgen.Heightmap$Types
 *  net.minecraft.world.level.levelgen.structure.BuiltinStructures
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$PlayerTickEvent
 *  net.minecraftforge.event.entity.EntityJoinLevelEvent
 *  net.minecraftforge.event.entity.living.LivingAttackEvent
 *  net.minecraftforge.event.entity.living.LivingChangeTargetEvent
 *  net.minecraftforge.event.entity.living.LivingChangeTargetEvent$LivingTargetType
 *  net.minecraftforge.event.entity.living.LivingEvent$LivingTickEvent
 *  net.minecraftforge.event.entity.living.MobSpawnEvent$FinalizeSpawn
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 *  net.minecraftforge.registries.ForgeRegistries
 */
package com.lidarhorror.story;

import com.lidarhorror.Edition;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.StoryStateMessage;
import com.lidarhorror.story.CampaignData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="lidar")
public class WorldProgression {
    private static final String EXCEPTION = "lidar.progressionException";

    public static int day(ServerLevel level) {
        return CampaignData.get(level.getServer()).day(level.getServer());
    }

    public static boolean ownMob(Mob mob) {
        return ForgeRegistries.ENTITY_TYPES.getKey((Object)mob.getType()).validPathChar().equals("lidar");
    }

    public static boolean exempt(Mob mob) {
        return (mob instanceof Blaze || mob instanceof Piglin) && mob.getPersistentData().getBoolean(EXCEPTION);
    }

    private static void markStructurePiglin(Mob mob, ServerLevel level) {
        if (mob instanceof Piglin && level.dimension() == Level.NETHER && level.lambda$new$0().lambda$getStructureWithPieceAt$0(mob.blockPosition(), BuiltinStructures.BASTION_REMNANT).isValid()) {
            mob.getPersistentData().lambda$static$0(EXCEPTION, true);
        }
    }

    public static boolean disallowed(Mob mob, int day, boolean spawning) {
        ServerLevel level;
        Level level2;
        if (!Edition.ENTITY || WorldProgression.ownMob(mob)) {
            return false;
        }
        if (day >= 7) {
            return !WorldProgression.exempt(mob);
        }
        if (day >= 5 && !(mob instanceof Enemy)) {
            return true;
        }
        if (day >= 3 && spawning && mob instanceof Enemy && (level2 = mob.level()) instanceof ServerLevel && (level = (ServerLevel)level2).dimension() == Level.OVERWORLD) {
            return level.canSeeSky(mob.blockPosition()) || mob.getY() >= (double)(level.holderLookup(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mob.getBlockX(), mob.getBlockZ()) - 8);
        }
        return false;
    }

    @SubscribeEvent
    public static void finalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Level level = event.getEntity().level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        Mob mob = event.getEntity();
        if (mob instanceof Blaze && event.getSpawnType() == MobSpawnType.SPAWNER) {
            mob.getPersistentData().lambda$static$0(EXCEPTION, true);
        }
        if (mob instanceof Piglin && event.getSpawnType() == MobSpawnType.STRUCTURE) {
            mob.getPersistentData().lambda$static$0(EXCEPTION, true);
        }
        if (WorldProgression.disallowed(mob, WorldProgression.day(level2), true)) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        ServerLevel level;
        Level level2;
        block5: {
            block4: {
                level2 = event.getLevel();
                if (!(level2 instanceof ServerLevel)) break block4;
                level = (ServerLevel)level2;
                level2 = event.getEntity();
                if (level2 instanceof Mob) break block5;
            }
            return;
        }
        Mob mob = (Mob)level2;
        WorldProgression.markStructurePiglin(mob, level);
        if (WorldProgression.disallowed(mob, WorldProgression.day(level), !event.loadedFromDisk())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void livingTick(LivingEvent.LivingTickEvent event) {
        ServerLevel level;
        Mob mob;
        block8: {
            block7: {
                LivingEntity livingEntity;
                if (!Edition.ENTITY || !((livingEntity = event.getEntity()) instanceof Mob) || !((livingEntity = (mob = (Mob)livingEntity).level()) instanceof ServerLevel)) break block7;
                level = (ServerLevel)livingEntity;
                if (mob.tickCount % 20 == 0) break block8;
            }
            return;
        }
        int day = WorldProgression.day(level);
        if (WorldProgression.disallowed(mob, day, false)) {
            mob.discard();
            return;
        }
        if (day >= 7 && WorldProgression.exempt(mob)) {
            mob.lambda$startRiding$3(true);
            mob.setTarget(null);
            mob.setAggressive(false);
            if (mob instanceof Blaze) {
                mob.setNoAi(true);
            }
            if (mob instanceof Piglin) {
                Piglin piglin = (Piglin)mob;
                piglin.setImmuneToZombification(true);
                piglin.getBrain().stopAll(MemoryModuleType.ATTACK_TARGET);
                piglin.getBrain().stopAll(MemoryModuleType.ANGRY_AT);
            }
        }
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        ServerLevel level;
        Mob mob;
        LivingEntity livingEntity;
        if (Edition.ENTITY && (livingEntity = event.getEntity()) instanceof Mob && (livingEntity = (mob = (Mob)livingEntity).level()) instanceof ServerLevel && WorldProgression.day(level = (ServerLevel)livingEntity) >= 7 && WorldProgression.exempt(mob)) {
            if (event.getTargetType() == LivingChangeTargetEvent.LivingTargetType.BEHAVIOR_TARGET) {
                event.setCanceled(true);
            } else {
                event.setNewTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void attack(LivingAttackEvent event) {
        ServerLevel level;
        Mob mob;
        Entity entity;
        if (Edition.ENTITY && (entity = event.getSource().getEntity()) instanceof Mob && (entity = (mob = (Mob)entity).level()) instanceof ServerLevel && WorldProgression.day(level = (ServerLevel)entity) >= 7 && WorldProgression.exempt(mob)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        Player player;
        if (Edition.ENTITY && event.phase == TickEvent.Phase.END && (player = event.player) instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            if (player2.tickCount % 100 == 0) {
                WorldProgression.sync(player2);
            }
        }
    }

    public static void sync(ServerPlayer player) {
        if (!Edition.ENTITY) {
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        HorrorNetwork.sendStory(player, new StoryStateMessage(data.day(player.server), story.won, story.fighting ? story.source : 0, EntityDirector.session((ServerPlayer)player).pacing.joined() || story.fighting));
    }
}

