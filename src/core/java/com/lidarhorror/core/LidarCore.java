package com.lidarhorror.core;

import com.lidarhorror.link.LidarAccess;
import com.lidarhorror.link.LinkNetwork;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/** "Мозг": стоит только на сервере, игрокам не раздаётся. */
@Mod("lidarcore")
public class LidarCore {
   public LidarCore() {
      MinecraftForge.EVENT_BUS.addListener(this::start);
      MinecraftForge.EVENT_BUS.addListener(this::commands);
      MinecraftForge.EVENT_BUS.addListener(haunting::tick);
   }

   private void start(ServerAboutToStartEvent event) {
      try {
         String text = Files.readString(FMLPaths.CONFIGDIR.get().resolve("lidar-server.key")).trim();
         PrivateKey key = KeyFactory.getInstance("Ed25519")
            .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(text)));
         LidarAccess.signer = data -> {
            try {
               Signature s = Signature.getInstance("Ed25519");
               s.initSign(key);
               s.update(data);
               return s.sign();
            } catch (GeneralSecurityException e) {
               throw new IllegalStateException(e);
            }
         };
      } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
         throw new IllegalStateException("LiDAR: нет или испорчен config/lidar-server.key", e);
      }
   }

   private final Haunting haunting = new Haunting();

   private void commands(RegisterCommandsEvent event) {
      event.getDispatcher().register(Commands.literal("lidar")
         .requires(source -> source.hasPermission(2))
         .then(toggle("on", true))
         .then(toggle("off", false))
         .then(Commands.literal("scare").executes(c -> {
            haunting.scare(c.getSource().getPlayerOrException());
            return 1;
         }))
         .then(Commands.literal("fear").then(Commands.argument("level", IntegerArgumentType.integer(0, 3)).executes(c -> {
            Haunting.level = IntegerArgumentType.getInteger(c, "level");
            c.getSource().sendSuccess(() -> Component.literal("Уровень страха: " + Haunting.level), true);
            return 1;
         }))));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> toggle(String name, boolean enabled) {
      return Commands.literal(name)
         .executes(c -> set(c, List.of(c.getSource().getPlayerOrException()), enabled))
         .then(Commands.argument("player", EntityArgument.players())
            .executes(c -> set(c, EntityArgument.getPlayers(c, "player"), enabled)));
   }

   private static int set(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players, boolean enabled) {
      for (ServerPlayer player : players) {
         CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
         persisted.putBoolean(LidarAccess.DISABLED, !enabled);
         player.getPersistentData().put("PlayerPersisted", persisted);
         LinkNetwork.answer(player);
      }
      String state = "LiDAR " + (enabled ? "включён" : "выключен");
      var self = context.getSource().getEntity();
      String message = players.size() == 1 && players.iterator().next() == self
         ? state
         : state + ": " + players.stream().map(p -> p.getGameProfile().getName()).collect(Collectors.joining(", "));
      context.getSource().sendSuccess(() -> Component.literal(message), true);
      return players.size();
   }
}
