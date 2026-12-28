package com.lidarhorror.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.lidarhorror.Hooks;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Ход игры: лобби, старт, заражение и пугающие события. */
public final class HorrorGame {
    private static final long STAGE_MILLIS = 5 * 60 * 1000L;
    private static final int MAX_LEVEL = 10;

    private static boolean running;
    private static boolean lidarOn;
    private static int level;
    private static long nextStage;
    private static int cooldown;
    private static int minPlayers = 1;
    private static Vec3 echo;
    private static ServerLevel lobbyWorld;
    private static Vec3 lobby;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(HorrorGame::commands);
        NeoForge.EVENT_BUS.addListener(HorrorGame::tick);
        NeoForge.EVENT_BUS.addListener(HorrorGame::login);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> {
            running = false;
            lidarOn = false;
            level = 0;
            echo = null;
            Phantoms.clear();
                    Scans.clear();
            lobby = null;
            lobbyWorld = null;
        });
    }

    /** Сканер должен проверять это перед работой. */
    public static boolean lidarEnabled() {
        return lidarOn;
    }

    /** Долгое сканирование кормит Сущность. */
    static void onScan(ServerPlayer p, int uses) {
        if (!running) return;
        if (uses % 60 == 0) level = Math.min(MAX_LEVEL, level + 1);
        if (p.getRandom().nextInt(Math.max(10, 80 - level * 7)) == 0) Phantoms.falseAlly(p);
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lidar")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("setlobby").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    lobbyWorld = p.level();
                    lobby = p.position();
                    return reply(c.getSource(), "Лобби сохранено");
                }))
                .then(Commands.literal("start").executes(c -> {
                    MinecraftServer server = c.getSource().getServer();
                    if (!server.isDedicatedServer() && !Hooks.localDev) {
                        return reply(c.getSource(), "Только на сервере или в локальном devkit");
                    }
                    if (lobby == null || lobbyWorld == null) {
                        return reply(c.getSource(), "Сначала задайте лобби командой /lidar setlobby");
                    }
                    if (server.getPlayerCount() < minPlayers) {
                        return reply(c.getSource(), "Нужно игроков: " + minPlayers);
                    }
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        player.teleportTo(lobbyWorld, lobby.x, lobby.y, lobby.z, Set.of(),
                                player.getYRot(), player.getXRot(), false);
                    }
                    running = true;
                    lidarOn = true;
                    level = 1;
                    nextStage = System.currentTimeMillis() + STAGE_MILLIS;
                    cooldown = 600;
                    return reply(c.getSource(), "Игра началась");
                }))
                .then(Commands.literal("minplayers")
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 100)).executes(c -> {
                            minPlayers = IntegerArgumentType.getInteger(c, "count");
                            return reply(c.getSource(), "Старт от игроков: " + minPlayers);
                        })))
                .then(Commands.literal("buildmap").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos origin = p.blockPosition().above(30);
                    MapBuilder.build(p.level(), origin);
                    lobbyWorld = p.level();
                    lobby = Vec3.atBottomCenterOf(origin.above());
                    return reply(c.getSource(), "Карта построена на 30 блоков выше вас, лобби в лаборатории");
                }))
                .then(Commands.literal("stop").executes(c -> {
                    running = false;
                    lidarOn = false;
                    level = 0;
                    Phantoms.clear();
                    Scans.clear();
                    MinecraftServer server = c.getSource().getServer();
                    if (lobby != null && lobbyWorld != null) {
                        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                            player.teleportTo(lobbyWorld, lobby.x, lobby.y, lobby.z, Set.of(),
                                    player.getYRot(), player.getXRot(), false);
                        }
                    }
                    return reply(c.getSource(), "Игра остановлена");
                }))
                .then(Commands.literal("on").executes(c -> {
                    if (!running) return reply(c.getSource(), "Сначала запустите игру командой /lidar start");
                    lidarOn = true;
                    return reply(c.getSource(), "Лидар включён");
                }))
                .then(Commands.literal("off").executes(c -> {
                    lidarOn = false;
                    return reply(c.getSource(), "Лидар выключен");
                }))
                .then(Commands.literal("scare")
                        .executes(c -> scareAll(c.getSource(), Math.max(level, 1)))
                        .then(Commands.argument("power", IntegerArgumentType.integer(1, MAX_LEVEL))
                                .executes(c -> scareAll(c.getSource(), IntegerArgumentType.getInteger(c, "power"))))));
    }

    private static int reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int scareAll(CommandSourceStack source, int power) {
        source.getServer().getPlayerList().getPlayers().forEach(p -> scare(p, power));
        // Каждый ручной запуск тоже усиливает заражение.
        level = Math.min(MAX_LEVEL, level + 1);
        return reply(source, "Заражение: " + level);
    }

    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!running && lobby != null && event.getEntity() instanceof ServerPlayer p) {
            p.teleportTo(lobbyWorld, lobby.x, lobby.y, lobby.z, Set.of(), p.getYRot(), p.getXRot(), false);
        }
    }

    private static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        // Фигуры живут и после ручной команды вне игры.
        server.getPlayerList().getPlayers().forEach(p -> {
            Phantoms.tick(p);
            Scans.tick(p);
        });
        if (!running) return;
        if (System.currentTimeMillis() >= nextStage) {
            nextStage += STAGE_MILLIS;
            level = Math.min(MAX_LEVEL, level + 1);
            server.getPlayerList().getPlayers().forEach(p -> scare(p, level));
        }
        if (--cooldown > 0) return;
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerPlayer victim = players.get(server.overworld().getRandom().nextInt(players.size()));
        scare(victim, level);
        // Чем выше уровень, тем чаще: от 60 секунд до 10.
        cooldown = Math.max(200, 1300 - level * 110) + victim.getRandom().nextInt(200);
    }

    private static void scare(ServerPlayer p, int power) {
        var random = p.getRandom();
        Vec3 look = p.getLookAngle();
        Vec3 behind = p.position().subtract(look.x * 4, 0, look.z * 4);
        float low = 1.0F - power * 0.05F;
        // Украденный голос: шаги там, где раньше стоял напарник.
        Vec3 stolen = echo;
        echo = p.position();
        switch (random.nextInt(Math.min(3 + power, 8))) {
            case 0 -> sound(p, SoundEvents.STONE_STEP, stolen != null ? stolen : behind, 1.0F, low);
            case 1 -> custom(p, "presence_knock", behind, low);
            case 2 -> custom(p, "new_whisper", behind, low);
            case 3 -> Phantoms.falseAlly(p);
            case 4 -> {
                Phantoms.behind(p);
                custom(p, "presence_breath", behind, low);
            }
            case 5 -> {
                Phantoms.hit(p);
                custom(p, "hit_crack", p.position(), low);
            }
            case 6 -> {
                custom(p, "new_glitch_arrival", behind, low);
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60 + power * 10, 0, false, false));
            }
            default -> {
                Phantoms.behind(p);
                custom(p, "presence_chase", behind, low);
            }
        }
    }

    /** Звук из ресурспака: регистрация в моде не нужна. */
    private static void custom(ServerPlayer p, String name, Vec3 at, float pitch) {
        send(p, Holder.direct(SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath("lidar", name))), at, 1.0F, pitch);
    }

    private static void sound(ServerPlayer p, SoundEvent event, Vec3 at, float volume, float pitch) {
        send(p, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event), at, volume, pitch);
    }

    private static void send(ServerPlayer p, Holder<SoundEvent> event, Vec3 at, float volume, float pitch) {
        p.connection.send(new ClientboundSoundPacket(event,
                SoundSource.HOSTILE, at.x, at.y, at.z, volume, pitch, p.getRandom().nextLong()));
    }
}
