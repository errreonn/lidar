package com.lidarhorror.horror;

import com.lidarhorror.Edition;
import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.ScanReport;
import com.lidarhorror.story.CampaignData;
import com.lidarhorror.story.EndArena;
import com.lidarhorror.story.PocketRealms;
import com.lidarhorror.story.ScannerRecovery;
import com.lidarhorror.story.WorldProgression;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class EntityDirector {
   private static final Map<UUID, EntityDirector.Session> SESSIONS = new HashMap<>();
   private static int nextId = 1;

   public static int nextSource() {
      if (nextId >= 1000000) {
         nextId = 1;
      }

      return nextId++;
   }

   public static boolean eligible(ServerPlayer player) {
      if (Edition.ENTITY && player.isAlive() && !player.isSpectator() && (Boolean)HorrorConfig.ENABLED.get()) {
         if (player.level().dimension() == Level.END
            || player.level().dimension().location().toString().equals("lidar:interstice")
            || CampaignData.get(player.server).player(player.getUUID()).won) {
            return false;
         } else {
            return ScannerRecovery.isDisarmed(player) ? true : ScannerItem.carriedBy(player);
         }
      } else {
         return false;
      }
   }

   public static EntityDirector.Session session(ServerPlayer player) {
      return SESSIONS.computeIfAbsent(player.getUUID(), ignored -> new EntityDirector.Session(player));
   }

   private static TensionState.Tuning tuning(ServerPlayer player) {
      TensionState.Tuning base = HorrorConfig.tuning();
      int anger = CampaignData.anger(CampaignData.get(player.server).day(player.server));
      double speed = 1.0 + Math.min(1.5, anger * 0.07);
      return new TensionState.Tuning(
         base.joinMinimum(),
         base.joinMaximum(),
         Math.max(30, (int)(base.quietMinimum() / speed)),
         Math.max(40, (int)(base.quietMaximum() / speed)),
         base.activityGain() * (1.0 + Math.min(1.0, anger * 0.05))
      );
   }

   public static void report(ServerPlayer player, ScanReport report) {
      if (Edition.ENTITY) {
         if (player.level().dimension() == Level.END) {
            EndArena.scan(player, report);
         } else if (HorrorConfig.SPEC.isLoaded() && eligible(player)) {
            EntityDirector.Session state = session(player);
            long now = player.serverLevel().getGameTime();
            if (now - state.lastReport >= 5L) {
               state.lastReport = now;
               state.mode = report.mode();
               state.memoryPercent = report.memoryPercent();
               if (report.seenId() > 0 && state.encounter != null && state.encounter.owns(report.seenId(), player)) {
                  state.seenSource = report.seenId();
                  state.lastSeen = now;
                  Manifestation form = state.encounter.recordedForm(player);
                  if (form != null) {
                     state.lastRecorded = form;
                     state.recordedDimension = player.level().dimension();
                  }
               }
            }
         }
      }
   }

   public static void faceScanStarted(ServerPlayer player, int source) {
      if (HorrorConfig.SPEC.isLoaded() && eligible(player)) {
         EntityDirector.Session state = SESSIONS.get(player.getUUID());
         if (state != null && state.encounter != null && state.encounter.fullScanStarted(player, source)) {
            state.pacing.activated(EncounterType.FACE);
            state.lastRecorded = state.encounter.manifestation();
            state.recordedDimension = player.level().dimension();
         }
      }
   }

   public static void disarmScanHit(ServerPlayer player, int source) {
      if (HorrorConfig.SPEC.isLoaded() && eligible(player)) {
         EntityDirector.Session state = SESSIONS.get(player.getUUID());
         if (state != null && state.encounter != null && state.encounter.type() == EncounterType.DISARM && state.encounter.owns(source, player)) {
            state.encounter.disarmHit(source);
         }
      }
   }

   public static void faceScanFinished(ServerPlayer player, int source) {
      if (HorrorConfig.SPEC.isLoaded()) {
         EntityDirector.Session state = SESSIONS.get(player.getUUID());
         if (state != null && state.encounter != null && state.encounter.fullScanFinished(player, source)) {
            state.encounter = null;
            state.pacing.grace((Integer)HorrorConfig.QUIET_MIN.get());
         }
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer player && HorrorConfig.SPEC.isLoaded()) {
         if (!eligible(player) || !com.lidarhorror.link.LidarAccess.allowed(player)) {
            EntityDirector.Session prior = SESSIONS.get(player.getUUID());
            if (prior != null && !prior.suspended) {
               cancel(player, prior);
               prior.suspended = true;
               prior.pacing.grace(90);
            }
         } else {
            EntityDirector.Session state = session(player);
            state.suspended = false;
            TensionState.Tuning tuning = tuning(player);
            if (state.encounter != null && state.encounter.tick(player, state)) {
               state.encounter = null;
               state.pacing.grace(tuning.quietMinimum());
            }

            if (player.tickCount % 20 == 0) {
               long now = player.serverLevel().getGameTime();
               if (now - state.lastReport > 25L) {
                  state.mode = 0;
               }

               boolean underground = !player.level().canSeeSky(player.blockPosition().above());

               double disturbance = switch (state.mode) {
                  case 1 -> 0.22;
                  case 2 -> 0.9;
                  case 3 -> 3.0;
                  default -> 0.0;
               };
               if (state.pacing.tick(tuning, disturbance, underground)) {
                  player.sendSystemMessage(
                     Component.translatable("multiplayer.player.joined", new Object[]{Component.literal("Entity")}).withStyle(ChatFormatting.YELLOW)
                  );
                  DirectorPersistence.save(player, state.pacing);
                  WorldProgression.sync(player);
               }

               if (state.encounter == null) {
                  boolean cramped = AnomalyPlacement.fitHeight(player.serverLevel(), player.position(), 4.65) < 2.7;
                  TensionState.Context context = new TensionState.Context(
                     underground,
                     cramped,
                     state.memoryPercent > 0,
                     (Boolean)HorrorConfig.WORLD_INTERFERENCE.get() && player.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING),
                     (Boolean)HorrorConfig.CHASES.get() && !player.isCreative() && player.getHealth() > 6.0F
                  );
                  EncounterType next = state.pacing.choose(tuning, context, type -> ExpansionEncounter.suitable(type, player, state));
                  if (next != null) {
                     start(player, state, next);
                  }
               }

               if (player.tickCount % 200 == 0) {
                  DirectorPersistence.save(player, state.pacing);
               }
            }
         }
      }
   }

   public static boolean force(ServerPlayer player, EncounterType type) {
      return type.enabled() && start(player, session(player), type);
   }

   public static void clear(ServerPlayer player) {
      if (PocketRealms.active(player)) {
         PocketRealms.finish(player);
      }

      EntityDirector.Session state = session(player);
      cancel(player, state);
      state.pacing.grace(180);
   }

   private static boolean start(ServerPlayer player, EntityDirector.Session state, EncounterType type) {
      if (state.encounter != null) {
         cancel(player, state);
      }

      EncounterRun encounter = EncounterRun.begin(type, player, state);
      if (encounter == null) {
         state.pacing.failedPlacement();
         return false;
      } else {
         state.encounter = encounter;
         state.pacing.occurred(type, tuning(player));
         return true;
      }
   }

   private static void cancel(ServerPlayer player, EntityDirector.Session state) {
      if (state.encounter != null) {
         state.encounter.cancel(player);
      }

      state.encounter = null;
      HorrorNetwork.send(player, new HorrorMessage(5, 0, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         EntityDirector.Session state = SESSIONS.remove(player.getUUID());
         if (state != null) {
            if (state.encounter != null) {
               state.encounter.cancel(player);
            }

            DirectorPersistence.save(player, state.pacing);
         }
      }
   }

   @SubscribeEvent
   public static void dimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         EntityDirector.Session state = SESSIONS.get(player.getUUID());
         if (state != null) {
            cancel(player, state);
            state.pacing.grace(90);
            state.lastReport = -1000L;
         }
      }
   }

   @SubscribeEvent
   public static void clonePlayer(Clone event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         EntityDirector.Session state = SESSIONS.get(player.getUUID());
         if (state != null) {
            cancel(player, state);
            state.pacing.grace(180);
            state.lastReport = -1000L;
            DirectorPersistence.save(player, state.pacing);
         }
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      SESSIONS.clear();
      nextId = 1;
   }

   public static final class Session {
      public final TensionState pacing;
      public final Random random;
      public EncounterRun encounter;
      public int mode;
      public int memoryPercent;
      public int lastSource;
      public long lastReport = -1000L;
      public long lastSeen = -1000L;
      public int seenSource;
      public Manifestation lastRecorded;
      public ResourceKey<Level> recordedDimension;
      private boolean suspended;

      private Session(ServerPlayer player) {
         this.pacing = DirectorPersistence.load(player, HorrorConfig.tuning());
         this.random = new Random(player.getUUID().getLeastSignificantBits() ^ player.serverLevel().getSeed() ^ player.level().getGameTime());
      }
   }
}
