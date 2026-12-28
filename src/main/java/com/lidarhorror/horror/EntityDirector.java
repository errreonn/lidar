/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.GameRules
 *  net.minecraft.world.level.Level
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$PlayerTickEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$Clone
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerChangedDimensionEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedOutEvent
 *  net.minecraftforge.event.server.ServerStoppedEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.horror;

import com.lidarhorror.Edition;
import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.DirectorPersistence;
import com.lidarhorror.horror.EncounterRun;
import com.lidarhorror.horror.EncounterType;
import com.lidarhorror.horror.ExpansionEncounter;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.TensionState;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class EntityDirector {
    private static final Map<UUID, Session> SESSIONS = new HashMap<UUID, Session>();
    private static int nextId = 1;

    public static int nextSource() {
        if (nextId >= 1000000) {
            nextId = 1;
        }
        return nextId++;
    }

    public static boolean eligible(ServerPlayer player) {
        if (!Edition.ENTITY || !player.isAlive() || player.isSpectator() || !((Boolean)HorrorConfig.ENABLED.get()).booleanValue()) {
            return false;
        }
        if (player.level().dimension() == Level.END || player.level().dimension().lambda$create$1().toString().equals("lidar:interstice") || CampaignData.get((MinecraftServer)player.server).player((UUID)player.getUUID()).won) {
            return false;
        }
        if (ScannerRecovery.isDisarmed(player)) {
            return true;
        }
        return ScannerItem.carriedBy((Player)player);
    }

    public static Session session(ServerPlayer player) {
        return SESSIONS.computeIfAbsent(player.getUUID(), ignored -> new Session(player));
    }

    private static TensionState.Tuning tuning(ServerPlayer player) {
        TensionState.Tuning base = HorrorConfig.tuning();
        int anger = CampaignData.anger(CampaignData.get(player.server).day(player.server));
        double speed = 1.0 + Math.min(1.5, (double)anger * 0.07);
        return new TensionState.Tuning(base.joinMinimum(), base.joinMaximum(), Math.max(30, (int)((double)base.quietMinimum() / speed)), Math.max(40, (int)((double)base.quietMaximum() / speed)), base.activityGain() * (1.0 + Math.min(1.0, (double)anger * 0.05)));
    }

    public static void report(ServerPlayer player, ScanReport report) {
        if (!Edition.ENTITY) {
            return;
        }
        if (player.level().dimension() == Level.END) {
            EndArena.scan(player, report);
            return;
        }
        if (!HorrorConfig.SPEC.isLoaded() || !EntityDirector.eligible(player)) {
            return;
        }
        Session state = EntityDirector.session(player);
        long now = player.serverLevel().getGameTime();
        if (now - state.lastReport < 5L) {
            return;
        }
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

    public static void faceScanStarted(ServerPlayer player, int source) {
        if (!HorrorConfig.SPEC.isLoaded() || !EntityDirector.eligible(player)) {
            return;
        }
        Session state = SESSIONS.get(player.getUUID());
        if (state != null && state.encounter != null && state.encounter.fullScanStarted(player, source)) {
            state.pacing.activated(EncounterType.FACE);
            state.lastRecorded = state.encounter.manifestation();
            state.recordedDimension = player.level().dimension();
        }
    }

    public static void disarmScanHit(ServerPlayer player, int source) {
        if (!HorrorConfig.SPEC.isLoaded() || !EntityDirector.eligible(player)) {
            return;
        }
        Session state = SESSIONS.get(player.getUUID());
        if (state != null && state.encounter != null && state.encounter.type() == EncounterType.DISARM && state.encounter.owns(source, player)) {
            state.encounter.disarmHit(source);
        }
    }

    public static void faceScanFinished(ServerPlayer player, int source) {
        if (!HorrorConfig.SPEC.isLoaded()) {
            return;
        }
        Session state = SESSIONS.get(player.getUUID());
        if (state != null && state.encounter != null && state.encounter.fullScanFinished(player, source)) {
            state.encounter = null;
            state.pacing.grace((Integer)HorrorConfig.QUIET_MIN.get());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        boolean cramped;
        TensionState.Context context;
        EncounterType next;
        double disturbance;
        ServerPlayer player;
        block17: {
            block16: {
                Player player2;
                if (event.phase != TickEvent.Phase.END || !((player2 = event.player) instanceof ServerPlayer)) break block16;
                player = (ServerPlayer)player2;
                if (HorrorConfig.SPEC.isLoaded()) break block17;
            }
            return;
        }
        if (!EntityDirector.eligible(player)) {
            Session prior = SESSIONS.get(player.getUUID());
            if (prior != null && !prior.suspended) {
                EntityDirector.cancel(player, prior);
                prior.suspended = true;
                prior.pacing.grace(90);
            }
            return;
        }
        Session state = EntityDirector.session(player);
        state.suspended = false;
        TensionState.Tuning tuning = EntityDirector.tuning(player);
        if (state.encounter != null && state.encounter.tick(player, state)) {
            state.encounter = null;
            state.pacing.grace(tuning.quietMinimum());
        }
        if (player.tickCount % 20 != 0) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now - state.lastReport > 25L) {
            state.mode = 0;
        }
        boolean underground = !player.level().canSeeSky(player.blockPosition().above());
        switch (state.mode) {
            case 1: {
                double d = 0.22;
                break;
            }
            case 2: {
                double d = 0.9;
                break;
            }
            case 3: {
                double d = 3.0;
                break;
            }
            default: {
                double d = disturbance = 0.0;
            }
        }
        if (state.pacing.tick(tuning, disturbance, underground)) {
            player.sendSystemMessage((Component)Component.lambda$getString$0((String)"multiplayer.player.joined", (Object[])new Object[]{Component.score((String)"Entity")}).withStyle(ChatFormatting.YELLOW));
            DirectorPersistence.save(player, state.pacing);
            WorldProgression.sync(player);
        }
        if (state.encounter == null && (next = state.pacing.choose(tuning, context = new TensionState.Context(underground, cramped = (double)AnomalyPlacement.fitHeight((Level)player.serverLevel(), player.position(), 4.65) < 2.7, state.memoryPercent > 0, (Boolean)HorrorConfig.WORLD_INTERFERENCE.get() != false && player.level().getGameRules().lambda$static$1(GameRules.RULE_MOBGRIEFING), (Boolean)HorrorConfig.CHASES.get() != false && !player.isCreative() && player.getHealth() > 6.0f), type -> ExpansionEncounter.suitable(type, player, state))) != null) {
            EntityDirector.start(player, state, next);
        }
        if (player.tickCount % 200 == 0) {
            DirectorPersistence.save(player, state.pacing);
        }
    }

    public static boolean force(ServerPlayer player, EncounterType type) {
        return type.enabled() && EntityDirector.start(player, EntityDirector.session(player), type);
    }

    public static void clear(ServerPlayer player) {
        if (PocketRealms.active(player)) {
            PocketRealms.finish(player);
        }
        Session state = EntityDirector.session(player);
        EntityDirector.cancel(player, state);
        state.pacing.grace(180);
    }

    private static boolean start(ServerPlayer player, Session state, EncounterType type) {
        EncounterRun encounter;
        if (state.encounter != null) {
            EntityDirector.cancel(player, state);
        }
        if ((encounter = EncounterRun.begin(type, player, state)) == null) {
            state.pacing.failedPlacement();
            return false;
        }
        state.encounter = encounter;
        state.pacing.occurred(type, EntityDirector.tuning(player));
        return true;
    }

    private static void cancel(ServerPlayer player, Session state) {
        if (state.encounter != null) {
            state.encounter.cancel(player);
        }
        state.encounter = null;
        HorrorNetwork.send(player, new HorrorMessage(5, 0, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerPlayer player;
        Session state;
        Player player2 = event.getEntity();
        if (player2 instanceof ServerPlayer && (state = SESSIONS.remove((player = (ServerPlayer)player2).getUUID())) != null) {
            if (state.encounter != null) {
                state.encounter.cancel(player);
            }
            DirectorPersistence.save(player, state.pacing);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ServerPlayer player;
        Session state;
        Player player2 = event.getEntity();
        if (player2 instanceof ServerPlayer && (state = SESSIONS.get((player = (ServerPlayer)player2).getUUID())) != null) {
            EntityDirector.cancel(player, state);
            state.pacing.grace(90);
            state.lastReport = -1000L;
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        ServerPlayer player;
        Session state;
        Player player2 = event.getEntity();
        if (player2 instanceof ServerPlayer && (state = SESSIONS.get((player = (ServerPlayer)player2).getUUID())) != null) {
            EntityDirector.cancel(player, state);
            state.pacing.grace(180);
            state.lastReport = -1000L;
            DirectorPersistence.save(player, state.pacing);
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

