package com.lidarhorror.core;

import com.lidarhorror.link.LidarAccess;
import com.lidarhorror.link.LinkNetwork;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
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

   private void commands(RegisterCommandsEvent event) {
      event.getDispatcher().register(Commands.literal("lidar")
         .requires(source -> source.hasPermission(2))
         .then(Commands.literal("on").then(Commands.argument("player", EntityArgument.players()).executes(c -> set(c, true))))
         .then(Commands.literal("off").then(Commands.argument("player", EntityArgument.players()).executes(c -> set(c, false)))));
   }

   private static int set(CommandContext<CommandSourceStack> context, boolean enabled) throws CommandSyntaxException {
      var players = EntityArgument.getPlayers(context, "player");
      for (ServerPlayer player : players) {
         CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
         persisted.putBoolean(LidarAccess.DISABLED, !enabled);
         player.getPersistentData().put("PlayerPersisted", persisted);
         LinkNetwork.answer(player);
      }
      context.getSource().sendSuccess(() -> Component.literal("LiDAR " + (enabled ? "включён" : "выключен") + ": " + players.size()), true);
      return players.size();
   }
}
