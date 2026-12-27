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
      if (Edition.ENTITY && event.getLevel() instanceof ServerLevel level && level.m_46472_() == Level.f_46430_) {
         level.m_287200_(null);
      }
   }

   @SubscribeEvent
   public static void dragon(EntityJoinLevelEvent event) {
      if (Edition.ENTITY && event.getLevel().m_46472_() == Level.f_46430_ && event.getEntity() instanceof EnderDragon) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void travel(EntityTravelToDimensionEvent event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player && event.getDimension() == Level.f_46430_ && !TRANSFERRING.contains(player.m_20148_())) {
            event.setCanceled(true);
            if (PENDING.add(player.m_20148_())) {
               player.f_8924_.execute(() -> {
                  try {
                     enter(player);
                  } finally {
                     PENDING.remove(player.m_20148_());
                  }
               });
            }
         }
      }
   }

   public static void enter(ServerPlayer player) {
      CampaignData data = CampaignData.get(player.f_8924_);
      CampaignData.Journey story = data.player(player.m_20148_());
      int slot = data.reserve(player.m_20148_());
      ServerLevel end = player.f_8924_.m_129880_(Level.f_46430_);
      if (end != null) {
         end.m_287200_(null);
         EntityDirector.clear(player);
         ArenaGeometry.build(end, slot);
         ArenaGeometry.resetFocus(end, slot, story.wards, story.won);
         Vec3 at = ArenaGeometry.arrival(slot);
         direct(player, end, at, 0.0F, 0.0F);
         story.inChamber = false;
         story.deathPending = false;
         story.fallStarted = -1L;
         data.m_77762_();
         if (story.fighting && !story.won) {
            startBoss(player);
         }

         WorldProgression.sync(player);
      }
   }

   public static void direct(ServerPlayer player, ServerLevel level, Vec3 at, float yaw, float pitch) {
      TRANSFERRING.add(player.m_20148_());

      try {
         player.m_8999_(level, at.f_82479_, at.f_82480_, at.f_82481_, yaw, pitch);
         player.m_20256_(Vec3.f_82478_);
         player.f_19789_ = 0.0F;
      } finally {
         TRANSFERRING.remove(player.m_20148_());
      }
   }

   public static boolean activate(ServerPlayer player, BlockPos pos) {
      if (player.m_9236_().m_46472_() != Level.f_46430_) {
         return false;
      } else {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         if (story.arena >= 0 && !story.won && !story.fighting && !story.inChamber && ArenaGeometry.center(story.arena).equals(pos)) {
            player.m_9236_().m_46597_(pos, Blocks.f_50016_.m_49966_());
            story.health = 3000.0F;
            story.wards = story.gate = 0;
            story.fighting = true;
            data.m_77762_();
            startBoss(player);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void startBoss(ServerPlayer player) {
      CampaignData data = CampaignData.get(player.f_8924_);
      CampaignData.Journey story = data.player(player.m_20148_());
      if (story.boss == null || !(player.m_284548_().m_8791_(story.boss) instanceof PresenceBossEntity)) {
         PresenceBossEntity boss = (PresenceBossEntity)((EntityType)ModAnomalies.BOSS.get()).m_20615_(player.m_284548_());
         if (boss != null) {
            BlockPos c = ArenaGeometry.center(story.arena);
            boss.m_7678_(c.m_123341_() + 0.5, c.m_123342_(), c.m_123343_() + 6.5, 180.0F, 0.0F);
            boss.owner = player.m_20148_();
            player.m_9236_().m_46597_(c, Blocks.f_50016_.m_49966_());
            story.source = EntityDirector.nextSource();
            boss.ringSource = EntityDirector.nextSource();
            boss.beaconSource = EntityDirector.nextSource();
            boss.beamSource = EntityDirector.nextSource();
            boss.decoyA = EntityDirector.nextSource();
            boss.decoyB = EntityDirector.nextSource();
            boss.voiceSource = EntityDirector.nextSource();
            story.boss = boss.m_20148_();
            player.m_284548_().m_7967_(boss);
            boss.m_21153_(story.health);
            ServerBossEvent bar = new ServerBossEvent(Component.m_237119_(), BossBarColor.RED, BossBarOverlay.PROGRESS);
            bar.m_142711_(story.health / 3000.0F);
            bar.m_6543_(player);
            BARS.put(player.m_20148_(), bar);
            cue(player, PresenceCue.ALERT, boss.m_20182_(), 0.8F);
            WorldProgression.sync(player);
            data.m_77762_();
            updateWards(player, story);
         }
      }
   }

   public static void scan(ServerPlayer player, ScanReport report) {
      if (player.m_9236_().m_46472_() == Level.f_46430_ && report.mode() != 0 && report.hits() != 0 && player.m_6084_() && !player.m_5833_()) {
         if (ScannerItem.carriedBy(player)) {
            CampaignData data = CampaignData.get(player.f_8924_);
            CampaignData.Journey story = data.player(player.m_20148_());
            if (story.fighting
               && report.seenId() == story.source
               && story.boss != null
               && player.m_284548_().m_8791_(story.boss) instanceof PresenceBossEntity boss) {
               long now = player.m_9236_().m_46467_();
               if (now - boss.lastScan >= 8L && !(player.m_20280_(boss) > 729.0)) {
                  boolean visible = false;

                  for (double y : new double[]{0.8, 2.4, 4.1}) {
                     if (AnomalyPlacement.clearRay(player, boss.m_20182_().m_82520_(0.0, y, 0.0))) {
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
                     boss.m_21153_(Math.max(0.01F, story.health));
                     data.m_77762_();
                     ServerBossEvent bar = BARS.get(player.m_20148_());
                     if (bar != null) {
                        bar.m_142711_(story.health / 3000.0F);
                     }

                     if (!before && phases.locked()) {
                        updateWards(player, story);
                        cue(player, PresenceCue.WARNING, Vec3.m_82512_(ArenaGeometry.ward(story.arena, phases.activeWard())), 0.9F);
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
      return new BossPhases(player.m_20148_().getMostSignificantBits() ^ player.m_20148_().getLeastSignificantBits(), story.health, story.wards);
   }

   private static void savePhases(CampaignData.Journey story, BossPhases p) {
      story.health = p.health();
      story.wards = p.broken();
      story.gate = p.phase();
   }

   public static boolean breakWard(ServerPlayer player, BlockPos pos) {
      if (player.m_9236_().m_46472_() != Level.f_46430_) {
         return false;
      } else {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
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
               player.m_9236_().m_46597_(pos, Blocks.f_50016_.m_49966_());
               data.m_77762_();
               updateWards(player, story);
               cue(player, PresenceCue.NODE_BREAK, Vec3.m_82512_(pos), 1.0F);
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
         player.m_9236_()
            .m_46597_(
               pos,
               (story.wards & 1 << i) != 0
                  ? Blocks.f_50016_.m_49966_()
                  : (BlockState)((GhostBlock)ModGhostBlocks.EYE.get()).m_49966_().m_61124_(GhostBlock.ACTIVE, i == active)
            );
      }
   }

   @SubscribeEvent
   public static void use(RightClickBlock event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player && player.m_9236_().m_46472_() == Level.f_46430_) {
            Block block = player.m_9236_().m_8055_(event.getPos()).m_60734_();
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
            && level.m_46472_() == Level.f_46430_
            && event.getState().m_60713_((Block)ModGhostBlocks.EYE.get())
            && event.getPlayer() instanceof ServerPlayer player) {
            event.setCanceled(true);
            breakWard(player, event.getPos());
         }
      }
   }

   public static void fightTick(PresenceBossEntity boss) {
      ServerLevel level = (ServerLevel)boss.m_9236_();
      ServerPlayer player = boss.owner == null ? null : level.m_7654_().m_6846_().m_11259_(boss.owner);
      if (player != null && player.m_9236_() == level && player.m_6084_()) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         if (story.fighting && !story.won) {
            BossPhases phases = phases(player, story);
            BossCombat.tick(boss, player, phases.phase());
            if (boss.f_19797_ % 3 == 0) {
               HorrorNetwork.send(
                  player,
                  HorrorMessage.manifestation(
                     new Manifestation(
                        story.source,
                        boss.combatPose,
                        boss.m_20185_(),
                        boss.m_20186_(),
                        boss.m_20189_(),
                        AnomalyPlacement.facingYaw(boss.m_20182_(), player.m_20182_()),
                        4.65F,
                        18,
                        player.m_20148_().getLeastSignificantBits(),
                        1.0F
                     )
                  )
               );
            }

            if (boss.f_19797_ % 3 == 0) {
               EventSounds.move(player, boss.voiceSource, boss.m_20182_().m_82520_(0.0, 2.0, 0.0), 1.0F);
            }

            int ward = phases.activeWard();
            if (boss.f_19797_ % 12 == 0 && ward >= 0) {
               BlockPos at = ArenaGeometry.ward(story.arena, ward);
               HorrorNetwork.send(
                  player,
                  HorrorMessage.manifestation(
                     new Manifestation(
                        boss.beaconSource, ManifestationForm.BEACON, at.m_123341_() + 0.5, at.m_123342_() + 1, at.m_123343_() + 0.5, 0.0F, 5.0F, 20, ward, 1.0F
                     )
                  )
               );
            }

            if (ward < 0 && boss.f_19797_ % 20 == 0) {
               remove(player, boss.beaconSource);
            }

            if (player.m_20186_() < 55.0 && !player.m_7500_() && !player.m_5833_()) {
               player.m_6469_(level.m_269111_().m_269341_(), 1000.0F);
            }
         } else {
            removeBar(boss.owner);
            boss.m_146870_();
         }
      } else {
         if (player != null) {
            remove(player, boss.voiceSource);
         }

         removeBar(boss.owner);
         boss.m_146870_();
      }
   }

   private static void victory(ServerPlayer player, PresenceBossEntity boss) {
      CampaignData data = CampaignData.get(player.f_8924_);
      CampaignData.Journey story = data.player(player.m_20148_());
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
      boss.m_146870_();
      removeBar(player.m_20148_());
      TemporaryObstructions.get(player.m_284548_()).restore(player.m_284548_(), player.m_20148_(), true);
      ArenaGeometry.resetFocus(player.m_284548_(), story.arena, 15, true);
      data.m_77762_();
      player.f_8924_.m_129783_().m_8895_().m_78151_();
      WorldProgression.sync(player);
      player.m_213846_(Component.m_237110_("multiplayer.player.left", new Object[]{Component.m_237113_("Entity")}).m_130940_(ChatFormatting.YELLOW));
   }

   @SubscribeEvent
   public static void death(LivingDeathEvent event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player && player.m_9236_().m_46472_() == Level.f_46430_) {
            CampaignData data = CampaignData.get(player.f_8924_);
            CampaignData.Journey story = data.player(player.m_20148_());
            if (story.fighting) {
               story.deathPending = true;
               story.fighting = false;
               story.health = 3000.0F;
               story.wards = story.gate = 0;
               story.fallStarted = -1L;
               if (story.boss != null && player.m_284548_().m_8791_(story.boss) != null) {
                  player.m_284548_().m_8791_(story.boss).m_146870_();
               }

               story.boss = null;
               removeBar(player.m_20148_());
               data.m_77762_();
            }
         }
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent event) {
      if (Edition.ENTITY) {
         if (event.getEntity() instanceof ServerPlayer player) {
            CampaignData data = CampaignData.get(player.f_8924_);
            CampaignData.Journey story = data.player(player.m_20148_());
            if (story.deathPending) {
               ServerLevel level = player.f_8924_.m_129880_(Level.f_46430_);
               if (level != null) {
                  story.deathPending = false;
                  story.inChamber = true;
                  story.fallStarted = -1L;
                  ArenaGeometry.chamber(level, story.arena, true);
                  BlockPos c = ArenaGeometry.chamber(story.arena);
                  direct(player, level, new Vec3(c.m_123341_() + 0.5, c.m_123342_() - 2, c.m_123343_() + 0.5), 0.0F, 0.0F);
                  data.m_77762_();
                  WorldProgression.sync(player);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void protection(LivingAttackEvent event) {
      if (Edition.ENTITY && event.getEntity() instanceof ServerPlayer player) {
         CampaignData.Journey story = CampaignData.get(player.f_8924_).player(player.m_20148_());
         if (story.inChamber) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void tickPlayer(PlayerTickEvent event) {
      if (Edition.ENTITY && event.phase == Phase.END && event.player instanceof ServerPlayer player) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         if (story.inChamber) {
            BlockPos c = ArenaGeometry.chamber(story.arena);
            long now = player.m_9236_().m_46467_();
            if (story.fallStarted < 0L && (player.m_20186_() < c.m_123342_() - 5.5 || player.m_20182_().m_82557_(Vec3.m_82512_(c)) > 576.0)) {
               story.fallStarted = now;
               cue(player, PresenceCue.ARRIVAL_DROP, player.m_20182_(), 1.0F);
               data.m_77762_();
            }

            if (story.fallStarted >= 0L && now - story.fallStarted >= 200L) {
               story.inChamber = false;
               story.fallStarted = -1L;
               returnHome(player);
               data.m_77762_();
            }
         } else if (player.m_9236_().m_46472_() == Level.f_46430_ && story.fighting && player.m_6084_() && player.f_19797_ % 20 == 0) {
            startBoss(player);
         }
      }
   }

   public static void returnHome(ServerPlayer player) {
      ServerLevel level = player.f_8924_.m_129880_(player.m_8963_());
      if (level == null) {
         level = player.f_8924_.m_129783_();
      }

      Vec3 at = null;
      BlockPos bed = player.m_8961_();
      if (bed != null) {
         at = (Vec3)Player.m_36130_(level, bed, player.m_8962_(), player.m_8964_(), true).orElse(null);
      }

      if (at == null) {
         level = player.f_8924_.m_129783_();
         BlockPos pos = level.m_220360_();
         at = Vec3.m_82539_(pos);
      }

      direct(player, level, at, player.m_8962_(), 0.0F);
      player.m_21153_(player.m_21233_());
      player.m_20095_();
      WorldProgression.sync(player);
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      removeBar(event.getEntity().m_20148_());
   }

   private static void removeBar(UUID owner) {
      ServerBossEvent bar = BARS.remove(owner);
      if (bar != null) {
         bar.m_7706_();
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
            Math.max(1, CampaignData.get(player.f_8924_).player(player.m_20148_()).source),
            cue.code(),
            at.f_82479_,
            at.f_82480_,
            at.f_82481_,
            0.0F,
            1.0F,
            0,
            player.m_9236_().m_46467_(),
            strength
         )
      );
   }
}
