package com.lidarhorror.forge;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = LidarForge.MOD_ID)
public final class GameController {
    private static boolean running;
    private static int minPlayers = 1;
    private static ServerLevel lobbyWorld;
    private static Vec3 lobby;

    private GameController() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lidar")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("setlobby").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    lobbyWorld = player.serverLevel();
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
                    MapBuilder.build(player.serverLevel(), origin);
                    lobbyWorld = player.serverLevel();
                    lobby = Vec3.atBottomCenterOf(origin.above());
                    return reply(context.getSource(), "Черновая лаборатория построена");
                }))
                .then(Commands.literal("start").executes(context -> start(context.getSource())))
                .then(Commands.literal("stop").executes(context -> {
                    running = false;
                    return reply(context.getSource(), "Игра остановлена");
                }))
                .then(Commands.literal("status").executes(context ->
                        reply(context.getSource(), running ? "LiDAR запущен" : "LiDAR остановлен"))));
    }

    private static int start(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        MinecraftServer server = source.getServer();
        if (!server.isDedicatedServer() && !CoreHooks.localDev) {
            return reply(source, "Для одиночного мира установи отдельный LiDAR devkit");
        }
        if (!CoreHooks.enabled) return reply(source, "Ядро LiDAR не загружено");
        if (lobby == null || lobbyWorld == null) return reply(source, "Сначала выполни /lidar setlobby");
        if (server.getPlayerCount() < minPlayers) return reply(source, "Недостаточно игроков: нужно " + minPlayers);
        running = true;
        return reply(source, "Игра началась");
    }

    static void scan(ServerPlayer player, boolean full) {
        if (!CoreHooks.enabled || !running) return;
        if (full && !player.getInventory().contains(new ItemStack(LidarForge.FULL_CARD.get()))) {
            player.sendSystemMessage(Component.literal("Для полного сканирования нужна карта полного сканирования"));
            return;
        }
        ScannerItem.renderScan(player, full);
    }

    private static int reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }
}
