package com.lidarhorror;

import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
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
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.Collection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class LidarCommands {
    private static final String MODE_OBJECTIVE = "lidar_mode";
    private static final String SCAN_OBJECTIVE = "lidar_scan";
    private static final String AUTH_OBJECTIVE = "lidar_auth";
    private static final PermissionProviderCheck<CommandSourceStack> GAMEMASTER =
        new PermissionProviderCheck<>(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));
    private static boolean running;
    private static int minPlayers = 2;
    private static BlockPos lobby;

    public void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal("lidar")
            .then(literal("help").executes(ctx -> {
                for (String line : new String[]{"help", "enable", "modes", "server", "key"}) {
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
            .then(literal("key")
                .then(argument("value", StringArgument.word())
                    .executes(ctx -> authorize(ctx.getSource(), StringArgument.getString(ctx, "value")))))
            .then(literal("mode")
                .then(literal("blocks").executes(ctx -> setScanMode(ctx.getSource(), 0)))
                .then(literal("entities").executes(ctx -> setScanMode(ctx.getSource(), 1)))
                .then(literal("all").executes(ctx -> setScanMode(ctx.getSource(), 2))))
            .then(literal("setlobby")
                .requires(GAMEMASTER)
                .then(argument("x", IntegerArgument.integer())
                    .then(argument("y", IntegerArgument.integer())
                        .then(argument("z", IntegerArgument.integer())
                            .executes(ctx -> {
                                lobby = new BlockPos(IntegerArgument.getInteger(ctx, "x"), IntegerArgument.getInteger(ctx, "y"), IntegerArgument.getInteger(ctx, "z"));
                                ctx.getSource().sendSuccess(() -> Component.literal("LiDAR lobby set to " + lobby.toShortString()), true);
                                return 1;
                            })))))
            .then(literal("minplayers")
                .requires(GAMEMASTER)
                .then(argument("count", IntegerArgument.integer(1, 100))
                    .executes(ctx -> {
                        minPlayers = IntegerArgument.getInteger(ctx, "count");
                        ctx.getSource().sendSuccess(() -> Component.literal("LiDAR minimum players: " + minPlayers), true);
                        return minPlayers;
                    })))
            .then(literal("start").requires(GAMEMASTER).executes(ctx -> {
                int online = ctx.getSource().getServer().getPlayerList().getPlayers().size();
                if (online < minPlayers) {
                    ctx.getSource().sendFailure(Component.literal("LiDAR needs " + minPlayers + " players; " + online + " are online."));
                    return 0;
                }
                running = true;
                ctx.getSource().sendSuccess(() -> Component.literal("LiDAR game started."), true);
                return 1;
            }))
            .then(literal("stop").requires(GAMEMASTER).executes(ctx -> {
                running = false;
                ctx.getSource().sendSuccess(() -> Component.literal("LiDAR game stopped."), true);
                return 1;
            }))
            .then(literal("status").executes(ctx -> {
                String place = lobby == null ? "not set" : lobby.toShortString();
                ctx.getSource().sendSuccess(() -> Component.literal("LiDAR: " + (running ? "running" : "stopped") + "; players " + ctx.getSource().getServer().getPlayerList().getPlayers().size() + "/" + minPlayers + "; lobby " + place), false);
                return 1;
            }))
            .then(literal("scare")
                .requires(GAMEMASTER)
                .then(argument("targets", EntityArgument.entities())
                    .executes(ctx -> {
                        Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
                        for (Entity target : targets) {
                            if (target instanceof ServerPlayer player) {
                                player.sendSystemMessage(Component.literal("LiDAR signal lost. Something is nearby."));
                                
                            }
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal("Scare sent to " + targets.size() + " target(s)."), true);
                        return targets.size();
                    })))
            .then(literal("buildmap").requires(GAMEMASTER).executes(ctx -> buildMap(ctx.getSource().getServer(), ctx.getSource().getEntity(), ctx.getSource()))));
    }

    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (LidarBuild.DEVKIT || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!isAuthorized(player)) {
            player.sendSystemMessage(Component.literal("LiDAR server key required. Enter /lidar key <server-key> to enable scanning."));
        }
    }

    private static int authorize(net.minecraft.commands.CommandSourceStack source, String suppliedKey) {
        if (LidarBuild.DEVKIT) {
            source.sendSuccess(() -> Component.literal("LiDAR devkit does not require a server key."), false);
            return 1;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Run this command as a player."));
            return 0;
        }
        String expectedKey = System.getenv("LIDAR_SERVER_KEY");
        if (expectedKey == null || expectedKey.isBlank()) {
            source.sendFailure(Component.literal("The server owner has not configured LIDAR_SERVER_KEY."));
            return 0;
        }
        boolean matches = MessageDigest.isEqual(expectedKey.getBytes(StandardCharsets.UTF_8), suppliedKey.getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            source.sendFailure(Component.literal("LiDAR server key was not accepted."));
            return 0;
        }
        setScore(source.getServer(), player, AUTH_OBJECTIVE, 1);
        source.sendSuccess(() -> Component.literal("LiDAR server key accepted."), false);
        return 1;
    }

    public static boolean isAuthorized(Entity entity) {
        if (LidarBuild.DEVKIT) return true;
        Objective objective = entity.level().getScoreboard().getObjective(AUTH_OBJECTIVE);
        if (objective == null) return false;
        var score = entity.level().getScoreboard().getPlayerScoreInfo(entity, objective);
        return score != null && score.value() == 1;
    }

    private static int setScanMode(net.minecraft.commands.CommandSourceStack source, int mode) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Run this command as a player."));
            return 0;
        }
        if (!isAuthorized(player)) {
            source.sendFailure(Component.literal("Enter /lidar key <server-key> first."));
            return 0;
        }
        setScore(source.getServer(), player, SCAN_OBJECTIVE, mode);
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

    private static int setMode(Entity entity, net.minecraft.commands.CommandSourceStack source, boolean enabled) {
        if (entity == null) {
            source.sendFailure(Component.literal("Run this command as a player or provide targets."));
            return 0;
        }
        if (enabled && !isAuthorized(entity)) {
            source.sendFailure(Component.literal("Enter /lidar key <server-key> first."));
            return 0;
        }
        setScore(source.getServer(), entity, MODE_OBJECTIVE, enabled ? 1 : 0);
        source.sendSuccess(() -> Component.literal("LiDAR " + (enabled ? "enabled" : "disabled") + " for " + entity.getName().getString() + "."), false);
        return 1;
    }

    private static int setModes(Collection<? extends Entity> targets, net.minecraft.commands.CommandSourceStack source, boolean enabled) {
        int changed = 0;
        for (Entity entity : targets) {
            if (enabled && !isAuthorized(entity)) continue;
            setScore(source.getServer(), entity, MODE_OBJECTIVE, enabled ? 1 : 0);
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

    private static int buildMap(MinecraftServer server, Entity sourceEntity, net.minecraft.commands.CommandSourceStack source) {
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

    public static boolean running() {
        return running;
    }
}
