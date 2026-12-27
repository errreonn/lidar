package com.lidarhorror.core;

import com.lidarhorror.link.LidarAccess;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

/** Серверные пугалки. Всё на ванильных пакетах, клиент менять не нужно. */
final class Haunting {
   private static final String NAME = "§4§k&#(@)&#§r";
   private static final String[] WHISPERS = {
      "я вижу тебя, %s", "не оборачивайся", "ты здесь не один", "%s... %s... %s...",
      "зачем ты это отсканировал?", "я стою за тобой", "выключи. пожалуйста. выключи."
   };
   /** 0 выключено, 1 редко, 2 обычно, 3 ад. */
   static int level = 2;

   private final Map<UUID, Integer> next = new HashMap<>();
   private final Map<UUID, Integer> steps = new HashMap<>();

   void tick(TickEvent.PlayerTickEvent event) {
      if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
         return;
      }
      if (level == 0 || player.isSpectator() || !LidarAccess.allowed(player)) {
         return;
      }
      UUID id = player.getUUID();
      int left = steps.getOrDefault(id, 0);
      if (left > 0) {
         steps.put(id, left - 1);
         if (left % 7 == 0) {
            behind(player, SoundEvents.WARDEN_STEP, 1.0F + left / 40.0F, 0.8F);
         }
      }
      RandomSource random = player.getRandom();
      int wait = next.computeIfAbsent(id, k -> delay(random));
      if (wait > 0) {
         next.put(id, wait - 1);
         return;
      }
      next.put(id, delay(random));
      scare(player, random);
   }

   private static int delay(RandomSource random) {
      int base = level == 1 ? 180 : level == 2 ? 70 : 25;
      return (base + random.nextInt(base)) * 20;
   }

   private void scare(ServerPlayer player, RandomSource random) {
      String nick = player.getGameProfile().getName();
      switch (random.nextInt(7)) {
         case 0 -> steps.put(player.getUUID(), 63);
         case 1 -> player.sendSystemMessage(Component.literal("<" + NAME + "> §7"
            + WHISPERS[random.nextInt(WHISPERS.length)].replace("%s", nick)));
         case 2 -> {
            behind(player, SoundEvents.WARDEN_HEARTBEAT, 1.0F, 0.7F);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false));
         }
         case 3 -> behind(player, SoundEvents.WOODEN_DOOR_OPEN, 0.8F, 0.5F);
         case 4 -> player.sendSystemMessage(Component.literal("§e" + NAME + " §eприсоединился к игре"));
         case 5 -> behind(player, SoundEvents.ENDERMAN_STARE, 0.6F, 0.5F);
         default -> {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 12, 8));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§8обернись")));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(NAME)));
            behind(player, SoundEvents.WARDEN_ROAR, 0.7F, 0.6F);
         }
      }
   }

   private static void behind(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
      Vec3 look = player.getLookAngle();
      Vec3 at = player.position().add(-look.x * 4.0, 1.0, -look.z * 4.0);
      player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.HOSTILE,
         at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
   }
}
