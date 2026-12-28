/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.network.chat.Component
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerBossEvent
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.BossEvent$BossBarColor
 *  net.minecraft.world.BossEvent$BossBarOverlay
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.LevelAccessor
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$PlayerTickEvent
 *  net.minecraftforge.event.entity.EntityJoinLevelEvent
 *  net.minecraftforge.event.entity.EntityTravelToDimensionEvent
 *  net.minecraftforge.event.entity.living.LivingAttackEvent
 *  net.minecraftforge.event.entity.living.LivingDeathEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedOutEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerRespawnEvent
 *  net.minecraftforge.event.entity.player.PlayerInteractEvent$RightClickBlock
 *  net.minecraftforge.event.level.BlockEvent$BreakEvent
 *  net.minecraftforge.event.level.LevelEvent$Load
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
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
import com.lidarhorror.story.ArenaGeometry;
import com.lidarhorror.story.BossCombat;
import com.lidarhorror.story.BossPhases;
import com.lidarhorror.story.CampaignData;
import com.lidarhorror.story.PresenceBossEntity;
import com.lidarhorror.story.WorldProgression;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class EndArena {
    private static final Set<UUID> TRANSFERRING = new HashSet<UUID>();
    private static final Set<UUID> PENDING = new HashSet<UUID>();
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<UUID, ServerBossEvent>();

    @SubscribeEvent
    public static void load(LevelEvent.Load event) {
        ServerLevel level;
        LevelAccessor levelAccessor;
        if (Edition.ENTITY && (levelAccessor = event.getLevel()) instanceof ServerLevel && (level = (ServerLevel)levelAccessor).dimension() == Level.END) {
            level.lambda$new$0(null);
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
        ServerPlayer player;
        block6: {
            block5: {
                if (!Edition.ENTITY) {
                    return;
                }
                Entity entity = event.getEntity();
                if (!(entity instanceof ServerPlayer)) break block5;
                player = (ServerPlayer)entity;
                if (event.getDimension() == Level.END && !TRANSFERRING.contains(player.getUUID())) break block6;
            }
            return;
        }
        event.setCanceled(true);
        if (!PENDING.add(player.getUUID())) {
            return;
        }
        player.server.execute(() -> {
            try {
                EndArena.enter(player);
            }
            finally {
                PENDING.remove(player.getUUID());
            }
        });
    }

    public static void enter(ServerPlayer player) {
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        int slot = data.reserve(player.getUUID());
        ServerLevel end = player.server.getLevel(Level.END);
        if (end == null) {
            return;
        }
        end.lambda$new$0(null);
        EntityDirector.clear(player);
        ArenaGeometry.build(end, slot);
        ArenaGeometry.resetFocus(end, slot, story.wards, story.won);
        Vec3 at = ArenaGeometry.arrival(slot);
        EndArena.direct(player, end, at, 0.0f, 0.0f);
        story.inChamber = false;
        story.deathPending = false;
        story.fallStarted = -1L;
        data.setDirty();
        if (story.fighting && !story.won) {
            EndArena.startBoss(player);
        }
        WorldProgression.sync(player);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void direct(ServerPlayer player, ServerLevel level, Vec3 at, float yaw, float pitch) {
        TRANSFERRING.add(player.getUUID());
        try {
            player.lambda$readAdditionalSaveData$0(level, at.x, at.y, at.z, yaw, pitch);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0f;
        }
        finally {
            TRANSFERRING.remove(player.getUUID());
        }
    }

    public static boolean activate(ServerPlayer player, BlockPos pos) {
        if (player.level().dimension() != Level.END) {
            return false;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        if (story.arena < 0 || story.won || story.fighting || story.inChamber || !ArenaGeometry.center(story.arena).equals((Object)pos)) {
            return false;
        }
        player.level().isFluidAtPosition(pos, Blocks.AIR.defaultBlockState());
        story.health = 3000.0f;
        story.gate = 0;
        story.wards = 0;
        story.fighting = true;
        data.setDirty();
        EndArena.startBoss(player);
        return true;
    }

    private static void startBoss(ServerPlayer player) {
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        if (story.boss != null && player.serverLevel().lambda$new$0(story.boss) instanceof PresenceBossEntity) {
            return;
        }
        PresenceBossEntity boss = (PresenceBossEntity)((EntityType)ModAnomalies.BOSS.get()).lambda$appendCustomNameConfig$2((Level)player.serverLevel());
        if (boss == null) {
            return;
        }
        BlockPos c = ArenaGeometry.center(story.arena);
        boss.moveTo((double)c.setX() + 0.5, c.getY(), (double)c.getZ() + 6.5, 180.0f, 0.0f);
        boss.owner = player.getUUID();
        player.level().isFluidAtPosition(c, Blocks.AIR.defaultBlockState());
        story.source = EntityDirector.nextSource();
        boss.ringSource = EntityDirector.nextSource();
        boss.beaconSource = EntityDirector.nextSource();
        boss.beamSource = EntityDirector.nextSource();
        boss.decoyA = EntityDirector.nextSource();
        boss.decoyB = EntityDirector.nextSource();
        boss.voiceSource = EntityDirector.nextSource();
        story.boss = boss.getUUID();
        player.serverLevel().addFreshEntity((Entity)boss);
        boss.setHealth(story.health);
        ServerBossEvent bar = new ServerBossEvent((Component)Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(story.health / 3000.0f);
        bar.addPlayer(player);
        BARS.put(player.getUUID(), bar);
        EndArena.cue(player, PresenceCue.ALERT, boss.position(), 0.8f);
        WorldProgression.sync(player);
        data.setDirty();
        EndArena.updateWards(player, story);
    }

    public static void scan(ServerPlayer player, ScanReport report) {
        Entity entity;
        if (player.level().dimension() != Level.END || report.mode() == 0 || report.hits() == 0 || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!ScannerItem.carriedBy((Player)player)) {
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        if (!story.fighting || report.seenId() != story.source || story.boss == null || !((entity = player.serverLevel().lambda$new$0(story.boss)) instanceof PresenceBossEntity)) {
            return;
        }
        PresenceBossEntity boss = (PresenceBossEntity)entity;
        long now = player.level().getGameTime();
        if (now - boss.lastScan < 8L || player.getZ((Entity)boss) > 729.0) {
            return;
        }
        boolean visible = false;
        for (double y : new double[]{0.8, 2.4, 4.1}) {
            if (!AnomalyPlacement.clearRay(player, boss.position().lambda$static$0(0.0, y, 0.0))) continue;
            visible = true;
        }
        if (!visible) {
            return;
        }
        boss.lastScan = now;
        BossPhases phases = EndArena.phases(player, story);
        boolean before = phases.locked();
        float intensity = (float)Math.min(2.0, 2.0 * Math.sqrt((double)Math.min(4096, report.hits()) / 500.0));
        phases.scan((float)(report.mode() == 3 ? 6 : 2) * intensity);
        EndArena.savePhases(story, phases);
        boss.setHealth(Math.max(0.01f, story.health));
        data.setDirty();
        ServerBossEvent bar = BARS.get(player.getUUID());
        if (bar != null) {
            bar.setProgress(story.health / 3000.0f);
        }
        if (!before && phases.locked()) {
            EndArena.updateWards(player, story);
            EndArena.cue(player, PresenceCue.WARNING, Vec3.lambda$static$0((Vec3i)ArenaGeometry.ward(story.arena, phases.activeWard())), 0.9f);
        }
        if (phases.defeated()) {
            EndArena.victory(player, boss);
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
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        if (!story.fighting || story.arena < 0) {
            return false;
        }
        BossPhases phases = EndArena.phases(player, story);
        int ward = -1;
        for (int i = 0; i < 4; ++i) {
            if (!ArenaGeometry.ward(story.arena, i).equals((Object)pos)) continue;
            ward = i;
        }
        if (!phases.breakWard(ward)) {
            return false;
        }
        EndArena.savePhases(story, phases);
        player.level().isFluidAtPosition(pos, Blocks.AIR.defaultBlockState());
        data.setDirty();
        EndArena.updateWards(player, story);
        EndArena.cue(player, PresenceCue.NODE_BREAK, Vec3.lambda$static$0((Vec3i)pos), 1.0f);
        return true;
    }

    private static void updateWards(ServerPlayer player, CampaignData.Journey story) {
        int active = EndArena.phases(player, story).activeWard();
        for (int i = 0; i < 4; ++i) {
            BlockPos pos = ArenaGeometry.ward(story.arena, i);
            player.level().isFluidAtPosition(pos, (story.wards & 1 << i) != 0 ? Blocks.AIR.defaultBlockState() : (BlockState)((GhostBlock)((Object)ModGhostBlocks.EYE.get())).defaultBlockState().lambda$codec$0((Property)GhostBlock.ACTIVE, (Comparable)Boolean.valueOf(i == active)));
        }
    }

    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        ServerPlayer player;
        if (!Edition.ENTITY) {
            return;
        }
        Player player2 = event.getEntity();
        if (!(player2 instanceof ServerPlayer) || (player = (ServerPlayer)player2).level().dimension() != Level.END) {
            return;
        }
        Block block = player.level().getBlockState(event.getPos()).getMenuProvider();
        if (block == ModGhostBlocks.CORE.get() || block == ModGhostBlocks.EYE.get()) {
            boolean done = block == ModGhostBlocks.CORE.get() ? EndArena.activate(player, event.getPos()) : EndArena.breakWard(player, event.getPos());
            event.setCancellationResult(done ? InteractionResult.SUCCESS : InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent event) {
        ServerLevel level;
        if (!Edition.ENTITY) {
            return;
        }
        LevelAccessor levelAccessor = event.getLevel();
        if (levelAccessor instanceof ServerLevel && (level = (ServerLevel)levelAccessor).dimension() == Level.END && event.getState().lambda$getOffset$0((Block)ModGhostBlocks.EYE.get()) && (levelAccessor = event.getPlayer()) instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)levelAccessor;
            event.setCanceled(true);
            EndArena.breakWard(player, event.getPos());
        }
    }

    public static void fightTick(PresenceBossEntity boss) {
        ServerPlayer player;
        ServerLevel level = (ServerLevel)boss.level();
        ServerPlayer serverPlayer = player = boss.owner == null ? null : level.getServer().getPlayerList().lambda$placeNewPlayer$0(boss.owner);
        if (player == null || player.level() != level || !player.isAlive()) {
            if (player != null) {
                EndArena.remove(player, boss.voiceSource);
            }
            EndArena.removeBar(boss.owner);
            boss.discard();
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        if (!story.fighting || story.won) {
            EndArena.removeBar(boss.owner);
            boss.discard();
            return;
        }
        BossPhases phases = EndArena.phases(player, story);
        BossCombat.tick(boss, player, phases.phase());
        if (boss.tickCount % 3 == 0) {
            HorrorNetwork.send(player, HorrorMessage.manifestation(new Manifestation(story.source, boss.combatPose, boss.getX(), boss.getY(), boss.getZ(), AnomalyPlacement.facingYaw(boss.position(), player.position()), 4.65f, 18, player.getUUID().getLeastSignificantBits(), 1.0f)));
        }
        if (boss.tickCount % 3 == 0) {
            EventSounds.move(player, boss.voiceSource, boss.position().lambda$static$0(0.0, 2.0, 0.0), 1.0f);
        }
        int ward = phases.activeWard();
        if (boss.tickCount % 12 == 0 && ward >= 0) {
            BlockPos at = ArenaGeometry.ward(story.arena, ward);
            HorrorNetwork.send(player, HorrorMessage.manifestation(new Manifestation(boss.beaconSource, ManifestationForm.BEACON, (double)at.setX() + 0.5, at.getY() + 1, (double)at.getZ() + 0.5, 0.0f, 5.0f, 20, ward, 1.0f)));
        }
        if (ward < 0 && boss.tickCount % 20 == 0) {
            EndArena.remove(player, boss.beaconSource);
        }
        if (player.getY() < 55.0 && !player.isCreative() && !player.isSpectator()) {
            player.sendSystemMessage(level.damageSources().fellOutOfWorld(), 1000.0f);
        }
    }

    private static void victory(ServerPlayer player, PresenceBossEntity boss) {
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        story.won = true;
        story.fighting = false;
        story.health = 0.0f;
        story.boss = null;
        EndArena.remove(player, story.source);
        EndArena.remove(player, boss.ringSource);
        EndArena.remove(player, boss.beaconSource);
        EndArena.remove(player, boss.beamSource);
        EndArena.remove(player, boss.decoyA);
        EndArena.remove(player, boss.decoyB);
        EndArena.remove(player, boss.voiceSource);
        boss.discard();
        EndArena.removeBar(player.getUUID());
        TemporaryObstructions.get(player.serverLevel()).restore(player.serverLevel(), player.getUUID(), true);
        ArenaGeometry.resetFocus(player.serverLevel(), story.arena, 15, true);
        data.setDirty();
        player.server.overworld().getDataStorage().save();
        WorldProgression.sync(player);
        player.sendSystemMessage((Component)Component.lambda$getString$0((String)"multiplayer.player.left", (Object[])new Object[]{Component.score((String)"Entity")}).withStyle(ChatFormatting.YELLOW));
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        ServerPlayer player;
        if (!Edition.ENTITY) {
            return;
        }
        LivingEntity livingEntity = event.getEntity();
        if (!(livingEntity instanceof ServerPlayer) || (player = (ServerPlayer)livingEntity).level().dimension() != Level.END) {
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        if (!story.fighting) {
            return;
        }
        story.deathPending = true;
        story.fighting = false;
        story.health = 3000.0f;
        story.gate = 0;
        story.wards = 0;
        story.fallStarted = -1L;
        if (story.boss != null && player.serverLevel().lambda$new$0(story.boss) != null) {
            player.serverLevel().lambda$new$0(story.boss).discard();
        }
        story.boss = null;
        EndArena.removeBar(player.getUUID());
        data.setDirty();
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!Edition.ENTITY) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        CampaignData data = CampaignData.get(player2.server);
        CampaignData.Journey story = data.player(player2.getUUID());
        if (!story.deathPending) {
            return;
        }
        ServerLevel level = player2.server.getLevel(Level.END);
        if (level == null) {
            return;
        }
        story.deathPending = false;
        story.inChamber = true;
        story.fallStarted = -1L;
        ArenaGeometry.chamber(level, story.arena, true);
        BlockPos c = ArenaGeometry.chamber(story.arena);
        EndArena.direct(player2, level, new Vec3((double)c.setX() + 0.5, (double)(c.getY() - 2), (double)c.getZ() + 0.5), 0.0f, 0.0f);
        data.setDirty();
        WorldProgression.sync(player2);
    }

    @SubscribeEvent
    public static void protection(LivingAttackEvent event) {
        LivingEntity livingEntity;
        if (Edition.ENTITY && (livingEntity = event.getEntity()) instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)livingEntity;
            CampaignData.Journey story = CampaignData.get(player.server).player(player.getUUID());
            if (story.inChamber) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void tickPlayer(TickEvent.PlayerTickEvent event) {
        Player player;
        if (!Edition.ENTITY || event.phase != TickEvent.Phase.END || !((player = event.player) instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        CampaignData data = CampaignData.get(player2.server);
        CampaignData.Journey story = data.player(player2.getUUID());
        if (story.inChamber) {
            BlockPos c = ArenaGeometry.chamber(story.arena);
            long now = player2.level().getGameTime();
            if (story.fallStarted < 0L && (player2.getY() < (double)c.getY() - 5.5 || player2.position().lengthSqr(Vec3.lambda$static$0((Vec3i)c)) > 576.0)) {
                story.fallStarted = now;
                EndArena.cue(player2, PresenceCue.ARRIVAL_DROP, player2.position(), 1.0f);
                data.setDirty();
            }
            if (story.fallStarted >= 0L && now - story.fallStarted >= 200L) {
                story.inChamber = false;
                story.fallStarted = -1L;
                EndArena.returnHome(player2);
                data.setDirty();
            }
        } else if (player2.level().dimension() == Level.END && story.fighting && player2.isAlive() && player2.tickCount % 20 == 0) {
            EndArena.startBoss(player2);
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
            at = Player.lambda$addAdditionalSaveData$2((ServerLevel)level, (BlockPos)bed, (float)player.getRespawnAngle(), (boolean)player.isRespawnForced(), (boolean)true).orElse(null);
        }
        if (at == null) {
            level = player.server.overworld();
            BlockPos pos = level.getSharedSpawnPos();
            at = Vec3.z((Vec3i)pos);
        }
        EndArena.direct(player, level, at, player.getRespawnAngle(), 0.0f);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        WorldProgression.sync(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        EndArena.removeBar(event.getEntity().getUUID());
    }

    private static void removeBar(UUID owner) {
        ServerBossEvent bar = BARS.remove(owner);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    private static void remove(ServerPlayer player, int source) {
        if (source > 0) {
            HorrorNetwork.send(player, new HorrorMessage(1, source, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f));
        }
    }

    public static void cue(ServerPlayer player, PresenceCue cue, Vec3 at, float strength) {
        HorrorNetwork.send(player, new HorrorMessage(4, Math.max(1, CampaignData.get((MinecraftServer)player.server).player((UUID)player.getUUID()).source), cue.code(), at.x, at.y, at.z, 0.0f, 1.0f, 0, player.level().getGameTime(), strength));
    }
}

