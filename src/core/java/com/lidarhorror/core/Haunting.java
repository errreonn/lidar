package com.lidarhorror.core;

import com.lidarhorror.link.LidarAccess;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;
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

/** Серверные пугалки: событие каждые 5 минут реального времени, мир постепенно сходит с ума. */
final class Haunting {
   private static final String NAME = "§4§k&#(@)&#§r";
   private static final String STAGE = "lidarMadness";
   private static final int MAX_STAGE = 12;
   /** 0 выключено, 1 раз в 10 минут, 2 раз в 5 минут, 3 раз в 2 минуты. */
   static int level = 2;

   private record Later(long at, Runnable action) {}

   private final Map<UUID, Long> next = new HashMap<>();
   private final Map<UUID, List<Later>> queue = new HashMap<>();

   void tick(TickEvent.PlayerTickEvent event) {
      if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
         return;
      }
      long now = System.currentTimeMillis();
      List<Later> tasks = queue.get(player.getUUID());
      if (tasks != null) {
         List<Later> due = tasks.stream().filter(t -> t.at() <= now).toList();
         tasks.removeAll(due);
         due.forEach(t -> t.action().run());
      }
      if (level == 0 || player.isSpectator() || !LidarAccess.allowed(player)) {
         return;
      }
      long at = next.computeIfAbsent(player.getUUID(), k -> now + interval());
      if (now >= at) {
         next.put(player.getUUID(), now + interval());
         scare(player);
      }
   }

   private static long interval() {
      return (level == 1 ? 10 : level == 2 ? 5 : 2) * 60_000L;
   }

   private void later(ServerPlayer player, long millis, Runnable action) {
      queue.computeIfAbsent(player.getUUID(), k -> new ArrayList<>()).add(new Later(System.currentTimeMillis() + millis, action));
   }

   /** Одна волна: чем выше стадия, тем больше эффектов сразу. */
   void scare(ServerPlayer player) {
      CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
      int stage = Math.min(MAX_STAGE, persisted.getInt(STAGE) + 1);
      persisted.putInt(STAGE, stage);
      player.getPersistentData().put("PlayerPersisted", persisted);
      RandomSource random = player.getRandom();
      int count = 1 + stage / 2;
      for (int i = 0; i < count; i++) {
         later(player, i * (1500L + random.nextInt(2500)), () -> one(player, stage));
      }
   }

   private void one(ServerPlayer player, int stage) {
      if (player.hasDisconnected() || !LidarAccess.allowed(player)) {
         return;
      }
      RandomSource random = player.getRandom();
      // чем дальше, тем больше доступных кошмаров
      switch (random.nextInt(Math.min(8, 3 + stage / 2))) {
         case 0 -> distortedSounds(player);
         case 1 -> footsteps(player);
         case 2 -> redShape(player);
         case 3 -> fakeHit(player);
         case 4 -> phantom(player, EntityType.ENDERMAN);
         case 5 -> fakeBlocks(player, 4 + stage);
         case 6 -> phantom(player, random.nextBoolean() ? EntityType.WARDEN : EntityType.PHANTOM);
         default -> scream(player);
      }
   }

   private void distortedSounds(ServerPlayer player) {
      SoundEvent[] sounds = {SoundEvents.AMBIENT_CAVE.value(), SoundEvents.VILLAGER_AMBIENT, SoundEvents.CHEST_OPEN,
         SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.GLASS_BREAK, SoundEvents.ENDERMAN_STARE, SoundEvents.WARDEN_HEARTBEAT};
      for (int i = 0; i < 6; i++) {
         later(player, i * 350L, () -> {
            RandomSource r = player.getRandom();
            behind(player, sounds[r.nextInt(sounds.length)], 0.9F, 0.5F + r.nextFloat() * 0.3F);
         });
      }
   }

   private void footsteps(ServerPlayer player) {
      for (int i = 0; i < 10; i++) {
         float volume = 0.3F + i * 0.12F;
         later(player, i * 330L, () -> behind(player, SoundEvents.WARDEN_STEP, volume, 0.8F));
      }
   }

   private static Vec3 around(ServerPlayer player, double distance, double turn) {
      Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize().yRot((float)turn);
      return player.position().add(look.scale(distance));
   }

   /** Красная фигура из частиц, появляется и пропадает. */
   private void redShape(ServerPlayer player) {
      Vec3 base = around(player, 6, player.getRandom().nextDouble() - 0.5);
      DustParticleOptions dust = new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.3F);
      for (int i = 0; i < 8; i++) {
         later(player, i * 150L, () -> {
            player.serverLevel().sendParticles(player, dust, true, base.x, base.y + 1.2, base.z, 60, 0.2, 0.7, 0.2, 0);
            player.serverLevel().sendParticles(player, dust, true, base.x, base.y + 2.3, base.z, 20, 0.15, 0.15, 0.15, 0);
         });
      }
      sound(player, SoundEvents.WARDEN_HEARTBEAT, base, 2.0F, 0.6F);
   }

   /** Удар без урона: тряска, звук и толчок. */
   private void fakeHit(ServerPlayer player) {
      player.connection.send(new ClientboundHurtAnimationPacket(player));
      behind(player, SoundEvents.PLAYER_HURT, 1.0F, 0.7F);
      RandomSource r = player.getRandom();
      player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(),
         new Vec3((r.nextDouble() - 0.5) * 0.7, 0.25, (r.nextDouble() - 0.5) * 0.7)));
   }

   /** Существо, которого на сервере нет: его видит только этот игрок. */
   private void phantom(ServerPlayer player, EntityType<? extends Entity> type) {
      Entity ghost = type.create(player.serverLevel());
      if (ghost == null) {
         return;
      }
      Vec3 at = around(player, 7, player.getRandom().nextDouble() - 0.5);
      float yaw = player.getYRot() + 180.0F;
      ghost.moveTo(at.x, at.y, at.z, yaw, 0.0F);
      player.connection.send(new ClientboundAddEntityPacket(ghost));
      sound(player, SoundEvents.ENDERMAN_STARE, at, 0.7F, 0.5F);
      later(player, 1200, () -> player.connection.send(new ClientboundRemoveEntitiesPacket(ghost.getId())));
   }

   /** Мир "ломается": блоки меняются только на экране игрока и потом возвращаются. */
   private void fakeBlocks(ServerPlayer player, int amount) {
      var world = player.serverLevel();
      RandomSource r = player.getRandom();
      List<BlockPos> changed = new ArrayList<>();
      for (int i = 0; i < amount * 6 && changed.size() < amount; i++) {
         BlockPos pos = player.blockPosition().offset(r.nextInt(13) - 6, r.nextInt(4) - 1, r.nextInt(13) - 6);
         if (world.getBlockState(pos).isSolidRender(world, pos) && world.getBlockEntity(pos) == null) {
            var fake = r.nextBoolean() ? Blocks.SCULK.defaultBlockState() : Blocks.NETHERRACK.defaultBlockState();
            player.connection.send(new ClientboundBlockUpdatePacket(pos, fake));
            changed.add(pos);
         }
      }
      later(player, 8000, () -> {
         if (player.serverLevel() == world) {
            changed.forEach(pos -> player.connection.send(new ClientboundBlockUpdatePacket(world, pos)));
         }
      });
   }

   private void scream(ServerPlayer player) {
      player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 10, 6));
      player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(NAME)));
      player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false));
      behind(player, SoundEvents.WARDEN_ROAR, 0.8F, 0.6F);
   }

   private static void behind(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
      sound(player, sound, around(player, -4, 0).add(0, 1, 0), volume, pitch);
   }

   private static void sound(ServerPlayer player, SoundEvent sound, Vec3 at, float volume, float pitch) {
      player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.HOSTILE,
         at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
   }
}
