package com.lidarhorror.horror;

import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class HitConsequences {
   private static final Map<UUID, HitConsequences.Delivery> LAST = new HashMap<>();

   public static void landed(ServerPlayer player, Vec3 attacker, float intensity) {
      if (player.m_6084_() && ScannerItem.carriedBy(player)) {
         random(player, attacker, intensity);
      }
   }

   public static void random(ServerPlayer player, Vec3 attacker, float intensity) {
      EntityDirector.Session state = EntityDirector.session(player);
      HitConsequences.Delivery prior = LAST.get(player.m_20148_());
      HitAftereffect effect = HitAftereffect.choose(
         state.random, ScannerUpgrades.hasSweep(player), state.memoryPercent > 0 || state.mode != 0, prior == null ? 0 : prior.effect.code, intensity
      );
      send(player, effect, attacker, intensity, player.m_217043_().m_188505_());
   }

   public static void send(ServerPlayer player, HitAftereffect effect, Vec3 attacker, float intensity, long seed) {
      int source = EntityDirector.nextSource();
      float strength = Math.max(0.2F, Math.min(1.0F, intensity));
      LAST.put(player.m_20148_(), new HitConsequences.Delivery(source, effect, player.m_9236_().m_46467_()));
      HorrorNetwork.send(
         player, new HorrorMessage(18, source, effect.code, attacker.f_82479_, attacker.f_82480_, attacker.f_82481_, 0.0F, 1.0F, effect.ticks, seed, strength)
      );
   }

   public static HitConsequences.Delivery last(ServerPlayer player) {
      return LAST.get(player.m_20148_());
   }

   public static void clear(ServerPlayer player) {
      LAST.remove(player.m_20148_());
      HorrorNetwork.send(player, new HorrorMessage(18, 0, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F));
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent e) {
      LAST.remove(e.getEntity().m_20148_());
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent e) {
      LAST.clear();
   }

   public record Delivery(int source, HitAftereffect effect, long tick) {
   }
}
