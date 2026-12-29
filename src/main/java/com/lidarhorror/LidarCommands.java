package com.lidarhorror;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.Collection;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class LidarCommands {
    private static final String MODE_OBJECTIVE = "lidar_mode";
    private static final String SCAN_OBJECTIVE = "lidar_scan";
    private static final String PATTERN_OBJECTIVE = "lidar_pattern";
    private static final String AUTH_OBJECTIVE = "lidar_auth";
    private static final String SETTINGS_OBJECTIVE = "lidar_settings";
    private static final PermissionProviderCheck<CommandSourceStack> GAMEMASTER =
        new PermissionProviderCheck<>(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));

    public void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal("lidar").requires(GAMEMASTER)
            .executes(ctx -> toggleMode(ctx.getSource().getEntity(), ctx.getSource()))
            .then(literal("help").executes(ctx -> {
                for (String line : new String[]{"help", "enable", "modes", "server"}) {
                    ctx.getSource().sendSuccess(() -> Component.translatable("help.lidar." + line), false);
                }
                return 1;
            }))
            .then(literal("on")
                .executes(ctx -> setMode(ctx.getSource().getEntity(), ctx.getSource(), true))
                .then(argument("targets", EntityArgument.entities())
                    .requires(GAMEMASTER)
                    .executes(ctx -> setModes(EntityArgument.getEntities(ctx, "targets"), ctx.getSource(), true))))
            .then(literal("off")
                .executes(ctx -> setMode(ctx.getSource().getEntity(), ctx.getSource(), false))
                .then(argument("targets", EntityArgument.entities())
                    .requires(GAMEMASTER)
                    .executes(ctx -> setModes(EntityArgument.getEntities(ctx, "targets"), ctx.getSource(), false))))
            .then(literal("mode")
                .then(literal("blocks").executes(ctx -> setScanMode(ctx.getSource(), 0)))
                .then(literal("entities").executes(ctx -> setScanMode(ctx.getSource(), 1)))
                .then(literal("all").executes(ctx -> setScanMode(ctx.getSource(), 2)))
                .then(literal("precision").executes(ctx -> setPattern(ctx.getSource(), 0)))
                .then(literal("spread").executes(ctx -> setPattern(ctx.getSource(), 1)))
                .then(literal("sweep").executes(ctx -> setPattern(ctx.getSource(), 2))))
            .then(literal("pattern")
                .then(literal("precision").executes(ctx -> setPattern(ctx.getSource(), 0)))
                .then(literal("spread").executes(ctx -> setPattern(ctx.getSource(), 1)))
                .then(literal("sweep").executes(ctx -> setPattern(ctx.getSource(), 2))))
            .then(literal("setlobby")
                .requires(GAMEMASTER)
                .then(argument("x", IntegerArgument.integer())
                    .then(argument("y", IntegerArgument.integer())
                        .then(argument("z", IntegerArgument.integer())
                            .executes(ctx -> {
                                BlockPos position = new BlockPos(IntegerArgument.getInteger(ctx, "x"), IntegerArgument.getInteger(ctx, "y"), IntegerArgument.getInteger(ctx, "z"));
                                setPersistent(ctx.getSource().getServer(), "lobby_x", position.getX());
                                setPersistent(ctx.getSource().getServer(), "lobby_y", position.getY());
                                setPersistent(ctx.getSource().getServer(), "lobby_z", position.getZ());
                                ctx.getSource().sendSuccess(() -> Component.literal("LiDAR lobby set to " + position.toShortString()), true);
                                return 1;
                            })))))
            .then(literal("minplayers")
                .requires(GAMEMASTER)
                .then(argument("count", IntegerArgument.integer(1, 100))
                    .executes(ctx -> {
                        int minimum = IntegerArgument.getInteger(ctx, "count");
                        setPersistent(ctx.getSource().getServer(), "minimum", minimum);
                        ctx.getSource().sendSuccess(() -> Component.literal("LiDAR minimum players: " + minimum), true);
                        return minimum;
                    })))
            .then(literal("start").requires(GAMEMASTER).executes(ctx -> {
                if (!LidarBuild.DEVKIT && !serverKeyConfigured(ctx.getSource().getServer())) {
                    ctx.getSource().sendFailure(Component.literal("LiDAR is disabled: this server has no configured server key."));
                    return 0;
                }
                int online = ctx.getSource().getServer().getPlayerList().getPlayers().size();
                int minimum = getPersistent(ctx.getSource().getServer(), "minimum", LidarBuild.DEVKIT ? 1 : 2);
                if (online < minimum) {
                    ctx.getSource().sendFailure(Component.literal("LiDAR needs " + minimum + " players; " + online + " are online."));
                    return 0;
                }
                setPersistent(ctx.getSource().getServer(), "running", 1);
                for (ServerPlayer player : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                    boolean permitted = LidarBuild.DEVKIT || isAuthorized(player);
                    if (permitted) setScore(ctx.getSource().getServer(), player, MODE_OBJECTIVE, 1);
                    LidarNetwork.sendModeState(player, permitted);
                    if (player != ctx.getSource().getEntity()) player.sendSystemMessage(Component.translatable("message.lidar.round_started"));
                }
                ctx.getSource().sendSuccess(() -> Component.translatable("message.lidar.round_started"), false);
                return 1;
            }))
            .then(literal("stop").requires(GAMEMASTER).executes(ctx -> {
                setPersistent(ctx.getSource().getServer(), "running", 0);
                for (ServerPlayer player : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                    setScore(ctx.getSource().getServer(), player, MODE_OBJECTIVE, 0);
                    LidarNetwork.sendModeState(player, false);
                    if (player != ctx.getSource().getEntity()) player.sendSystemMessage(Component.translatable("message.lidar.round_stopped"));
                }
                ctx.getSource().sendSuccess(() -> Component.translatable("message.lidar.round_stopped"), false);
                return 1;
            }))
            .then(literal("status").executes(ctx -> {
                MinecraftServer server = ctx.getSource().getServer();
                BlockPos place = getLobby(server);
                int minimum = getPersistent(server, "minimum", LidarBuild.DEVKIT ? 1 : 2);
                boolean running = getPersistent(server, "running", 0) != 0;
                String lobbyText = place == null ? "not set" : place.toShortString();
                ctx.getSource().sendSuccess(() -> Component.literal("LiDAR: " + (running ? "running" : "stopped") + "; players " + server.getPlayerList().getPlayers().size() + "/" + minimum + "; lobby " + lobbyText), false);
                return 1;
            }))
            .then(literal("scare")
                .requires(GAMEMASTER)
                .then(argument("targets", EntityArgument.entities())
                    .executes(ctx -> {
                        Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
                        for (Entity target : targets) {
                            if (target instanceof ServerPlayer player) {
                                LidarNetwork.sendPresenceAlert(player, 1);
                            }
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal("Scare sent to " + targets.size() + " target(s)."), true);
                        return targets.size();
                    })))
            .then(literal("buildmap").requires(GAMEMASTER).executes(ctx -> buildMap(ctx.getSource().getServer(), ctx.getSource().getEntity(), ctx.getSource()))));
    }

    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.level().getServer();
        boolean enabled = LidarBuild.DEVKIT || serverKeyConfigured(server);
        setScore(server, player, AUTH_OBJECTIVE, enabled ? 1 : 0);
        LidarNetwork.sendModeState(player, isModeEnabled(player));
        if (!enabled) player.sendSystemMessage(Component.literal("LiDAR is inactive: this server is not configured for LiDAR."));
    }

    private static boolean serverKeyConfigured(MinecraftServer server) {
        return server != null && server.isDedicatedServer() && LidarServerAuth.isVerified();
    }

    public static boolean isAuthorized(Entity entity) {
        if (LidarBuild.DEVKIT) return true;
        Objective objective = entity.level().getScoreboard().getObjective(AUTH_OBJECTIVE);
        if (objective == null) return false;
        var score = entity.level().getScoreboard().getPlayerScoreInfo(entity, objective);
        return score != null && score.value() == 1;
    }

    public static boolean isModeEnabled(Entity entity) {
        if (entity == null || (!LidarBuild.DEVKIT && !isAuthorized(entity))) return false;
        Objective objective = entity.level().getScoreboard().getObjective(MODE_OBJECTIVE);
        if (objective == null) return false;
        var score = entity.level().getScoreboard().getPlayerScoreInfo(entity, objective);
        return score != null && score.value() != 0;
    }

    private static int setScanMode(net.minecraft.commands.CommandSourceStack source, int mode) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Run this command as a player."));
            return 0;
        }
        if (!isAuthorized(player)) {
            source.sendFailure(Component.literal("LiDAR is inactive: this server is not configured for LiDAR."));
            return 0;
        }
        setScore(source.getServer(), player, SCAN_OBJECTIVE, mode);
        LidarNetwork.sendModeSwitch(player);
        String name = switch (mode) {
            case 0 -> "blocks";
            case 1 -> "entities";
            default -> "all";
        };
        String translationKey = "hud.lidar.mode." + name;
        source.sendSuccess(() -> Component.translatable("message.lidar.scan_mode", Component.translatable(translationKey)), false);
        return 1;
    }

    public static int scanMode(Entity entity) {
        if (entity == null) return 2;
        Objective objective = entity.level().getScoreboard().getObjective(SCAN_OBJECTIVE);
        if (objective == null) return 2;
        var score = entity.level().getScoreboard().getPlayerScoreInfo(entity, objective);
        return score == null ? 2 : Math.max(0, Math.min(2, score.value()));
    }

    private static int setPattern(net.minecraft.commands.CommandSourceStack source, int pattern) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Run this command as a player."));
            return 0;
        }
        if (!isAuthorized(player)) {
            source.sendFailure(Component.literal("LiDAR is inactive: this server is not configured for LiDAR."));
            return 0;
        }
        setScore(source.getServer(), player, PATTERN_OBJECTIVE, pattern);
        LidarNetwork.sendModeSwitch(player);
        String name = switch (pattern) {
            case 0 -> "precision";
            case 1 -> "spread";
            default -> "sweep";
        };
        source.sendSuccess(() -> Component.translatable("message.lidar.pattern", Component.translatable("hud.lidar.pattern." + name)), false);
        return 1;
    }

    public static int scanPattern(Entity entity) {
        if (entity == null) return 1;
        Objective objective = entity.level().getScoreboard().getObjective(PATTERN_OBJECTIVE);
        if (objective == null) return 1;
        var score = entity.level().getScoreboard().getPlayerScoreInfo(entity, objective);
        return score == null ? 1 : Math.max(0, Math.min(2, score.value()));
    }

    private static int setMode(Entity entity, net.minecraft.commands.CommandSourceStack source, boolean enabled) {
        if (entity == null) {
            source.sendFailure(Component.literal("Run this command as a player or provide targets."));
            return 0;
        }
        if (enabled && !isAuthorized(entity)) {
            source.sendFailure(Component.literal("LiDAR is inactive: this server is not configured for LiDAR."));
            return 0;
        }
        setScore(source.getServer(), entity, MODE_OBJECTIVE, enabled ? 1 : 0);
        if (entity instanceof ServerPlayer player) LidarNetwork.sendModeState(player, enabled);
        source.sendSuccess(() -> Component.literal("LiDAR " + (enabled ? "enabled" : "disabled") + " for " + entity.getName().getString() + "."), false);
        return 1;
    }

    private static int toggleMode(Entity entity, net.minecraft.commands.CommandSourceStack source) {
        if (entity == null) {
            source.sendFailure(Component.literal("Run this command as a player."));
            return 0;
        }
        return setMode(entity, source, !isModeEnabled(entity));
    }

    private static int setModes(Collection<? extends Entity> targets, net.minecraft.commands.CommandSourceStack source, boolean enabled) {
        int changed = 0;
        for (Entity entity : targets) {
            if (enabled && !isAuthorized(entity)) continue;
            setScore(source.getServer(), entity, MODE_OBJECTIVE, enabled ? 1 : 0);
            if (entity instanceof ServerPlayer player) LidarNetwork.sendModeState(player, enabled);
            changed++;
        }
        int applied = changed;
        source.sendSuccess(() -> Component.literal("LiDAR " + (enabled ? "enabled" : "disabled") + " for " + applied + " target(s)."), true);
        return changed;
    }

    private static void setScore(MinecraftServer server, Entity entity, String objectiveName, int value) {
        Objective objective = server.getScoreboard().getObjective(objectiveName);
        if (objective == null) {
            objective = server.getScoreboard().addObjective(objectiveName, ObjectiveCriteria.DUMMY, Component.literal("LiDAR"), ObjectiveCriteria.RenderType.INTEGER, false, null);
        }
        ScoreAccess score = server.getScoreboard().getOrCreatePlayerScore(entity, objective);
        score.set(value);
    }

    private static void setPersistent(MinecraftServer server, String name, int value) {
        Objective objective = getSettingsObjective(server);
        server.getScoreboard().getOrCreatePlayerScore(ScoreHolder.forNameOnly("#lidar_" + name), objective).set(value);
    }

    private static int getPersistent(MinecraftServer server, String name, int fallback) {
        Objective objective = server.getScoreboard().getObjective(SETTINGS_OBJECTIVE);
        if (objective == null) return fallback;
        var score = server.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#lidar_" + name), objective);
        return score == null ? fallback : score.value();
    }

    private static Objective getSettingsObjective(MinecraftServer server) {
        Objective objective = server.getScoreboard().getObjective(SETTINGS_OBJECTIVE);
        if (objective == null) {
            objective = server.getScoreboard().addObjective(SETTINGS_OBJECTIVE, ObjectiveCriteria.DUMMY,
                Component.literal("LiDAR settings"), ObjectiveCriteria.RenderType.INTEGER, false, null);
        }
        return objective;
    }

    private static BlockPos getLobby(MinecraftServer server) {
        int missing = Integer.MIN_VALUE;
        int x = getPersistent(server, "lobby_x", missing);
        int y = getPersistent(server, "lobby_y", missing);
        int z = getPersistent(server, "lobby_z", missing);
        return x == missing || y == missing || z == missing ? null : new BlockPos(x, y, z);
    }

    private static int buildMap(MinecraftServer server, Entity sourceEntity, net.minecraft.commands.CommandSourceStack source) {
        BlockPos lobby = getLobby(server);
        BlockPos center = lobby != null ? lobby : sourceEntity == null ? null : sourceEntity.blockPosition();
        if (center == null) {
            source.sendFailure(Component.literal("Set a lobby or run this command in the world."));
            return 0;
        }
        var level = source.getLevel();
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                level.setBlockAndUpdate(center.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.AIR.defaultBlockState());
            }
        }
        for (int x : new int[]{-8, 8}) for (int z : new int[]{-8, 8}) level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.SEA_LANTERN.defaultBlockState());
        source.sendSuccess(() -> Component.literal("LiDAR lobby map built at " + center.toShortString() + "."), true);
        return 1;
    }

}
