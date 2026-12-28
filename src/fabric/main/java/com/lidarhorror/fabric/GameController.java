package com.lidarhorror.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class GameController {
    private static final int MAX_POINTS = 512;
    private static final Map<UUID, Integer> SCAN_COUNTS = new HashMap<>();
    private static boolean running;
    private static int infection = 1;
    private static int minPlayers = 1;
    private static long nextStage;
    private static ServerLevel lobbyWorld;
    private static Vec3 lobby;

    private GameController() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("lidar")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("setlobby").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            lobbyWorld = player.level();
                            lobby = player.position();
                            return reply(context.getSource(), "Лобби сохранено");
                        }))
                        .then(Commands.literal("minplayers")
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 100))
                                        .executes(context -> {
                                            minPlayers = IntegerArgumentType.getInteger(context, "count");
                                            return reply(context.getSource(), "Минимум игроков: " + minPlayers);
                                        })))
                        .then(Commands.literal("buildmap").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            BlockPos origin = player.blockPosition().above(30);
                            MapBuilder.build(player.level(), origin);
                            lobbyWorld = player.level();
                            lobby = Vec3.atBottomCenterOf(origin.above());
                            return reply(context.getSource(), "Лаборатория и три локации построены над вами");
                        }))
                        .then(Commands.literal("start").executes(context -> start(context.getSource())))
                        .then(Commands.literal("stop").executes(context -> {
                            running = false;
                            infection = 1;
                            SCAN_COUNTS.clear();
                            PhantomFigures.clear();
                            return reply(context.getSource(), "Игра остановлена");
                        }))
                        .then(Commands.literal("scare")
                                .then(Commands.argument("power", IntegerArgumentType.integer(1, 10))
                                        .executes(context -> {
                                            int power = IntegerArgumentType.getInteger(context, "power");
                                            context.getSource().getServer().getPlayerList().getPlayers()
                                                    .forEach(player -> scare(player, power));
                                            return reply(context.getSource(), "Событие запущено");
                                        })))));
        ServerTickEvents.END_SERVER_TICK.register(GameController::tick);
    }

    private static int start(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        MinecraftServer server = source.getServer();
        if (!server.isDedicatedServer() && !CoreHooks.localDev) {
            return reply(source, "Для одиночного мира установи отдельный LiDAR devkit");
        }
        if (!CoreHooks.enabled) return reply(source, "Ядро LiDAR не загружено");
        if (lobby == null || lobbyWorld == null) return reply(source, "Сначала выполни /lidar setlobby");
        if (server.getPlayerCount() < minPlayers) return reply(source, "Недостаточно игроков: нужно " + minPlayers);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.teleportTo(lobbyWorld, lobby.x, lobby.y, lobby.z, Set.of(),
                    player.getYRot(), player.getXRot(), false);
        }
        infection = 1;
        running = true;
        nextStage = System.currentTimeMillis() + 5 * 60 * 1000L;
        return reply(source, "Игра началась");
    }

    private static int reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    public static void scan(ServerPlayer player, boolean full) {
        if (!CoreHooks.enabled || !running) return;
        if (full && !player.getInventory().contains(new ItemStack(LidarFabric.FULL_CARD))) {
            player.sendSystemMessage(Component.literal("Для полного сканирования нужна карта полного сканирования"));
            return;
        }
        int rays = full ? 160 : 48;
        Vec3 eye = player.getEyePosition();
        ServerLevel level = player.level();
        int produced = 0;
        for (int i = 0; i < rays && produced < MAX_POINTS; i++) {
            Vec3 direction;
            if (full) {
                double azimuth = player.getRandom().nextDouble() * Math.PI * 2;
                double vertical = player.getRandom().nextDouble() * 2 - 1;
                double horizontal = Math.sqrt(Math.max(0, 1 - vertical * vertical));
                direction = new Vec3(Math.cos(azimuth) * horizontal, vertical,
                        Math.sin(azimuth) * horizontal);
            } else {
                direction = player.getLookAngle().add(
                        (player.getRandom().nextDouble() - .5) * 1.2,
                        (player.getRandom().nextDouble() - .5) * .9,
                        (player.getRandom().nextDouble() - .5) * 1.2).normalize();
            }
            var hit = level.clip(new ClipContext(eye, eye.add(direction.scale(24)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 pos = hit.getLocation().subtract(direction.scale(.04));
                level.sendParticles(player, ParticleTypes.END_ROD, false, false,
                        pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
                produced++;
            }
        }
        if (produced > 0) {
            int uses = SCAN_COUNTS.merge(player.getUUID(), 1, Integer::sum);
            if (uses % 60 == 0) infection = Math.min(10, infection + 1);
        }
    }

    private static void tick(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(PhantomFigures::tick);
        if (!running || System.currentTimeMillis() < nextStage) return;
        nextStage += 5 * 60 * 1000L;
        infection = Math.min(10, infection + 1);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) scare(player, infection);
    }

    private static void scare(ServerPlayer player, int power) {
        switch (player.getRandom().nextInt(4)) {
            case 0 -> player.addEffect(new MobEffectInstance(
                    MobEffects.DARKNESS, 60 + power * 10, 0, false, false));
            case 1 -> PhantomFigures.behind(player);
            case 2 -> PhantomFigures.falseAlly(player);
            default -> PhantomFigures.hit(player);
        }
        player.sendSystemMessage(Component.literal("Лидар искажает изображение. Заражение: " + power));
    }
}
