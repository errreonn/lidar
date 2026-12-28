/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.core.Direction$Axis
 *  net.minecraft.core.Direction$Plane
 *  net.minecraft.core.Position
 *  net.minecraft.core.Vec3i
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.effect.MobEffects
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.LevelReader
 *  net.minecraft.world.level.block.BedBlock
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.DoorBlock
 *  net.minecraft.world.level.block.SoundType
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.properties.DoubleBlockHalf
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.horror;

import com.lidarhorror.config.HorrorConfig;
import com.lidarhorror.horror.AnomalyEntity;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EchoPlacement;
import com.lidarhorror.horror.EncounterType;
import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.EventSounds;
import com.lidarhorror.horror.InteractionHistory;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.ModAnomalies;
import com.lidarhorror.horror.WorldEditJournal;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.sound.PresenceCue;
import com.lidarhorror.story.PocketRealms;
import com.lidarhorror.story.ScannerRecovery;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ExpansionEncounter {
    private final EncounterType type;
    private final int id;
    private final int previousSource;
    private final long seed;
    private final Set<Integer> sources = new LinkedHashSet<Integer>();
    private final List<BlockPos> seals = new ArrayList<BlockPos>();
    private final ResourceKey<Level> dimension;
    private int tick;
    private int stage;
    private int expires = 400;
    private int startedFull;
    private int startedTurns;
    private int startedResets;
    private int startedPlacements;
    private int startedDoors;
    private int learned;
    private long began;
    private long seenAt = -1L;
    private Vec3 anchor;
    private Vec3 direction;
    private float height = 4.65f;
    private float yaw;
    private Manifestation form;
    private AnomalyEntity chase;
    private UUID item;
    private long[] rhythm;
    private final Manifestation recalled;
    private int formUntil;
    private int nextPace;
    private int nicheFloor;
    private BlockHitResult nicheTarget;
    private boolean finished;

    private ExpansionEncounter(EncounterType type, int id, long seed, ServerPlayer player, EntityDirector.Session session) {
        this.type = type;
        this.id = id;
        this.seed = seed;
        this.recalled = session.recordedDimension == player.level().dimension() ? session.lastRecorded : null;
        this.previousSource = this.recalled == null ? session.lastSource : this.recalled.id();
        this.dimension = player.level().dimension();
        this.sources.add(id);
        InteractionHistory.Observation o = InteractionHistory.get(player);
        this.startedFull = o.fullScans;
        this.startedTurns = o.turns;
        this.startedResets = o.resets;
        this.startedPlacements = o.placed;
        this.startedDoors = o.doors;
        this.learned = o.resets >= o.placed && o.resets >= o.doors ? 0 : (o.doors >= o.placed ? 1 : 2);
        this.began = player.level().getGameTime();
        this.direction = player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
        this.anchor = player.position();
        this.yaw = player.getYRot();
    }

    public static boolean suitable(EncounterType type, ServerPlayer player, EntityDirector.Session session) {
        if (!type.enabled()) {
            return false;
        }
        if (!type.scripted()) {
            return true;
        }
        InteractionHistory.Observation o = InteractionHistory.get(player);
        long now = player.level().getGameTime();
        return switch (type) {
            case EncounterType.EXTRA_STEP, EncounterType.SECOND_PACE, EncounterType.COUNTER_TURN, EncounterType.PLAYER_DOUBLE -> {
                if (o.moving > 15 && o.trail.size() > 40) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.AFTER_PULSE -> {
                if (session.mode != 0) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.ANSWERING_BREATH -> {
                if (o.idle > 60) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.STRAIGHT_TRACE, EncounterType.WALL_REPLY, EncounterType.DOOR_HAND, EncounterType.EXTRA_JOINTS, EncounterType.RETREATING_PEEK, EncounterType.NEGATIVE_SHAPE, EncounterType.ROUTE_EDIT, EncounterType.INSIDE_WALL, EncounterType.EMPTY_NICHE -> {
                if (ExpansionEncounter.wall(player) != null) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.EMPTY_DOORWAY, EncounterType.CLOSING_DOOR, EncounterType.REPEATING_ROOMS -> {
                if (o.door != null && o.door.lambda$offsetCodec$3((Position)player.position()) < 324.0) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.HEAD_OVER_WALL -> {
                BlockHitResult wall = ExpansionEncounter.wall(player);
                if (wall != null && player.level().getBlockState(wall.getBlockPos().above()).isSolidRender() && player.level().getBlockState(new BlockPos(wall.getBlockPos().setX(), player.getBlockY() - 1, wall.getBlockPos().getZ()).lambda$offsetCodec$3(wall.getDirection().getOpposite())).isSolidRender()) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.UNDER_BED -> {
                if (ExpansionEncounter.bed(player) != null) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.WORK_WATCHER, EncounterType.BASE_SIEGE -> {
                if (o.working > 80 || o.work != null && o.placed > 2 && now - o.workedAt < 300L) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.FUTURE_RECORD, EncounterType.DOUBLE_ROOM, EncounterType.MISSING_MIDDLE, EncounterType.FALSE_FLOOR, EncounterType.REPEATED_RECORD -> {
                if (session.memoryPercent > 8) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.TURNING_RECORD, EncounterType.RECORD_STRIKE, EncounterType.ANGRY_RETURN -> {
                if (session.lastRecorded != null && session.recordedDimension == player.level().dimension() && session.memoryPercent > 8) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.RETURNED_BLOCK -> {
                if (o.broken != null && now - o.brokenAt < 1200L && player.level().getBlockState(o.broken).isSolidRender() && !o.brokenState.hasBlockEntity()) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.GROWING_PASSAGE, EncounterType.PASSAGE_CLAIM, EncounterType.LAST_CORRIDOR -> {
                if ((double)AnomalyPlacement.fitHeight((Level)player.serverLevel(), player.position(), 4.65) < 2.8) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.SHIFTED_ITEM -> {
                ItemEntity e;
                Entity var7_7;
                if (o.dropped != null && (var7_7 = player.serverLevel().lambda$new$0(o.dropped)) instanceof ItemEntity && (e = (ItemEntity)var7_7).getZ((Entity)player) < 400.0) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.DISARM -> {
                if (player.getMainHandItem().setRepairCost() instanceof ScannerItem || player.getOffhandItem().setRepairCost() instanceof ScannerItem) {
                    yield true;
                }
                yield false;
            }
            case EncounterType.LEARNED_TRICK -> {
                if (Math.max(o.resets, Math.max(o.placed, o.doors)) >= 3) {
                    yield true;
                }
                yield false;
            }
            default -> true;
        };
    }

    public static ExpansionEncounter begin(EncounterType type, int id, long seed, ServerPlayer player, EntityDirector.Session session) {
        ExpansionEncounter e = new ExpansionEncounter(type, id, seed, player, session);
        InteractionHistory.Observation o = InteractionHistory.get(player);
        Random random = new Random(seed);
        if (type == EncounterType.REPEATING_ROOMS || type == EncounterType.LAST_CORRIDOR) {
            if (!PocketRealms.begin(player, type == EncounterType.REPEATING_ROOMS)) {
                return null;
            }
            e.expires = 2;
            return e;
        }
        if (EnumSet.of(EncounterType.BACK_TURN, new EncounterType[]{EncounterType.EXTRA_JOINTS, EncounterType.RISING_HEIGHT, EncounterType.COUNTER_TURN, EncounterType.WORK_WATCHER, EncounterType.RETREATING_PEEK, EncounterType.FUTURE_RECORD, EncounterType.LATE_COLOR, EncounterType.REPEATED_RECORD, EncounterType.TOUCH, EncounterType.LOCKED_ROOM, EncounterType.FALSE_EXITS, EncounterType.DISARM, EncounterType.PASSAGE_CLAIM, EncounterType.RECORD_STRIKE, EncounterType.HEAVY_SHOULDERS, EncounterType.ANGRY_RETURN, EncounterType.BASE_SIEGE, EncounterType.PLAYER_DOUBLE, EncounterType.LEARNED_TRICK, EncounterType.CONTACT}).contains((Object)type)) {
            AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, random, type == EncounterType.TOUCH ? 2.5 : (type == EncounterType.DISARM ? 3.5 : 7.0), type == EncounterType.TOUCH ? 4.0 : 17.0, 0.0, 100.0, type == EncounterType.RETREATING_PEEK);
            if (spot == null) {
                return null;
            }
            e.anchor = spot.feet();
            e.height = spot.height();
            e.yaw = spot.yaw();
        }
        if ((type == EncounterType.RECORD_STRIKE || type == EncounterType.ANGRY_RETURN) && e.recalled != null) {
            e.anchor = new Vec3(e.recalled.x(), e.recalled.y(), e.recalled.z());
            float fit = AnomalyPlacement.fitHeight((Level)player.serverLevel(), e.anchor, 4.65);
            e.height = fit > 0.0f ? fit : 1.9f;
            e.yaw = e.recalled.yaw();
        }
        if (type == EncounterType.RISING_HEIGHT && e.height < 3.4f) {
            return null;
        }
        switch (type) {
            case EXTRA_STEP: 
            case SECOND_PACE: 
            case AFTER_PULSE: 
            case ANSWERING_BREATH: 
            case WALL_REPLY: {
                e.expires = 700;
                break;
            }
            case STRAIGHT_TRACE: 
            case ROUTE_EDIT: 
            case INSIDE_WALL: 
            case EMPTY_NICHE: {
                BlockHitResult hit = ExpansionEncounter.wall(player);
                if (hit == null) {
                    return null;
                }
                e.anchor = hit.getLocation().reverse(Vec3.lambda$static$1((Vec3i)hit.getDirection().getNormal()).lambda$static$1(0.025)).lambda$static$0(0.0, -1.5, 0.0);
                e.yaw = AnomalyPlacement.facingYaw(e.anchor, player.position());
                if (type != EncounterType.EMPTY_NICHE) {
                    e.edit(player, type == EncounterType.STRAIGHT_TRACE ? 2 : (type == EncounterType.ROUTE_EDIT ? 7 : 13), e.anchor, 300);
                    break;
                }
                e.nicheTarget = hit;
                e.nicheFloor = player.getBlockY();
                break;
            }
            case NEGATIVE_SHAPE: {
                BlockHitResult hit = ExpansionEncounter.wall(player);
                if (hit == null) {
                    return null;
                }
                double distance = Math.min(6.0, hit.getLocation().length(player.getEyePosition()) - 0.8);
                if (distance < 1.5) {
                    return null;
                }
                e.anchor = player.position().reverse(e.direction.lambda$static$1(distance));
                e.height = AnomalyPlacement.fitHeight((Level)player.serverLevel(), e.anchor, 4.65);
                if (e.height <= 0.0f) {
                    return null;
                }
                e.yaw = AnomalyPlacement.facingYaw(e.anchor, player.position());
                e.color(player, 2);
                e.edit(player, 6, e.anchor, 500);
                e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 500, 1.0f);
                e.expires = 520;
                break;
            }
            case EMPTY_DOORWAY: {
                if (o.door == null) {
                    return null;
                }
                e.anchor = Vec3.lambda$static$0((Vec3i)o.door).lambda$static$0(0.0, -0.5, 0.0);
                BlockPos floor = o.door.below();
                SoundType material = player.level().getBlockState(floor).getSoundType((LevelReader)player.level(), floor, (Entity)player);
                HorrorNetwork.worldSound(player, material.getStepSound(), e.anchor, 0.35f * material.getVolume(), material.getPitch());
                e.edit(player, 3, e.anchor, 500);
                break;
            }
            case WRONG_DISTANCE: {
                e.anchor = player.position().reverse(e.direction.lambda$static$1(17.0));
                e.voice(player, PresenceCue.CALM, e.anchor, 0.6f);
                e.expires = 200;
                break;
            }
            case DOOR_HAND: {
                BlockHitResult hit = ExpansionEncounter.wall(player);
                if (hit == null) {
                    return null;
                }
                e.anchor = hit.getLocation().reverse(Vec3.lambda$static$1((Vec3i)hit.getDirection().getNormal()).lambda$static$1(0.04)).lambda$static$0(0.0, -0.7, 0.0);
                e.height = 1.4f;
                e.emit(player, ManifestationForm.HAND, e.anchor, e.height, e.yaw, 350, 1.0f);
                break;
            }
            case HEAD_OVER_WALL: {
                BlockHitResult hit = ExpansionEncounter.wall(player);
                if (hit == null) {
                    return null;
                }
                e.anchor = Vec3.z((Vec3i)hit.getBlockPos().above()).reverse(Vec3.lambda$static$1((Vec3i)hit.getDirection().getOpposite().getNormal()).lambda$static$1(0.7));
                e.emit(player, ManifestationForm.HEAD, e.anchor, 0.85f, AnomalyPlacement.facingYaw(e.anchor, player.position()), 240, 1.0f);
                break;
            }
            case BACK_TURN: {
                e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw + 180.0f, 500, 1.0f);
                break;
            }
            case EXTRA_JOINTS: {
                BlockHitResult hit = ExpansionEncounter.wall(player);
                if (hit == null) {
                    return null;
                }
                e.anchor = hit.getLocation().reverse(Vec3.lambda$static$1((Vec3i)hit.getDirection().getNormal()).lambda$static$1(0.1)).lambda$static$0(0.0, -0.25, 0.0);
                e.yaw = AnomalyPlacement.facingYaw(e.anchor, player.position());
                e.emit(player, ManifestationForm.JOINTS, e.anchor, 1.1f, e.yaw, 260, 0.85f);
                break;
            }
            case UNDER_BED: {
                BlockPos pos = ExpansionEncounter.bed(player);
                if (pos == null) {
                    return null;
                }
                Vec3 toward = player.position().multiply(Vec3.z((Vec3i)pos)).multiply(1.0, 0.0, 1.0).multiply();
                e.anchor = Vec3.z((Vec3i)pos).reverse(toward.lambda$static$1(0.46)).lambda$static$0(0.0, -0.25, 0.0);
                e.emit(player, ManifestationForm.HEAD, e.anchor, 0.65f, AnomalyPlacement.facingYaw(e.anchor, player.position()), 240, 1.0f);
                break;
            }
            case RISING_HEIGHT: {
                e.emit(player, ManifestationForm.FIGURE, e.anchor, Math.min(e.height, 2.7f), e.yaw, 500, 1.0f);
                break;
            }
            case COUNTER_TURN: {
                e.sound(player, 1, e.anchor, 0.7f);
                break;
            }
            case WORK_WATCHER: {
                e.emit(player, ManifestationForm.LEANING, e.anchor, e.height, e.yaw, 1000, 1.0f);
                e.expires = 1400;
                break;
            }
            case RETREATING_PEEK: {
                e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 450, 1.0f);
                break;
            }
            case FUTURE_RECORD: {
                e.edit(player, 5, e.anchor, 400);
                e.expires = 4000;
                break;
            }
            case DOUBLE_ROOM: 
            case MISSING_MIDDLE: 
            case FALSE_FLOOR: {
                if (type == EncounterType.FALSE_FLOOR) {
                    e.anchor = player.position().reverse(e.direction.lambda$static$1(2.5));
                }
                e.edit(player, type == EncounterType.DOUBLE_ROOM ? 8 : (type == EncounterType.MISSING_MIDDLE ? 10 : 12), e.anchor, 700);
                e.expires = 720;
                break;
            }
            case LATE_COLOR: {
                e.color(player, 0);
                e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 400, 1.0f);
                break;
            }
            case TURNING_RECORD: {
                e.edit(player, 11, player.position(), 700);
                e.expires = 720;
                break;
            }
            case REPEATED_RECORD: {
                e.edit(player, 14, e.anchor, 650);
                e.expires = 700;
                break;
            }
            case CLOSING_DOOR: {
                if (o.door == null) {
                    return null;
                }
                e.anchor = Vec3.z((Vec3i)o.door);
                if (e.closeDoor(player, o.door)) break;
                return null;
            }
            case RETURNED_BLOCK: {
                if (o.broken == null || o.brokenState == null || !player.level().getBlockState(o.broken).isSolidRender()) {
                    return null;
                }
                if (!WorldEditJournal.get(player.serverLevel()).change(player, o.broken, o.brokenState, 300, true)) {
                    return null;
                }
                SoundType material = o.brokenState.getSoundType((LevelReader)player.level(), o.broken, (Entity)player);
                HorrorNetwork.worldSound(player, material.getPlaceSound(), Vec3.lambda$static$0((Vec3i)o.broken), 1.0f, material.getPitch());
                break;
            }
            case GROWING_PASSAGE: {
                e.anchor = player.position();
                e.expires = 300;
                break;
            }
            case SHIFTED_ITEM: {
                Entity entity;
                if (o.dropped == null || !((entity = player.serverLevel().lambda$new$0(o.dropped)) instanceof ItemEntity)) {
                    return null;
                }
                ItemEntity drop = (ItemEntity)entity;
                e.item = drop.getUUID();
                e.anchor = player.position();
                break;
            }
            case TOUCH: {
                e.emit(player, ManifestationForm.REACHING, e.anchor, e.height, e.yaw, 100, 1.0f);
                e.expires = 120;
                break;
            }
            case LOCKED_ROOM: {
                e.sealExits(player, 3);
                EventSounds.play(player, id, type, e.anchor, seed, 0.9f);
                e.emit(player, ManifestationForm.ARMS_SPREAD, e.anchor, e.height, e.yaw, 180, 1.0f);
                e.expires = 480;
                break;
            }
            case FALSE_EXITS: {
                Vec3 blocked = ExpansionEncounter.falseExit(player);
                if (blocked == null) {
                    return null;
                }
                e.edit(player, 7, new Vec3(blocked.x, player.getY(), blocked.z), 500);
                e.expires = 500;
                break;
            }
            case DISARM: {
                e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 800, 1.0f);
                e.packet(player, 16, 0, e.anchor, 800, 1.0f);
                e.expires = 800;
                break;
            }
            case PASSAGE_CLAIM: {
                e.placeSeal(player, BlockPos.lambda$static$0((Position)player.position().multiply(e.direction.lambda$static$1(3.0))), 430);
                e.emit(player, ManifestationForm.FIGURE, e.anchor, e.height, e.yaw, 180, 1.0f);
                e.expires = 480;
                break;
            }
            case POWER_CUT: {
                e.packet(player, 9, 0, player.position(), 110, 1.0f);
                EventSounds.play(player, id, type, player.position().multiply(e.direction.lambda$static$1(13.0)), seed, 0.35f);
                e.expires = 135;
                break;
            }
            case RECORD_STRIKE: {
                e.edit(player, 11, player.position(), 140);
                EventSounds.play(player, id, type, e.anchor, seed, 0.9f);
                e.expires = 430;
                break;
            }
            case HEAVY_SHOULDERS: {
                player.getStandingEyeHeight(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 180, 1, false, false, true));
                EventSounds.play(player, id, type, player.getEyePosition(), seed, 1.0f);
                e.expires = 200;
                break;
            }
            case ANGRY_RETURN: {
                e.emit(player, ManifestationForm.GLITCHED, e.anchor, e.height, e.yaw, 220, 1.0f);
                EventSounds.play(player, id, type, e.anchor, seed, 1.0f);
                e.expires = 450;
                break;
            }
            case BASE_SIEGE: {
                e.anchor = o.work == null ? player.position() : Vec3.lambda$static$0((Vec3i)o.work);
                e.expires = 24000;
                EventSounds.play(player, id, type, e.anchor, seed, 0.7f);
                break;
            }
            case PLAYER_DOUBLE: {
                e.expires = 360;
                break;
            }
            case LEARNED_TRICK: {
                e.expires = 1000;
                EventSounds.play(player, id, type, e.anchor, seed, 0.8f);
                e.emit(player, ManifestationForm.LEANING, e.anchor, e.height, e.yaw, 800, 1.0f);
                break;
            }
            case CONTACT: {
                e.edit(player, 8, player.position(), 600);
                EventSounds.play(player, id, type, e.anchor, seed, 0.75f);
                e.expires = 8000;
                break;
            }
        }
        return e;
    }

    public boolean tick(ServerPlayer player, EntityDirector.Session session) {
        if (player.level().dimension() != this.dimension) {
            return true;
        }
        ++this.tick;
        InteractionHistory.Observation o = InteractionHistory.get(player);
        long now = player.level().getGameTime();
        if (session.seenSource == this.id && now - session.lastSeen < 20L && this.seenAt < 0L) {
            this.seenAt = this.tick;
        }
        if (this.form != null && this.tick >= this.formUntil) {
            this.packet(player, 1, 0, this.anchor, 0, 0.0f);
            this.form = null;
        }
        if (this.form != null && this.tick % 100 == 0) {
            this.send(player, this.form);
        }
        switch (this.type) {
            case EXTRA_STEP: {
                if (this.stage == 0 && o.idle >= 3) {
                    EventSounds.replay(player, this.id, 0, player.position().multiply(this.direction.lambda$static$1(2.5)), 1.0f);
                    this.stage = 1;
                    this.expires = this.tick + 160;
                    break;
                }
                if (this.stage == 1 && o.moving > 5) {
                    this.stage = 2;
                    break;
                }
                if (this.stage != 2 || o.idle <= 2) break;
                EventSounds.replay(player, this.id, 0, player.position().multiply(player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply().lambda$static$1(2.0)), 0.8f);
                return true;
            }
            case SECOND_PACE: {
                boolean walking;
                if (o.turns > this.startedTurns) {
                    return true;
                }
                InteractionHistory.Moment past = o.past(8);
                boolean bl = walking = past != null && player.position().multiply(past.feet()).lambda$static$2() > 0.012 && o.idle < 8;
                if (walking && this.tick >= this.nextPace) {
                    EventSounds.replay(player, this.id, 0, player.position().multiply(this.direction.lambda$static$1(2.8)).lambda$static$0(-this.direction.z * 0.3, 0.0, this.direction.x * 0.3), 0.35f + 0.55f * Math.min(1.0f, (float)this.tick / 200.0f));
                    this.nextPace = this.tick + (this.stage++ % 2 == 0 ? 9 : 12);
                    break;
                }
                if (walking) break;
                this.nextPace = this.tick + 4;
                break;
            }
            case AFTER_PULSE: {
                if (this.stage != 0 || o.localStopped < this.began) break;
                this.edit(player, 1, player.position(), 600);
                EventSounds.play(player, this.id, this.type, player.position().reverse(this.direction.lambda$static$1(2.0)), this.seed, 0.85f);
                this.expires = this.tick + 620;
                ++this.stage;
                break;
            }
            case ANSWERING_BREATH: {
                if (this.stage == 0 && o.idle > 65) {
                    EventSounds.play(player, this.id, this.type, player.position().multiply(this.direction.lambda$static$1(2.0)), this.seed, 0.8f);
                    this.stage = 1;
                }
                if (this.stage == 1 && o.turns > this.startedTurns) {
                    this.packet(player, 11, 0, this.anchor, 0, 0.0f);
                    this.stage = 2;
                }
                if (this.stage == 2 && o.turns > this.startedTurns + 1) {
                    EventSounds.play(player, this.id, this.type, player.position().reverse(this.direction.lambda$static$1(3.0)), this.seed + 1L, 0.9f);
                    this.stage = 3;
                    this.expires = this.tick + 160;
                }
                if (this.stage != 3 || o.turns <= this.startedTurns + 2) break;
                this.packet(player, 11, 0, this.anchor, 0, 0.0f);
                return true;
            }
            case WALL_REPLY: {
                if (this.rhythm == null && o.taps.size() == 3 && o.taps.getLast() >= this.began) {
                    long[] taps = o.taps.stream().mapToLong(Long::longValue).toArray();
                    this.rhythm = new long[]{this.tick + 18, (long)(this.tick + 18) + taps[1] - taps[0], (long)(this.tick + 18) + taps[2] - taps[0]};
                    this.anchor = Vec3.lambda$static$0((Vec3i)o.tapped).reverse(this.direction.lambda$static$1(2.0));
                    this.expires = (int)this.rhythm[2] + 100;
                }
                if (this.rhythm == null) break;
                for (int beat = 0; beat < this.rhythm.length; ++beat) {
                    if ((long)this.tick != this.rhythm[beat]) continue;
                    EventSounds.replay(player, this.id, 2 + beat, this.anchor, 0.9f);
                }
                break;
            }
            case WRONG_DISTANCE: {
                if (this.tick != 95) break;
                this.packet(player, 11, 0, this.anchor, 0, 0.0f);
                this.voice(player, PresenceCue.DATA_BREATH, player.getEyePosition().reverse(this.direction), 0.9f);
                break;
            }
            case DOOR_HAND: {
                if (this.tick <= 180 || this.tick % 5 != 0 || this.form == null) break;
                this.anchor = this.anchor.reverse(this.direction.lambda$static$1(0.06));
                this.emit(player, ManifestationForm.HAND, this.anchor, 1.4f, this.yaw, 40, 1.0f);
                break;
            }
            case BACK_TURN: {
                if (this.seenAt < 0L || this.stage != 0 || AnomalyPlacement.inView(player, this.anchor, this.height)) break;
                this.edit(player, 4, this.anchor, 1);
                this.emit(player, ManifestationForm.BACK_LOOK, this.anchor, this.height, this.yaw + 180.0f, 500, 1.0f);
                this.stage = 1;
                this.expires = this.tick + 480;
                break;
            }
            case EXTRA_JOINTS: {
                if (this.tick != 110) break;
                this.anchor = this.anchor.lambda$static$0(1.7, 0.2, 1.0);
                this.emit(player, ManifestationForm.HAND, this.anchor, 2.2f, this.yaw + 45.0f, 180, 1.0f);
                break;
            }
            case RISING_HEIGHT: {
                if (this.stage != 0 || o.fullScans < this.startedFull + 2) break;
                this.emit(player, ManifestationForm.FIGURE, this.anchor, Math.min(this.height, 4.3f), this.yaw, 260, 1.0f);
                this.stage = 1;
                this.expires = this.tick + 220;
                break;
            }
            case COUNTER_TURN: {
                AnomalyPlacement.Spot spot;
                if (this.stage == 0 && o.turns > this.startedTurns && (spot = AnomalyPlacement.find(player, new Random(this.seed + (long)this.tick), 8.0, 15.0, 0.0, 20.0, false)) != null) {
                    this.anchor = spot.feet();
                    this.height = spot.height();
                    this.yaw = spot.yaw();
                    this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 180, 1.0f);
                    this.stage = 1;
                }
                if (this.stage != 1 || this.tick % 5 != 0) break;
                Vec3 next = this.anchor.reverse(player.position().multiply(this.anchor).multiply(1.0, 0.0, 1.0).multiply().lambda$static$1(0.3));
                if (AnomalyPlacement.fitHeight((Level)player.serverLevel(), next, this.height) > 0.0f) {
                    this.anchor = next;
                    this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 60, 1.0f);
                }
                if (!(this.anchor.lengthSqr(player.position()) < 20.0)) break;
                return true;
            }
            case WORK_WATCHER: {
                boolean busy;
                boolean bl = busy = player.containerMenu != player.inventoryMenu || now - o.workedAt < 40L;
                if (busy && this.stage == 0) {
                    this.formUntil = this.tick + 200;
                    this.expires = this.tick + 300;
                    break;
                }
                if (this.tick <= 80 || this.stage != 0) break;
                this.expires = this.tick + 50;
                this.stage = 1;
                break;
            }
            case RETREATING_PEEK: {
                if (!(player.position().lengthSqr(this.anchor) < 36.0) || this.tick % 5 != 0) break;
                Vec3 next = this.anchor.reverse(this.anchor.multiply(player.position()).multiply(1.0, 0.0, 1.0).multiply().lambda$static$1(1.1));
                float fit = AnomalyPlacement.fitHeight((Level)player.serverLevel(), next, this.height);
                if (fit == 0.0f) {
                    return true;
                }
                this.anchor = next;
                this.emit(player, ManifestationForm.FIGURE, this.anchor, fit, this.yaw, 60, 1.0f);
                break;
            }
            case FUTURE_RECORD: {
                if (this.tick == 410) {
                    this.packet(player, 1, 1, this.anchor, 0, 0.0f);
                }
                if (this.tick <= 2400 || this.stage != 0 || !(player.position().lengthSqr(this.anchor) < 784.0)) break;
                this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 300, 1.0f);
                this.stage = 1;
                this.expires = this.tick + 310;
                break;
            }
            case ROUTE_EDIT: {
                if (this.stage != 0 || this.tick <= 80 || o.fullScans <= this.startedFull) break;
                Vec3 alternate = ExpansionEncounter.falseExit(player, this.anchor);
                if (alternate != null) {
                    this.edit(player, 7, new Vec3(alternate.x, player.getY(), alternate.z), 500);
                }
                this.stage = 1;
                break;
            }
            case LATE_COLOR: {
                if (this.seenAt >= 0L && this.stage == 0) {
                    this.form = null;
                    this.packet(player, 1, 0, this.anchor, 0, 0.0f);
                    this.stage = 1;
                    this.expires = this.tick + 190;
                }
                if (this.stage != 1 || (long)this.tick - this.seenAt < 20L) break;
                this.color(player, 1);
                this.stage = 2;
                break;
            }
            case CLOSING_DOOR: {
                if (this.tick != 120 || o.door == null) break;
                this.closeDoor(player, o.door);
                break;
            }
            case EMPTY_NICHE: {
                if (this.stage != 0 || this.tick < 40 || !this.nicheUnseen(player)) break;
                this.openNiche(player);
                this.stage = 1;
                break;
            }
            case GROWING_PASSAGE: {
                if (this.tick % 35 != 0 || this.tick > 210) break;
                Vec3 behind = player.position().multiply(this.direction.lambda$static$1((double)(3 + this.stage)));
                this.placeSeal(player, BlockPos.lambda$static$0((Position)behind), 300);
                ++this.stage;
                break;
            }
            case SHIFTED_ITEM: {
                Entity entity;
                if (this.tick != 50 && this.tick != 150 || !((entity = player.serverLevel().lambda$new$0(this.item)) instanceof ItemEntity)) break;
                ItemEntity drop = (ItemEntity)entity;
                Vec3 at = player.position().reverse(player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply().lambda$static$1(3.0));
                AnomalyPlacement.Spot floor = EchoPlacement.find((Level)player.serverLevel(), at.lambda$static$0(0.0, 1.0, 0.0));
                if (floor == null) break;
                drop.lambda$checkFallDamage$1(floor.feet().lambda$static$0(0.0, 0.15, 0.0));
                drop.setDeltaMovement(Vec3.ZERO);
                break;
            }
            case TOUCH: {
                if (this.tick != 45) break;
                Vec3 forward = player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
                AnomalyPlacement.Spot landing = EchoPlacement.find((Level)player.serverLevel(), player.position().reverse(forward.lambda$static$1(0.8)).lambda$static$0(0.0, 0.2, 0.0));
                if (landing == null || !(Math.abs(landing.feet().y - player.getY()) < 0.4)) break;
                player.getRemoveItemSound(forward.x * 0.18, 0.03, forward.z * 0.18);
                player.hurtMarked = true;
                break;
            }
            case LOCKED_ROOM: 
            case FALSE_EXITS: {
                if (this.tick != 100) break;
                this.startChase(player);
                break;
            }
            case DISARM: {
                if (this.stage == 0 && this.seenAt >= 0L && (long)this.tick - this.seenAt >= 6L) {
                    AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, new Random(this.seed + (long)this.tick), 2.5, 4.5, 120.0, 160.0, false);
                    if (spot == null) {
                        return true;
                    }
                    if (!ScannerRecovery.disarm(player, spot.feet().lambda$static$0(0.0, 0.15, 0.0), 480)) {
                        return true;
                    }
                    this.form = null;
                    this.packet(player, 1, 0, this.anchor, 0, 0.0f);
                    EventSounds.play(player, this.id, this.type, this.anchor, this.seed, 0.9f);
                    this.stage = 1;
                    this.expires = this.tick + 500;
                }
                if (this.stage != 1 || ScannerRecovery.isDisarmed(player)) break;
                return true;
            }
            case PASSAGE_CLAIM: {
                if (this.tick != 95) break;
                this.startChase(player);
                break;
            }
            case POWER_CUT: {
                if (this.tick > 110 || this.tick % 4 != 0) break;
                EventSounds.move(player, this.id, player.getEyePosition().multiply(this.direction.lambda$static$1(13.0 - (double)(12 * this.tick) / 110.0)), 0.35f + 0.65f * (float)this.tick / 110.0f);
                break;
            }
            case RECORD_STRIKE: {
                if (this.tick != 90) break;
                this.startChase(player);
                break;
            }
            case HEAVY_SHOULDERS: {
                if (o.resets <= this.startedResets && o.fullScans < this.startedFull + 2) break;
                player.lambda$createEquipmentSlotAccess$10(MobEffects.MOVEMENT_SLOWDOWN);
                this.sound(player, 3, player.position(), 0.5f);
                return true;
            }
            case ANGRY_RETURN: {
                if (this.stage == 0 && o.fullScans >= this.startedFull + 2) {
                    this.startChase(player);
                    this.stage = 1;
                }
                if (this.tick != 150 || this.stage != 0) break;
                this.startChase(player);
                break;
            }
            case BASE_SIEGE: {
                this.siege(player, o);
                break;
            }
            case PLAYER_DOUBLE: {
                this.doublePlayer(player, o);
                break;
            }
            case LEARNED_TRICK: {
                if (this.stage != 0 || this.tick <= 20 || !(this.learned == 0 && o.resets > this.startedResets || this.learned == 1 && o.doors > this.startedDoors) && (this.learned != 2 || o.placed <= this.startedPlacements)) break;
                if (this.learned == 0) {
                    this.edit(player, 5, this.anchor, 500);
                } else if (this.learned == 1 && o.door != null) {
                    BlockState state = player.level().getBlockState(o.door);
                    if (state.getMenuProvider() instanceof DoorBlock) {
                        this.setDoor(player, o.door, (Boolean)state.makeNeighbourValues((Property)DoorBlock.OPEN) == false);
                    }
                } else {
                    Vec3 side = player.position().lambda$static$0(-this.direction.z * 3.0, 0.0, this.direction.x * 3.0);
                    AnomalyPlacement.Spot fit = EchoPlacement.find((Level)player.serverLevel(), side.lambda$static$0(0.0, 1.0, 0.0));
                    if (fit != null) {
                        this.emit(player, ManifestationForm.HEADLESS, fit.feet(), fit.height(), AnomalyPlacement.facingYaw(fit.feet(), player.position()), 400, 1.0f);
                    }
                }
                EventSounds.play(player, this.id, this.type, this.anchor, this.seed + 1L, 1.0f);
                this.stage = 1;
                this.expires = this.tick + 500;
                break;
            }
            case CONTACT: {
                this.contact(player, o);
                break;
            }
        }
        return this.finished || this.tick >= this.expires || this.chase != null && this.chase.isRemoved();
    }

    private void siege(ServerPlayer player, InteractionHistory.Observation o) {
        AnomalyPlacement.Spot spot;
        if (player.position().lengthSqr(this.anchor) > 4900.0) {
            this.finished = true;
            return;
        }
        if ((this.tick == 1200 || this.tick == 4800 || this.tick == 8400) && (spot = AnomalyPlacement.find(player, new Random(this.seed + (long)this.tick), 12.0, 20.0, 90.0, 100.0, false)) != null) {
            this.emit(player, ManifestationForm.LEANING, spot.feet(), spot.height(), spot.yaw(), 200, 1.0f);
        }
        if (this.tick % 2400 == 300) {
            EventSounds.play(player, this.id, EncounterType.BASE_SIEGE, this.anchor, this.seed + (long)this.tick, 0.85f);
        }
        if (this.tick == 12000) {
            this.sealExits(player, 1);
            this.stage = 1;
        }
        if (this.stage == 1 && !this.seals.isEmpty() && this.seals.stream().allMatch(pos -> {
            BlockState s = player.level().getBlockState(pos);
            return s.isSolidRender() || s.getMenuProvider() instanceof DoorBlock && (Boolean)s.makeNeighbourValues((Property)DoorBlock.OPEN) != false;
        })) {
            this.finished = true;
            return;
        }
        if (this.tick == 18000) {
            EventSounds.play(player, this.id, EncounterType.ANGRY_RETURN, this.anchor, this.seed + (long)this.tick, 1.0f);
            this.sealExits(player, 3);
            this.startChase(player);
            this.stage = 2;
        }
    }

    private void doublePlayer(ServerPlayer player, InteractionHistory.Observation o) {
        AnomalyPlacement.Spot fit;
        InteractionHistory.Moment previous;
        if (this.tick % 4 != 0) {
            return;
        }
        int delay = Math.max(0, 100 - this.tick / 3);
        InteractionHistory.Moment past = o.past(delay);
        if (past == null) {
            return;
        }
        Vec3 at = past.feet().lambda$static$0(-this.direction.z * 4.0, 0.0, this.direction.x * 4.0);
        if (this.tick > 260 && (previous = o.past(10)) != null) {
            at = player.position().reverse(player.position().multiply(previous.feet()).lambda$static$1(2.0)).lambda$static$0(-this.direction.z * 4.0, 0.0, this.direction.x * 4.0);
        }
        if ((fit = EchoPlacement.find((Level)player.serverLevel(), at.lambda$static$0(0.0, 1.0, 0.0))) != null) {
            this.emit(player, ManifestationForm.FIGURE, fit.feet(), fit.height(), past.yaw(), 25, 1.0f);
        }
        if (this.tick == 328) {
            this.placeSeal(player, BlockPos.lambda$static$0((Position)player.position().reverse(this.direction.lambda$static$1(3.0))), 100);
        }
    }

    private void contact(ServerPlayer player, InteractionHistory.Observation o) {
        if (this.tick == 1200) {
            this.edit(player, 8, player.position(), 650);
            EventSounds.play(player, this.id, EncounterType.CONTACT, this.anchor, this.seed + (long)this.tick, 0.9f);
        }
        if (this.tick == 2600) {
            if (o.door != null) {
                this.closeDoor(player, o.door);
            } else {
                this.sound(player, 0, player.position().multiply(this.direction.lambda$static$1(5.0)), 0.7f);
            }
        }
        if (this.tick == 4000) {
            AnomalyPlacement.Spot spot = AnomalyPlacement.find(player, new Random(this.seed), 3.0, 5.0, 0.0, 20.0, false);
            if (spot == null) {
                this.finished = true;
                return;
            }
            this.anchor = spot.feet();
            this.height = spot.height();
            this.yaw = spot.yaw();
            this.direction = player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
            this.emit(player, ManifestationForm.FIGURE, this.anchor, this.height, this.yaw, 400, 1.0f);
            this.startedFull = o.fullScans;
            this.stage = 1;
        }
        if (this.stage == 1) {
            if (player.position().multiply(this.anchor).lambda$static$0(this.direction) > 1.0) {
                this.finished = true;
                return;
            }
            if (o.fullScans > this.startedFull + 1 || this.tick > 4050 && o.idle > 50) {
                this.startChase(player);
                this.stage = 2;
                this.expires = this.tick + 320;
            }
        }
    }

    private boolean closeDoor(ServerPlayer player, BlockPos door) {
        return this.setDoor(player, door, false);
    }

    private boolean setDoor(ServerPlayer player, BlockPos door, boolean open) {
        BlockState state = player.level().getBlockState(door);
        if (!(state.getMenuProvider() instanceof DoorBlock)) {
            return false;
        }
        BlockPos bottom = state.makeNeighbourValues((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? door.below() : door;
        ArrayList<WorldEditJournal.Change> edits = new ArrayList<WorldEditJournal.Change>();
        for (int i = 0; i < 2; ++i) {
            BlockPos pos = bottom.north(i);
            BlockState part = player.level().getBlockState(pos);
            if (!(part.getMenuProvider() instanceof DoorBlock)) continue;
            edits.add(new WorldEditJournal.Change(pos, (BlockState)part.lambda$codec$0((Property)DoorBlock.OPEN, (Comparable)Boolean.valueOf(open)), false));
        }
        int duration = this.type == EncounterType.BASE_SIEGE ? Math.max(300, this.expires - this.tick + 100) : 300;
        int result = WorldEditJournal.get(player.serverLevel()).batch(player, edits, duration);
        if (result > 0) {
            DoorBlock doorBlock = (DoorBlock)state.getMenuProvider();
            HorrorNetwork.worldSound(player, open ? doorBlock.isWoodenDoor().doorOpen() : doorBlock.isWoodenDoor().doorClose(), Vec3.lambda$static$0((Vec3i)bottom), 1.0f, 1.0f);
        }
        return result > 0;
    }

    private void sealExits(ServerPlayer player, int count) {
        int found = 0;
        block0: for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int distance = 2; distance <= 8 && found < count; ++distance) {
                boolean narrow;
                BlockPos pos = player.blockPosition().lambda$offsetCodec$3(d, distance);
                BlockState block = player.level().getBlockState(pos);
                if (block.getMenuProvider() instanceof DoorBlock) {
                    if (!this.closeDoor(player, pos)) continue block0;
                    ++found;
                    this.seals.add(pos);
                    continue block0;
                }
                Direction side = d.getClockWise();
                boolean bl = narrow = !player.level().getBlockState(pos.lambda$offsetCodec$3(side)).getCollisionShape((BlockGetter)player.level(), pos.lambda$offsetCodec$3(side)).calculateFace() && !player.level().getBlockState(pos.lambda$offsetCodec$3(side.getOpposite())).getCollisionShape((BlockGetter)player.level(), pos.lambda$offsetCodec$3(side.getOpposite())).calculateFace();
                if (!narrow || !block.isSolidRender()) continue;
                this.placeSeal(player, pos, Math.min(24000, this.expires + 60));
                ++found;
                continue block0;
            }
        }
        if (found == 0) {
            Vec3 behind = player.position().multiply(this.direction.lambda$static$1(3.0));
            this.placeSeal(player, BlockPos.lambda$static$0((Position)behind), Math.min(24000, this.expires + 60));
        }
    }

    private void placeSeal(ServerPlayer player, BlockPos pos, int duration) {
        List<WorldEditJournal.Change> changes = List.of(new WorldEditJournal.Change(pos, ((GhostBlock)((Object)ModGhostBlocks.BRITTLE.get())).defaultBlockState(), false), new WorldEditJournal.Change(pos.above(), ((GhostBlock)((Object)ModGhostBlocks.BRITTLE.get())).defaultBlockState(), false));
        if (player.level().getBlockState(pos).isSolidRender() && player.level().getBlockState(pos.above()).isSolidRender() && !player.level().getBlockState(pos.below()).getCollisionShape((BlockGetter)player.level(), pos.below()).calculateFace() && WorldEditJournal.get(player.serverLevel()).batch(player, changes, duration) > 0) {
            this.seals.add(pos);
            this.seals.add(pos.above());
            SoundType material = player.level().getBlockState(pos).getSoundType((LevelReader)player.level(), pos, (Entity)player);
            HorrorNetwork.worldSound(player, material.getPlaceSound(), Vec3.lambda$static$0((Vec3i)pos), 1.0f, material.getPitch());
        }
    }

    private void startChase(ServerPlayer player) {
        AnomalyPlacement.Spot spot;
        if (this.chase != null || !((Boolean)HorrorConfig.CHASES.get()).booleanValue()) {
            return;
        }
        AnomalyPlacement.Spot spot2 = spot = (this.type == EncounterType.RECORD_STRIKE || this.type == EncounterType.ANGRY_RETURN) && this.recalled != null ? EchoPlacement.find((Level)player.serverLevel(), this.anchor.lambda$static$0(0.0, 1.0, 0.0)) : null;
        if (spot == null && this.type == EncounterType.PASSAGE_CLAIM && AnomalyPlacement.fitHeight((Level)player.serverLevel(), this.anchor, 4.65) > 0.0f) {
            spot = new AnomalyPlacement.Spot(this.anchor, AnomalyPlacement.fitHeight((Level)player.serverLevel(), this.anchor, 4.65), this.yaw);
        }
        if (spot == null) {
            spot = AnomalyPlacement.find(player, new Random(this.seed + (long)this.tick), 5.0, 10.0, 0.0, 100.0, false);
        }
        if (spot == null) {
            return;
        }
        this.form = null;
        this.chase = (AnomalyEntity)((EntityType)ModAnomalies.ENTITY.get()).lambda$appendCustomNameConfig$2((Level)player.serverLevel());
        if (this.chase == null) {
            return;
        }
        this.chase.lambda$checkFallDamage$1(spot.feet());
        this.chase.begin(player, this.id, this.type != EncounterType.BASE_SIEGE);
        player.serverLevel().addFreshEntity((Entity)this.chase);
    }

    private void emit(ServerPlayer player, ManifestationForm shape, Vec3 at, float height, float yaw, int duration, float density) {
        this.form = new Manifestation(this.id, shape, at.x, at.y, at.z, yaw, height, Math.min(2400, Math.max(1, duration)), this.seed, density);
        this.formUntil = this.tick + duration;
        this.send(player, this.form);
    }

    private void send(ServerPlayer player, Manifestation form) {
        HorrorNetwork.send(player, HorrorMessage.manifestation(form));
    }

    private void color(ServerPlayer player, int color) {
        this.packet(player, 10, color, this.anchor, 0, 1.0f);
    }

    private void edit(ServerPlayer player, int kind, Vec3 at, int duration) {
        HorrorNetwork.send(player, new HorrorMessage(8, this.id, kind, at.x, at.y, at.z, kind == 11 ? (float)this.previousSource : this.yaw, this.height, duration, this.seed, 1.0f));
    }

    private void sound(ServerPlayer player, int kind, Vec3 at, float strength) {
        this.packet(player, 4, kind, at, 0, strength);
    }

    private void voice(ServerPlayer player, PresenceCue cue, Vec3 at, float strength) {
        this.sound(player, cue.code(), at, strength);
    }

    private void packet(ServerPlayer player, int action, int kind, Vec3 at, int duration, float strength) {
        HorrorNetwork.send(player, new HorrorMessage(action, this.id, kind, at.x, at.y, at.z, 0.0f, 1.0f, duration, this.seed + (long)this.tick, strength));
    }

    public void cancel(ServerPlayer player) {
        if (this.chase != null && !this.chase.isRemoved()) {
            this.chase.finish(player);
        }
        for (int source : this.sources) {
            HorrorNetwork.send(player, new HorrorMessage(1, source, 0, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 0.0f));
        }
        ServerLevel original = player.server.getLevel(this.dimension);
        if (original != null) {
            WorldEditJournal.get(original).restore(original, player.getUUID(), true);
        }
        if (this.type == EncounterType.DISARM) {
            ScannerRecovery.recoverDisarmed(player);
        }
        if (this.type == EncounterType.HEAVY_SHOULDERS) {
            player.lambda$createEquipmentSlotAccess$10(MobEffects.MOVEMENT_SLOWDOWN);
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public boolean owns(int source, ServerPlayer player) {
        if (!this.sources.contains(source)) return false;
        Vec3 vec3 = player.position();
        Vec3 vec32 = this.form == null ? this.anchor : new Vec3(this.form.x(), this.form.y(), this.form.z());
        if (!(vec3.lengthSqr(vec32) < 1225.0)) return false;
        return true;
    }

    public Manifestation manifestation() {
        return this.form;
    }

    public Manifestation recordedForm(ServerPlayer player) {
        return this.chase == null ? this.form : new Manifestation(this.id, ManifestationForm.FIGURE, this.chase.getX(), this.chase.getY(), this.chase.getZ(), AnomalyPlacement.facingYaw(this.chase.position(), player.position()), this.chase.bodyHeight(), 100, this.seed, 1.0f);
    }

    public int stage() {
        return this.stage;
    }

    public void disarmHit(int source) {
        if (this.type == EncounterType.DISARM && this.id == source && this.stage == 0 && this.seenAt < 0L) {
            this.seenAt = this.tick;
        }
    }

    private static BlockHitResult wall(ServerPlayer player) {
        BlockHitResult hit = player.level().lambda$isBlockInLine$0(new ClipContext(player.getEyePosition(), player.getEyePosition().reverse(player.getLookAngle().lambda$static$1(16.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection().getAxis() != Direction.Axis.Y ? hit : null;
    }

    private static Vec3 falseExit(ServerPlayer player) {
        return ExpansionEncounter.falseExit(player, null);
    }

    private static Vec3 falseExit(ServerPlayer player, Vec3 exclude) {
        Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0).multiply();
        for (double degrees : new double[]{45.0, -45.0, 80.0, -80.0, 120.0, -120.0, 180.0, 0.0}) {
            double angle = Math.toRadians(degrees);
            Vec3 d = new Vec3(look.x * Math.cos(angle) - look.z * Math.sin(angle), 0.0, look.x * Math.sin(angle) + look.z * Math.cos(angle));
            BlockHitResult hit = player.level().lambda$isBlockInLine$0(new ClipContext(player.getEyePosition(), player.getEyePosition().reverse(d.lambda$static$1(14.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player));
            if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection().getAxis() == Direction.Axis.Y || !(hit.getLocation().lengthSqr(player.position()) > 4.0) || exclude != null && !(hit.getLocation().lengthSqr(exclude) > 16.0)) continue;
            return hit.getLocation().multiply(d.lambda$static$1(0.02));
        }
        return null;
    }

    private void openNiche(ServerPlayer player) {
        BlockHitResult hit = this.nicheTarget;
        if (hit == null) {
            return;
        }
        ArrayList<WorldEditJournal.Change> changes = new ArrayList<WorldEditJournal.Change>();
        LinkedHashMap<BlockPos, BlockState> before = new LinkedHashMap<BlockPos, BlockState>();
        for (int y = 0; y < 5; ++y) {
            for (int width = 0; width < 2; ++width) {
                BlockPos pos = new BlockPos(hit.getBlockPos().setX() + (hit.getDirection().getAxis() == Direction.Axis.Z ? width : 0), this.nicheFloor + y, hit.getBlockPos().getZ() + (hit.getDirection().getAxis() == Direction.Axis.X ? width : 0));
                before.put(pos, player.level().getBlockState(pos));
                changes.add(new WorldEditJournal.Change(pos, Blocks.AIR.defaultBlockState(), false));
            }
        }
        if (WorldEditJournal.get(player.serverLevel()).batch(player, changes, 800) == 0) {
            return;
        }
        List<BlockPos> removed = before.entrySet().stream().filter(e -> !((BlockState)e.getValue()).isSolidRender() && player.level().getBlockState((BlockPos)e.getKey()).isSolidRender()).map(Map.Entry::getKey).toList();
        if (!removed.isEmpty()) {
            HorrorNetwork.erasedBlocks(player, this.id, removed, 800);
            BlockPos at = removed.get(0);
            SoundType material = ((BlockState)before.get(at)).getSoundType((LevelReader)player.level(), at, (Entity)player);
            HorrorNetwork.worldSound(player, material.getBreakSound(), Vec3.lambda$static$0((Vec3i)at), 1.0f, material.getPitch());
        }
    }

    private boolean nicheUnseen(ServerPlayer player) {
        if (this.nicheTarget == null) {
            return false;
        }
        BlockPos p = this.nicheTarget.getBlockPos();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        int widthX = this.nicheTarget.getDirection().getAxis() == Direction.Axis.Z ? 2 : 1;
        int widthZ = this.nicheTarget.getDirection().getAxis() == Direction.Axis.X ? 2 : 1;
        for (int x : new int[]{0, widthX}) {
            for (int y : new int[]{0, 5}) {
                for (int z : new int[]{0, widthZ}) {
                    Vec3 vec3 = new Vec3((double)(p.setX() + x), (double)(this.nicheFloor + y), (double)(p.getZ() + z));
                    if (!(vec3.multiply(eye).lambda$static$0(look) > 0.0)) continue;
                    return false;
                }
            }
        }
        return true;
    }

    private static BlockPos bed(ServerPlayer player) {
        BlockPos base = player.blockPosition();
        for (int x = -7; x <= 7; ++x) {
            for (int z = -7; z <= 7; ++z) {
                for (int y = -2; y <= 2; ++y) {
                    BlockPos pos = base.distToCenterSqr(x, y, z);
                    if (!(player.level().getBlockState(pos).getMenuProvider() instanceof BedBlock)) continue;
                    return pos;
                }
            }
        }
        return null;
    }
}

