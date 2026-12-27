package com.lidarhorror.story;

import com.lidarhorror.Edition;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.EventSounds;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.ModAnomalies;
import com.lidarhorror.horror.TemporaryObstructions;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.ScanReport;
import com.lidarhorror.sound.PresenceCue;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.LevelEvent.Load;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class EndArena {
   private static final Set<UUID> TRANSFERRING = new HashSet<>();
   private static final Set<UUID> PENDING = new HashSet<>();
   private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

   @SubscribeEvent
   public static void load(Load event) {
      if (Edition.ENTITY && event.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) {
         level.setDragonFight(null);
      }
   }

   @SubscribeEvent
   public static void dragon(EntityJoinLevelEvent event) {
      if (Edition.ENTITY && event.getLevel().dimension() == Level.END && event.getEntity() instanceof EnderDragon) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void travel(EntityTravelToDimensionEvent event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player && event.getDimension() == Level.END && !TRANSFERRING.contains(player.getUUID())) {
            event.setCanceled(true);
            if (PENDING.add(player.getUUID())) {
               player.server.execute(() -> {
                  try {
                     enter(player);
                  } finally {
                     PENDING.remove(player.getUUID());
                  }
               });
            }
         }
      }
   }

   public static void enter(ServerPlayer player) {
      CampaignData data = CampaignData.get(player.server);
      CampaignData.Journey story = data.player(player.getUUID());
      int slot = data.reserve(player.getUUID());
      ServerLevel end = player.server.getLevel(Level.END);
      if (end != null) {
         end.setDragonFight(null);
         EntityDirector.clear(player);
         ArenaGeometry.build(end, slot);
         ArenaGeometry.resetFocus(end, slot, story.wards, story.won);
         Vec3 at = ArenaGeometry.arrival(slot);
         direct(player, end, at, 0.0F, 0.0F);
         story.inChamber = false;
         story.deathPending = false;
         story.fallStarted = -1L;
         data.setDirty();
         if (story.fighting && !story.won) {
            startBoss(player);
         }

         WorldProgression.sync(player);
      }
   }

   public static void direct(ServerPlayer player, ServerLevel level, Vec3 at, float yaw, float pitch) {
      TRANSFERRING.add(player.getUUID());

      try {
         player.teleportTo(level, at.x, at.y, at.z, yaw, pitch);
         player.setDeltaMovement(Vec3.ZERO);
         player.fallDistance = 0.0F;
      } finally {
         TRANSFERRING.remove(player.getUUID());
      }
   }

   public static boolean activate(ServerPlayer player, BlockPos pos) {
      if (player.level().dimension() != Level.END) {
         return false;
      } else {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         if (story.arena >= 0 && !story.won && !story.fighting && !story.inChamber && ArenaGeometry.center(story.arena).equals(pos)) {
            player.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            story.health = 3000.0F;
            story.wards = story.gate = 0;
            story.fighting = true;
            data.setDirty();
            startBoss(player);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void startBoss(ServerPlayer player) {
      CampaignData data = CampaignData.get(player.server);
      CampaignData.Journey story = data.player(player.getUUID());
      if (story.boss == null || !(player.serverLevel().getEntity(story.boss) instanceof PresenceBossEntity)) {
         PresenceBossEntity boss = (PresenceBossEntity)((EntityType)ModAnomalies.BOSS.get()).create(player.serverLevel());
         if (boss != null) {
            BlockPos c = ArenaGeometry.center(story.arena);
            boss.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 6.5, 180.0F, 0.0F);
            boss.owner = player.getUUID();
            player.level().setBlockAndUpdate(c, Blocks.AIR.defaultBlockState());
            story.source = EntityDirector.nextSource();
            boss.ringSource = EntityDirector.nextSource();
            boss.beaconSource = EntityDirector.nextSource();
            boss.beamSource = EntityDirector.nextSource();
            boss.decoyA = EntityDirector.nextSource();
            boss.decoyB = EntityDirector.nextSource();
            boss.voiceSource = EntityDirector.nextSource();
            story.boss = boss.getUUID();
            player.serverLevel().addFreshEntity(boss);
            boss.setHealth(story.health);
            ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossBarColor.RED, BossBarOverlay.PROGRESS);
            bar.setProgress(story.health / 3000.0F);
            bar.addPlayer(player);
            BARS.put(player.getUUID(), bar);
            cue(player, PresenceCue.ALERT, boss.position(), 0.8F);
            WorldProgression.sync(player);
            data.setDirty();
            updateWards(player, story);
         }
      }
   }

   public static void scan(ServerPlayer player, ScanReport report) {
      if (player.level().dimension() == Level.END && report.mode() != 0 && report.hits() != 0 && player.isAlive() && !player.isSpectator()) {
         if (ScannerItem.carriedBy(player)) {
            CampaignData data = CampaignData.get(player.server);
            CampaignData.Journey story = data.player(player.getUUID());
            if (story.fighting
               && report.seenId() == story.source
               && story.boss != null
               && player.serverLevel().getEntity(story.boss) instanceof PresenceBossEntity boss) {
               long now = player.level().getGameTime();
               if (now - boss.lastScan >= 8L && !(player.distanceToSqr(boss) > 729.0)) {
                  boolean visible = false;

                  for (double y : new double[]{0.8, 2.4, 4.1}) {
                     if (AnomalyPlacement.clearRay(player, boss.position().add(0.0, y, 0.0))) {
                        visible = true;
                     }
                  }

                  if (visible) {
                     boss.lastScan = now;
                     BossPhases phases = phases(player, story);
                     boolean before = phases.locked();
                     float intensity = (float)Math.min(2.0, 2.0 * Math.sqrt(Math.min(4096, report.hits()) / 500.0));
                     phases.scan((report.mode() == 3 ? 6 : 2) * intensity);
                     savePhases(story, phases);
                     boss.setHealth(Math.max(0.01F, story.health));
                     data.setDirty();
                     ServerBossEvent bar = BARS.get(player.getUUID());
                     if (bar != null) {
                        bar.setProgress(story.health / 3000.0F);
                     }

                     if (!before && phases.locked()) {
                        updateWards(player, story);
                        cue(player, PresenceCue.WARNING, Vec3.atCenterOf(ArenaGeometry.ward(story.arena, phases.activeWard())), 0.9F);
                     }

                     if (phases.defeated()) {
                        victory(player, boss);
                     }
                  }
               }
            }
         }
      }
   }

   private static BossPhases phases(ServerPlayer player, CampaignData.Journey story) {
      return new BossPhases(player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits(), story.health, story.wards);
   }

   private static void savePhases(CampaignData.Journey story, BossPhases p) {
      story.health = p.health();
      story.wards = p.broken();
      story.gate = p.phase();
   }

   public static boolean breakWard(ServerPlayer player, BlockPos pos) {
      if (player.level().dimension() != Level.END) {
         return false;
      } else {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         if (story.fighting && story.arena >= 0) {
            BossPhases phases = phases(player, story);
            int ward = -1;

            for (int i = 0; i < 4; i++) {
               if (ArenaGeometry.ward(story.arena, i).equals(pos)) {
                  ward = i;
               }
            }

            if (!phases.breakWard(ward)) {
               return false;
            } else {
               savePhases(story, phases);
               player.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
               data.setDirty();
               updateWards(player, story);
               cue(player, PresenceCue.NODE_BREAK, Vec3.atCenterOf(pos), 1.0F);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static void updateWards(ServerPlayer player, CampaignData.Journey story) {
      int active = phases(player, story).activeWard();

      for (int i = 0; i < 4; i++) {
         BlockPos pos = ArenaGeometry.ward(story.arena, i);
         player.level()
            .setBlockAndUpdate(
               pos,
               (story.wards & 1 << i) != 0
                  ? Blocks.AIR.defaultBlockState()
                  : (BlockState)((GhostBlock)ModGhostBlocks.EYE.get()).defaultBlockState().setValue(GhostBlock.ACTIVE, i == active)
            );
      }
   }

   @SubscribeEvent
   public static void use(RightClickBlock event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Level.END) {
            Block block = player.level().getBlockState(event.getPos()).getBlock();
            if (block == ModGhostBlocks.CORE.get() || block == ModGhostBlocks.EYE.get()) {
               boolean done = block == ModGhostBlocks.CORE.get() ? activate(player, event.getPos()) : breakWard(player, event.getPos());
               event.setCancellationResult(done ? InteractionResult.SUCCESS : InteractionResult.FAIL);
               event.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void breakBlock(BreakEvent event) {
      if (Edition.ENTITY) {
         if (event.getLevel() instanceof ServerLevel level
            && level.dimension() == Level.END
            && event.getState().is((Block)ModGhostBlocks.EYE.get())
            && event.getPlayer() instanceof ServerPlayer player) {
            event.setCanceled(true);
            breakWard(player, event.getPos());
         }
      }
   }

   public static void fightTick(PresenceBossEntity boss) {
      ServerLevel level = (ServerLevel)boss.level();
      ServerPlayer player = boss.owner == null ? null : level.getServer().getPlayerList().getPlayer(boss.owner);
      if (player != null && player.level() == level && player.isAlive()) {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         if (story.fighting && !story.won) {
            BossPhases phases = phases(player, story);
            BossCombat.tick(boss, player, phases.phase());
            if (boss.tickCount % 3 == 0) {
               HorrorNetwork.send(
                  player,
                  HorrorMessage.manifestation(
                     new Manifestation(
                        story.source,
                        boss.combatPose,
                        boss.getX(),
                        boss.getY(),
                        boss.getZ(),
                        AnomalyPlacement.facingYaw(boss.position(), player.position()),
                        4.65F,
                        18,
                        player.getUUID().getLeastSignificantBits(),
                        1.0F
                     )
                  )
               );
            }

            if (boss.tickCount % 3 == 0) {
               EventSounds.move(player, boss.voiceSource, boss.position().add(0.0, 2.0, 0.0), 1.0F);
            }

            int ward = phases.activeWard();
            if (boss.tickCount % 12 == 0 && ward >= 0) {
               BlockPos at = ArenaGeometry.ward(story.arena, ward);
               HorrorNetwork.send(
                  player,
                  HorrorMessage.manifestation(
                     new Manifestation(
                        boss.beaconSource, ManifestationForm.BEACON, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0.0F, 5.0F, 20, ward, 1.0F
                     )
                  )
               );
            }

            if (ward < 0 && boss.tickCount % 20 == 0) {
               remove(player, boss.beaconSource);
            }

            if (player.getY() < 55.0 && !player.isCreative() && !player.isSpectator()) {
               player.hurt(level.damageSources().fellOutOfWorld(), 1000.0F);
            }
         } else {
            removeBar(boss.owner);
            boss.discard();
         }
      } else {
         if (player != null) {
            remove(player, boss.voiceSource);
         }

         removeBar(boss.owner);
         boss.discard();
      }
   }

   private static void victory(ServerPlayer player, PresenceBossEntity boss) {
      CampaignData data = CampaignData.get(player.server);
      CampaignData.Journey story = data.player(player.getUUID());
      story.won = true;
      story.fighting = false;
      story.health = 0.0F;
      story.boss = null;
      remove(player, story.source);
      remove(player, boss.ringSource);
      remove(player, boss.beaconSource);
      remove(player, boss.beamSource);
      remove(player, boss.decoyA);
      remove(player, boss.decoyB);
      remove(player, boss.voiceSource);
      boss.discard();
      removeBar(player.getUUID());
      TemporaryObstructions.get(player.serverLevel()).restore(player.serverLevel(), player.getUUID(), true);
      ArenaGeometry.resetFocus(player.serverLevel(), story.arena, 15, true);
      data.setDirty();
      player.server.overworld().getDataStorage().save();
      WorldProgression.sync(player);
      player.sendSystemMessage(Component.translatable("multiplayer.player.left", new Object[]{Component.literal("Entity")}).withStyle(ChatFormatting.YELLOW));
   }

   @SubscribeEvent
   public static void death(LivingDeathEvent event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Level.END) {
            CampaignData data = CampaignData.get(player.server);
            CampaignData.Journey story = data.player(player.getUUID());
            if (story.fighting) {
               story.deathPending = true;
               story.fighting = false;
               story.health = 3000.0F;
               story.wards = story.gate = 0;
               story.fallStarted = -1L;
               if (story.boss != null && player.serverLevel().getEntity(story.boss) != null) {
                  player.serverLevel().getEntity(story.boss).discard();
               }

               story.boss = null;
               removeBar(player.getUUID());
               data.setDirty();
            }
         }
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player) {
            CampaignData data = CampaignData.get(player.server);
            CampaignData.Journey story = data.player(player.getUUID());
            if (story.deathPending) {
               ServerLevel level = player.server.getLevel(Level.END);
               if (level != null) {
                  story.deathPending = false;
                  story.inChamber = true;
                  story.fallStarted = -1L;
                  ArenaGeometry.chamber(level, story.arena, true);
                  BlockPos c = ArenaGeometry.chamber(story.arena);
                  direct(player, level, new Vec3(c.getX() + 0.5, c.getY() - 2, c.getZ() + 0.5), 0.0F, 0.0F);
                  data.setDirty();
                  WorldProgression.sync(player);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void protection(LivingAttackEvent event) {
      if (Edition.ENTITY && event.getEntity() instanceof ServerPlayer player) {
         CampaignData.Journey story = CampaignData.get(player.server).player(player.getUUID());
         if (story.inChamber) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void tickPlayer(PlayerTickEvent event) {
      if (Edition.ENTITY && event.phase == Phase.END && event.player instanceof ServerPlayer player) {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         if (story.inChamber) {
            BlockPos c = ArenaGeometry.chamber(story.arena);
            long now = player.level().getGameTime();
            if (story.fallStarted < 0L && (player.getY() < c.getY() - 5.5 || player.position().distanceToSqr(Vec3.atCenterOf(c)) > 576.0)) {
               story.fallStarted = now;
               cue(player, PresenceCue.ARRIVAL_DROP, player.position(), 1.0F);
               data.setDirty();
            }

            if (story.fallStarted >= 0L && now - story.fallStarted >= 200L) {
               story.inChamber = false;
               story.fallStarted = -1L;
               returnHome(player);
               data.setDirty();
            }
         } else if (player.level().dimension() == Level.END && story.fighting && player.isAlive() && player.tickCount % 20 == 0) {
            startBoss(player);
         }
      }
   }

   public static void returnHome(ServerPlayer player) {
      ServerLevel level = player.server.getLevel(player.getRespawnDimension());
      if (level == null) {
         level = player.server.overworld();
      }

      Vec3 at = null;
      BlockPos bed = player.getRespawnPosition();
      if (bed != null) {
         at = (Vec3)Player.findRespawnPositionAndUseSpawnBlock(level, bed, player.getRespawnAngle(), player.isRespawnForced(), true).orElse(null);
      }

      if (at == null) {
         level = player.server.overworld();
         BlockPos pos = level.getSharedSpawnPos();
         at = Vec3.atBottomCenterOf(pos);
      }

      direct(player, level, at, player.getRespawnAngle(), 0.0F);
      player.setHealth(player.getMaxHealth());
      player.clearFire();
      WorldProgression.sync(player);
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      removeBar(event.getEntity().getUUID());
   }

   private static void removeBar(UUID owner) {
      ServerBossEvent bar = BARS.remove(owner);
      if (bar != null) {
         bar.removeAllPlayers();
      }
   }

   private static void remove(ServerPlayer player, int source) {
      if (source > 0) {
         HorrorNetwork.send(player, new HorrorMessage(1, source, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
      }
   }

   public static void cue(ServerPlayer player, PresenceCue cue, Vec3 at, float strength) {
      HorrorNetwork.send(
         player,
         new HorrorMessage(
            4,
            Math.max(1, CampaignData.get(player.server).player(player.getUUID()).source),
            cue.code(),
            at.x,
            at.y,
            at.z,
            0.0F,
            1.0F,
            0,
            player.level().getGameTime(),
            strength
         )
      );
   }
}
